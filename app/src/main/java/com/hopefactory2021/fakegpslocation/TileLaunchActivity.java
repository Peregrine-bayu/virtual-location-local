package com.hopefactory2021.fakegpslocation;

import android.app.Activity;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

public final class TileLaunchActivity extends Activity {
    private static final String TAG = "VirtualLocationTileLaunch";
    private static final long FINISH_DELAY_MS = 320L;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean handled;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        overridePendingTransition(0, 0);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (handled) {
            return;
        }
        handled = true;
        if (SimulationService.missingStartBlockers(this).length() > 0) {
            openMainActivity(true);
            return;
        }
        JSONObject place = lastPlace();
        if (place == null || !GeoMath.valid(
                place.optDouble("lat", Double.NaN),
                place.optDouble("lon", Double.NaN))) {
            openMainActivity(false);
            return;
        }
        Intent start = new Intent(this, SimulationService.class)
                .setAction(SimulationService.ACTION_START_FIXED)
                .putExtra(SimulationService.EXTRA_LAT, place.optDouble("lat"))
                .putExtra(SimulationService.EXTRA_LON, place.optDouble("lon"))
                .putExtra(SimulationService.EXTRA_LABEL, place.optString("label", ""))
                .putExtra(SimulationService.EXTRA_ADDRESS, place.optString("address", ""));
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(start);
            } else {
                startService(start);
            }
            handler.postDelayed(this::finishSilently, FINISH_DELAY_MS);
        } catch (RuntimeException error) {
            Log.e(TAG, "Unable to start simulation from tile trampoline", error);
            openMainActivity(false);
        }
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    @Override
    public void finish() {
        super.finish();
        overridePendingTransition(0, 0);
    }

    private JSONObject lastPlace() {
        JSONObject data = AppRepository.getData(this);
        return AppRepository.resolveTilePlace(
                data.optJSONObject("selected"),
                AppRepository.getSimulation(this));
    }

    private void openMainActivity(boolean requirements) {
        Intent open = new Intent(this, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                        | Intent.FLAG_ACTIVITY_CLEAR_TOP
                        | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        if (requirements) {
            open.putExtra(MainActivity.EXTRA_OPEN_REQUIREMENTS, true);
        }
        try {
            startActivity(open);
        } catch (RuntimeException error) {
            Log.w(TAG, "Unable to open setup from tile trampoline", error);
        }
        finishSilently();
    }

    private void finishSilently() {
        if (!isFinishing()) {
            finish();
        }
    }
}
