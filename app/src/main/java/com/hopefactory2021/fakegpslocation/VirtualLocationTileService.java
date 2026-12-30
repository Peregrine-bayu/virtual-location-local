package com.hopefactory2021.fakegpslocation;

import android.app.PendingIntent;
import android.content.Intent;
import android.graphics.drawable.Icon;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Locale;

public final class VirtualLocationTileService extends TileService {
    private static final String TAG = "VirtualLocationTile";
    private static final int OPEN_REQUEST_CODE = 4201;
    private static final long TILE_REFRESH_DELAY_MS = 250L;
    private static final long TILE_REFRESH_FALLBACK_MS = 900L;

    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    @Override
    public void onTileAdded() {
        super.onTileAdded();
        QuickTileState.setAdded(this, true);
        Log.d(TAG, "tile added");
        updateTile();
    }

    @Override
    public void onTileRemoved() {
        super.onTileRemoved();
        QuickTileState.setAdded(this, false);
    }

    @Override
    public void onDestroy() {
        mainHandler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    @Override
    public void onStartListening() {
        super.onStartListening();
        QuickTileState.setAdded(this, true);
        Log.d(TAG, "start listening");
        updateTile();
    }

    @Override
    public void onClick() {
        super.onClick();
        Log.d(TAG, "tile clicked");
        if (isLocked()) {
            unlockAndRun(this::toggleSimulation);
        } else {
            toggleSimulation();
        }
    }

    private void toggleSimulation() {
        if (SimulationService.isSimulationServiceRunning(this)) {
            if (!SimulationService.requestStopFromTile()) {
                sendServiceAction(new Intent(this, SimulationService.class)
                        .setAction(SimulationService.ACTION_STOP));
            }
            scheduleTileRefresh();
            return;
        }
        JSONArray blockers = SimulationService.missingStartBlockers(this);
        if (blockers.length() > 0) {
            launchActivity(MainActivity.class, true);
            return;
        }
        JSONObject place = lastPlace();
        if (place == null) {
            launchActivity(MainActivity.class, false);
            return;
        }
        double lat = place.optDouble("lat", Double.NaN);
        double lon = place.optDouble("lon", Double.NaN);
        if (!GeoMath.valid(lat, lon)) {
            launchActivity(MainActivity.class, false);
            return;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            Intent start = new Intent(this, SimulationService.class)
                    .setAction(SimulationService.ACTION_START_FIXED_TILE)
                    .putExtra(SimulationService.EXTRA_LAT, lat)
                    .putExtra(SimulationService.EXTRA_LON, lon)
                    .putExtra(SimulationService.EXTRA_LABEL, place.optString("label", ""))
                    .putExtra(SimulationService.EXTRA_ADDRESS, place.optString("address", ""));
            try {
                startForegroundService(start);
                scheduleTileRefresh();
                return;
            } catch (RuntimeException error) {
                Log.w(TAG, "Direct tile FGS failed; falling back to transparent bridge", error);
            }
        }
        // Android 11-13 reject background location FGS; the transparent bridge supplies TOP.
        launchActivity(TileLaunchActivity.class, false);
    }

    private void sendServiceAction(Intent intent) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(intent);
            } else {
                startService(intent);
            }
        } catch (RuntimeException error) {
            Log.e(TAG, "Unable to send simulation action from tile", error);
        }
    }

    private void launchActivity(Class<?> target, boolean requirements) {
        Intent open = new Intent(this, target)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                        | Intent.FLAG_ACTIVITY_NO_ANIMATION
                        | Intent.FLAG_ACTIVITY_CLEAR_TOP
                        | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        if (requirements && MainActivity.class.equals(target)) {
            open.putExtra(MainActivity.EXTRA_OPEN_REQUIREMENTS, true);
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                int flags = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
                PendingIntent pending = PendingIntent.getActivity(
                        this, OPEN_REQUEST_CODE, open, flags);
                startActivityAndCollapse(pending);
            } else {
                startActivityAndCollapse(open);
            }
        } catch (Throwable error) {
            Log.w(TAG, "Unable to launch activity from tile", error);
            try {
                startActivity(open);
            } catch (RuntimeException ignored) {
            }
        }
    }

    private JSONObject lastPlace() {
        JSONObject data = AppRepository.getData(this);
        return AppRepository.resolveTilePlace(
                data.optJSONObject("selected"),
                AppRepository.getSimulation(this));
    }

    private void scheduleTileRefresh() {
        mainHandler.removeCallbacksAndMessages(null);
        mainHandler.postDelayed(this::updateTile, TILE_REFRESH_DELAY_MS);
        mainHandler.postDelayed(this::updateTile, TILE_REFRESH_FALLBACK_MS);
    }

    private void updateTile() {
        Tile tile = getQsTile();
        if (tile == null) {
            return;
        }
        boolean running = SimulationService.getState(this).optBoolean("running", false);
        JSONArray blockers = SimulationService.missingStartBlockers(this);
        JSONObject place = lastPlace();
        Log.d(TAG, "update tile running=" + running + " blockers=" + blockers.length());
        tile.setIcon(Icon.createWithResource(this, R.drawable.ic_notification));
        tile.setLabel(getString(R.string.quick_tile_label));
        tile.setState(running ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            String subtitle;
            String detail;
            String placeName = shortPlaceName(place);
            if (running) {
                subtitle = loc("运行中", "Running");
                detail = subtitle + " · " + placeName;
            } else if (blockers.length() > 0) {
                subtitle = loc("需要配置", "Setup needed");
                detail = subtitle;
            } else if (place != null) {
                subtitle = loc("点按启动", "Tap to start");
                detail = subtitle + " · " + placeName;
            } else {
                subtitle = loc("点按打开应用", "Tap to open");
                detail = subtitle;
            }
            tile.setSubtitle(subtitle);
            tile.setContentDescription(getString(R.string.quick_tile_label) + ", " + detail);
            tile.setStateDescription(running ? loc("运行中", "Active") : loc("未运行", "Inactive"));
        }
        tile.updateTile();
    }

    private String shortPlaceName(JSONObject place) {
        if (place == null) {
            return loc("固定位置", "Fixed");
        }
        String label = place.optString("label", "").trim().replaceAll("\\s+", " ");
        if (label.length() == 0) {
            label = String.format(Locale.US, "%.4f, %.4f",
                    place.optDouble("lat", 0.0), place.optDouble("lon", 0.0));
        }
        if (label.length() > 24) {
            label = label.substring(0, 23) + "…";
        }
        return label;
    }

    private boolean englishUi() {
        JSONObject settings = AppRepository.getData(this).optJSONObject("settings");
        String preference = settings == null
                ? "system"
                : settings.optString("language", "system");
        if ("en".equals(preference) || "zh".equals(preference)) {
            return "en".equals(preference);
        }
        return "en".equals(AppRepository.systemLanguage(this));
    }

    private String loc(String chinese, String english) {
        return englishUi() ? english : chinese;
    }
}
