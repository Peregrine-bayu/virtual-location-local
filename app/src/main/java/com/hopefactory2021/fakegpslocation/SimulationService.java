package com.hopefactory2021.fakegpslocation;

import android.app.AppOpsManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.graphics.drawable.Icon;
import android.location.Location;
import android.location.LocationManager;
import android.os.Build;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.os.Process;
import android.os.SystemClock;
import android.provider.Settings;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CopyOnWriteArraySet;
import java.util.concurrent.atomic.AtomicLong;

public final class SimulationService extends Service {
    private static final String TAG = "VirtualLocationService";
    static final String ACTION_START_FIXED = "com.hopefactory2021.fakegpslocation.action.START_FIXED";
    static final String ACTION_START_FIXED_TILE = "com.hopefactory2021.fakegpslocation.action.START_FIXED_TILE";
    static final String ACTION_START_ROUTE = "com.hopefactory2021.fakegpslocation.action.START_ROUTE";
    static final String ACTION_STOP = "com.hopefactory2021.fakegpslocation.action.STOP";
    static final String ACTION_SHOW_JOYSTICK = "com.hopefactory2021.fakegpslocation.action.SHOW_JOYSTICK";
    static final String ACTION_HIDE_JOYSTICK = "com.hopefactory2021.fakegpslocation.action.HIDE_JOYSTICK";
    static final String ACTION_REFRESH_ISLAND = "com.hopefactory2021.fakegpslocation.action.REFRESH_ISLAND";

    static final String EXTRA_LAT = "lat";
    static final String EXTRA_LON = "lon";
    static final String EXTRA_LABEL = "label";
    static final String EXTRA_ADDRESS = "address";
    static final String EXTRA_POINTS = "points";
    static final String EXTRA_ROUTE_NAME = "routeName";
    static final String EXTRA_SPEED_MPS = "speedMps";
    static final String EXTRA_LOOP = "loop";

    private static final String CHANNEL_ID = "virtual_location_status";
    private static final int NOTIFICATION_ID = 2202;
    private static final long STANDARD_TICK_MS = 1000L;
    private static final long STRONG_TICK_MS = 500L;
    private static final long JOYSTICK_STEP_MS = 100L;
    private static final int API_LEVEL_PROMOTED_NOTIFICATIONS = 36;
    private static final String[] PROVIDER_ORDER = {"gps", "fused", "network"};

    private static final Object STATE_LOCK = new Object();
    private final Object PROVIDER_LOCK = new Object();
    private static volatile boolean processAlive;
    private static volatile SimulationService activeInstance;
    private static volatile JSONObject runtimeState;
    private static final AtomicLong STATE_VERSION = new AtomicLong();

    private HandlerThread engineThread;
    private volatile Handler engineHandler;
    private volatile Handler mainHandler;
    private LocationManager locationManager;
    private final List<String> activeProviders = new CopyOnWriteArrayList<>();
    private final Set<String> guardReadableProviders = new CopyOnWriteArraySet<>();
    private final AtomicLong runGeneration = new AtomicLong();
    private final AtomicLong joystickTickSequence = new AtomicLong();
    private volatile long tickIntervalMs = STRONG_TICK_MS;
    private volatile boolean guardRequested;
    private BroadcastReceiver locationModeReceiver;

    private final JSONObject state = AppRepository.defaultSimulation();
    private double[][] routePoints = new double[0][0];
    private double routeDistanceMeters;
    private double routeProgressMeters;
    private long routeStartedElapsed;
    private long startedElapsed;
    private boolean routeCompleted;
    private int tickCount;
    private volatile boolean running;
    private volatile boolean stopRequested;
    private volatile double joystickNx;
    private volatile double joystickNy;
    private volatile double joystickPower;
    private volatile double joystickSpeedMps = 1.4;
    private long lastJoystickStepElapsed;
    private JoystickOverlay joystickOverlay;
    private IslandOverlay islandOverlay;
    private PowerManager.WakeLock wakeLock;
    private boolean notificationCreated;
    private boolean liveUpdateFailureLogged;
    private int consecutiveInjectionFailures;
    private int recoveryCount;
    private String lastTileRefreshSignature = "";

    private void postNormalTick(long generation, long delayMs) {
        Handler handler = engineHandler;
        if (handler == null || !running || stopRequested
                || generation != runGeneration.get()) {
            return;
        }
        handler.postDelayed(() -> runNormalTick(generation), Math.max(0L, delayMs));
    }

    private void runNormalTick(long generation) {
        Handler handler = engineHandler;
        if (handler == null || !running || stopRequested
                || generation != runGeneration.get()) {
            return;
        }
        try {
            advanceRouteIfNeeded(generation);
            if (!running || stopRequested || generation != runGeneration.get()) {
                return;
            }
            if (activeProviders.isEmpty()) {
                setupTestProviders();
            }
            if (tickCount > 0 || guardRequested) {
                runGuardProbe(generation);
            }
            if (!running || stopRequested || generation != runGeneration.get()) {
                return;
            }
            injectCurrentLocation(Math.min(tickCount + 1, 4), generation);
            if (!running || stopRequested || generation != runGeneration.get()) {
                return;
            }
            consecutiveInjectionFailures = 0;
            tickCount++;
            publishRuntime(false);
            if (tickCount % 2 == 1) {
                updateNotification();
                persistState();
            }
        } catch (Throwable error) {
            if (!running || stopRequested || generation != runGeneration.get()) {
                return;
            }
            consecutiveInjectionFailures += 1;
            String detail = error.getClass().getSimpleName() + ": " + safeMessage(error);
            if (consecutiveInjectionFailures < 5 && running) {
                Log.w(TAG, "transient injection failure "
                        + consecutiveInjectionFailures + "/5: " + detail);
                rebuildTestProviders();
                if (!running || stopRequested || generation != runGeneration.get()) {
                    return;
                }
                recoveryCount += 1;
                synchronized (STATE_LOCK) {
                    put(state, "providers", new JSONArray(activeProviders));
                    put(state, "verification", "pending");
                    put(state, "verificationDetail",
                            "Recovering mock providers · attempt "
                                    + consecutiveInjectionFailures + "/5");
                    put(state, "recoveryAttempts", recoveryCount);
                    put(state, "lastRecoveryAt", System.currentTimeMillis());
                    put(state, "updatedAt", System.currentTimeMillis());
                }
                publishRuntime(false);
                updateNotification();
                postNormalTick(generation,
                        Math.min(2500L, 1000L + consecutiveInjectionFailures * 250L));
                return;
            }
            if (!running || stopRequested || generation != runGeneration.get()) {
                return;
            }
            failRunning(activeProviders.isEmpty() ? "no_mock_provider" : "injection_failed",
                    detail);
            return;
        }
        postNormalTick(generation, tickIntervalMs);
    }

    private void postJoystickTick(long generation, long sequence, long delayMs) {
        Handler handler = engineHandler;
        if (handler == null || !running || stopRequested
                || generation != runGeneration.get()
                || sequence != joystickTickSequence.get()) {
            return;
        }
        handler.postDelayed(() -> runJoystickTick(generation, sequence), Math.max(0L, delayMs));
    }

    private void runJoystickTick(long generation, long sequence) {
        Handler handler = engineHandler;
        if (handler == null || !running || stopRequested
                || generation != runGeneration.get()
                || sequence != joystickTickSequence.get()
                || !isFixedMode() || joystickPower <= 0.0) {
            return;
        }
        long now = SystemClock.elapsedRealtime();
        double dt = lastJoystickStepElapsed == 0L
                ? JOYSTICK_STEP_MS / 1000.0
                : Math.min(0.5, (now - lastJoystickStepElapsed) / 1000.0);
        lastJoystickStepElapsed = now;
        double north = -joystickNy;
        double east = joystickNx;
        double heading = (Math.toDegrees(Math.atan2(east, north)) + 360.0) % 360.0;
        double distance = joystickSpeedMps * joystickPower * Math.max(0.0, dt);
        synchronized (STATE_LOCK) {
            if (!running || stopRequested || generation != runGeneration.get()) {
                return;
            }
            double lat = state.optDouble("lat", Double.NaN);
            double lon = state.optDouble("lon", Double.NaN);
            if (!GeoMath.valid(lat, lon)) {
                return;
            }
            double[] moved = GeoMath.destination(lat, lon, heading, distance);
            put(state, "lat", moved[0]);
            put(state, "lon", moved[1]);
            put(state, "bearing", heading);
            put(state, "speedMps", joystickSpeedMps * joystickPower);
            put(state, "updatedAt", System.currentTimeMillis());
        }
        if (!running || stopRequested || generation != runGeneration.get()) {
            return;
        }
        publishRuntime(false);
        postJoystickTick(generation, sequence, JOYSTICK_STEP_MS);
    }

    static boolean isSimulationServiceRunning(Context context) {
        // The activity, tile and service always share one process; avoid polling the
        // deprecated ActivityManager running-service list on every UI state refresh.
        return activeInstance != null || processAlive;
    }

    static boolean requestStopFromTile() {
        SimulationService service = activeInstance;
        if (service == null || service.mainHandler == null) {
            return false;
        }
        Log.i(TAG, "stop requested from quick settings tile");
        service.mainHandler.post(service::stopSimulation);
        return true;
    }

    static JSONObject getState(Context context) {
        JSONObject live = runtimeState;
        JSONObject out;
        if (live != null) {
            synchronized (STATE_LOCK) {
                out = clone(live);
            }
        } else {
            out = AppRepository.getSimulation(context);
        }
        boolean actualRunning = isSimulationServiceRunning(context);
        if (!actualRunning && out.optBoolean("running", false)) {
            put(out, "running", false);
            put(out, "status", out.optBoolean("wantRunning", false) ? "interrupted" : "stopped");
            put(out, "joystick", false);
        } else {
            put(out, "running", actualRunning && out.optBoolean("running", false));
        }
        put(out, "servicePresent", actualRunning);
        put(out, "stateVersion", STATE_VERSION.get());
        return out;
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        activeInstance = this;
        processAlive = true;
        mainHandler = new Handler(Looper.getMainLooper());
        engineThread = new HandlerThread("virtual-location-engine");
        engineThread.start();
        engineHandler = new Handler(engineThread.getLooper());
        locationManager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        createNotificationChannel();
        synchronized (STATE_LOCK) {
            copyInto(state, AppRepository.getSimulation(this));
            put(state, "running", false);
        }
        registerLocationModeReceiver();
        applyGuardMode();
        publishRuntime(false);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent == null ? null : intent.getAction();
        boolean stopAction = ACTION_STOP.equals(action);
        boolean tileStart = ACTION_START_FIXED_TILE.equals(action);
        if (stopAction) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !notificationCreated) {
                try {
                    ensureForeground(loc("正在停止", "Stopping"), foregroundServiceType());
                    notificationCreated = true;
                } catch (RuntimeException error) {
                    Log.w(TAG, "Unable to claim foreground while stopping", error);
                }
            }
            stopSimulation();
            return START_NOT_STICKY;
        }
        try {
            if (!notificationCreated || !running) {
                ensureForeground(loc("正在启动", "Starting"), foregroundServiceType());
                notificationCreated = true;
            }
        } catch (RuntimeException error) {
            Log.e(TAG, "Unable to start foreground notification", error);
            failStart("foreground_start_failed");
            return START_NOT_STICKY;
        }

        if (ACTION_SHOW_JOYSTICK.equals(action)) {
            if (!running) {
                failStart("not_running");
                return START_NOT_STICKY;
            } else {
                showJoystick();
            }
            return START_STICKY;
        }

        if (ACTION_HIDE_JOYSTICK.equals(action)) {
            hideJoystick(true);
            if (!running) {
                stopSelf();
                return START_NOT_STICKY;
            }
            return START_STICKY;
        }

        if (ACTION_REFRESH_ISLAND.equals(action)) {
            applyGuardMode();
            if (running) {
                publishRuntime(false);
                updateNotification();
                return START_STICKY;
            }
            stopSelf();
            return START_NOT_STICKY;
        }

        if ((ACTION_START_FIXED.equals(action) || tileStart) && intent != null) {
            double lat = intent.getDoubleExtra(EXTRA_LAT, Double.NaN);
            double lon = intent.getDoubleExtra(EXTRA_LON, Double.NaN);
            if (!GeoMath.valid(lat, lon)) {
                failStart("invalid_coordinates");
                return START_NOT_STICKY;
            } else {
                startFixed(lat, lon, intent.getStringExtra(EXTRA_LABEL), intent.getStringExtra(EXTRA_ADDRESS));
            }
            return START_STICKY;
        }

        if (ACTION_START_ROUTE.equals(action) && intent != null) {
            startRoute(
                    intent.getStringExtra(EXTRA_POINTS),
                    intent.getStringExtra(EXTRA_ROUTE_NAME),
                    intent.getDoubleExtra(EXTRA_SPEED_MPS, 1.4),
                    intent.getBooleanExtra(EXTRA_LOOP, false));
            return START_STICKY;
        }

        JSONObject saved = AppRepository.getSimulation(this);
        if (saved.optBoolean("wantRunning", false)) {
            resumeFromSaved(saved);
            return START_STICKY;
        }
        stopSimulation();
        return START_NOT_STICKY;
    }

    @Override
    public void onDestroy() {
        running = false;
        runGeneration.incrementAndGet();
        joystickTickSequence.incrementAndGet();
        unregisterLocationModeReceiver();
        hideJoystickInternal();
        hideIslandInternal();
        removeTestProviders();
        releaseWakeLock();
        boolean wanted = readBoolean(state, "wantRunning", false) && !stopRequested;
        synchronized (STATE_LOCK) {
            put(state, "running", false);
            put(state, "joystick", false);
            put(state, "status", wanted ? "interrupted" : "stopped");
            put(state, "updatedAt", System.currentTimeMillis());
        }
        publishRuntime(true);
        persistState();
        if (activeInstance == this) {
            activeInstance = null;
        }
        processAlive = false;
        if (engineThread != null) {
            engineThread.quitSafely();
            engineThread = null;
        }
        engineHandler = null;
        super.onDestroy();
    }

    private void startFixed(double lat, double lon, String label, String address) {
        String missing = missingPrerequisite();
        if (missing != null) {
            failStart(missing);
            return;
        }
        hideJoystickInternal();
        cancelCurrentRun(false);
        synchronized (STATE_LOCK) {
            put(state, "wantRunning", true);
            put(state, "running", true);
            put(state, "status", "starting");
            put(state, "mode", "fixed");
            put(state, "lat", lat);
            put(state, "lon", lon);
            put(state, "label", label == null ? "" : label);
            put(state, "address", address == null ? "" : address);
            put(state, "points", new JSONArray());
            put(state, "speedMps", 0.0);
            put(state, "loop", false);
            put(state, "distanceMeters", 0.0);
            put(state, "progressMeters", 0.0);
            put(state, "elapsedMs", 0L);
            put(state, "bearing", 0.0);
            put(state, "verification", "pending");
            put(state, "verificationDetail", "");
            put(state, "lastError", "");
            put(state, "joystick", false);
            put(state, "updatedAt", System.currentTimeMillis());
        }
        routePoints = new double[0][0];
        routeDistanceMeters = 0.0;
        routeProgressMeters = 0.0;
        routeCompleted = false;
        startedElapsed = SystemClock.elapsedRealtime();
        tickCount = 0;
        consecutiveInjectionFailures = 0;
        recoveryCount = 0;
        lastJoystickStepElapsed = 0L;
        resetJoystickVector();
        beginRun("fixed");
    }

    private void startRoute(String pointsJson, String routeName, double speedMps, boolean loop) {
        String missing = missingPrerequisite();
        if (missing != null) {
            failStart(missing);
            return;
        }
        double[][] points;
        try {
            points = GeoMath.fromJsonArray(new JSONArray(pointsJson == null ? "[]" : pointsJson));
        } catch (JSONException ignored) {
            points = new double[0][0];
        }
        if (points.length < 2) {
            failStart("route_needs_two_points");
            return;
        }
        double distance = GeoMath.polylineLengthMeters(points);
        if (distance < 0.1) {
            failStart("route_too_short");
            return;
        }
        double safeSpeed = Math.max(0.1, Math.min(100.0, speedMps));
        hideJoystickInternal();
        cancelCurrentRun(false);
        synchronized (STATE_LOCK) {
            put(state, "wantRunning", true);
            put(state, "running", true);
            put(state, "status", "starting");
            put(state, "mode", "route");
            put(state, "lat", points[0][0]);
            put(state, "lon", points[0][1]);
            put(state, "label", routeName == null || routeName.length() == 0 ? "Route" : routeName);
            put(state, "address", "");
            put(state, "points", toJson(points));
            put(state, "speedMps", safeSpeed);
            put(state, "loop", loop);
            put(state, "distanceMeters", distance);
            put(state, "progressMeters", 0.0);
            put(state, "elapsedMs", 0L);
            put(state, "bearing", GeoMath.bearingDegrees(points[0][0], points[0][1], points[1][0], points[1][1]));
            put(state, "verification", "pending");
            put(state, "verificationDetail", "");
            put(state, "lastError", "");
            put(state, "joystick", false);
            put(state, "updatedAt", System.currentTimeMillis());
        }
        routePoints = points;
        routeDistanceMeters = distance;
        routeProgressMeters = 0.0;
        routeCompleted = false;
        routeStartedElapsed = SystemClock.elapsedRealtime();
        startedElapsed = routeStartedElapsed;
        tickCount = 0;
        consecutiveInjectionFailures = 0;
        recoveryCount = 0;
        resetJoystickVector();
        beginRun("route");
    }

    private void resumeFromSaved(JSONObject saved) {
        String missing = missingPrerequisite();
        if (missing != null) {
            failStart(missing);
            return;
        }
        String mode = saved.optString("mode", "fixed");
        cancelCurrentRun(false);
        synchronized (STATE_LOCK) {
            copyInto(state, saved);
            put(state, "wantRunning", true);
            put(state, "running", true);
            put(state, "status", "starting");
            put(state, "lastError", "");
            put(state, "joystick", false);
            put(state, "verification", "pending");
            put(state, "updatedAt", System.currentTimeMillis());
        }
        if ("route".equals(mode)) {
            routePoints = GeoMath.fromJsonArray(saved.optJSONArray("points"));
            routeDistanceMeters = GeoMath.polylineLengthMeters(routePoints);
            if (routePoints.length < 2) {
                failStart("route_invalid");
                return;
            }
            routeProgressMeters = Math.max(0.0, Math.min(routeDistanceMeters, saved.optDouble("progressMeters", 0.0)));
            routeCompleted = "completed".equals(saved.optString("status", ""));
            if (saved.optBoolean("loop", false) && routeProgressMeters >= routeDistanceMeters) {
                routeProgressMeters = 0.0;
                routeCompleted = false;
            }
            routeStartedElapsed = SystemClock.elapsedRealtime();
            startedElapsed = routeStartedElapsed;
        } else {
            routePoints = new double[0][0];
            routeDistanceMeters = 0.0;
            routeProgressMeters = 0.0;
            routeCompleted = false;
            startedElapsed = SystemClock.elapsedRealtime();
        }
        tickCount = 0;
        consecutiveInjectionFailures = 0;
        recoveryCount = 0;
        resetJoystickVector();
        beginRun(mode);
    }

    private void beginRun(String mode) {
        running = true;
        stopRequested = false;
        long generation = runGeneration.incrementAndGet();
        joystickTickSequence.incrementAndGet();
        applyGuardMode();
        guardReadableProviders.clear();
        guardRequested = false;
        synchronized (STATE_LOCK) {
            put(state, "guardChecks", 0L);
            put(state, "guardCorrections", 0L);
            put(state, "lastGuardAction", "");
            put(state, "lastGuardAt", 0L);
        }
        consecutiveInjectionFailures = 0;
        recoveryCount = 0;
        acquireWakeLock();
        setupTestProviders();
        synchronized (STATE_LOCK) {
            put(state, "recoveryAttempts", 0);
            put(state, "lastRecoveryAt", 0L);
            if (activeProviders.isEmpty()) {
                put(state, "providers", new JSONArray());
                put(state, "verificationDetail", "Waiting for a writable mock provider");
            }
        }
        if (activeProviders.isEmpty()) {
            Log.w(TAG, "no provider ready at startup; scheduling recovery");
        } else {
            Log.i(TAG, "run started mode=" + mode + " providers=" + join(activeProviders));
        }
        putRuntimeChecked("providers", new JSONArray(activeProviders));
        publishRuntime(false);
        persistState();
        Handler handler = engineHandler;
        if (handler == null) {
            failStart("engine_unavailable");
            return;
        }
        postNormalTick(generation, 0L);
        updateNotification();
    }

    private void advanceRouteIfNeeded(long generation) {
        if (!running || stopRequested || generation != runGeneration.get()
                || !isRouteMode() || routeCompleted) {
            return;
        }
        long now = SystemClock.elapsedRealtime();
        double elapsedSeconds = Math.max(0.0, (now - routeStartedElapsed) / 1000.0);
        double speed;
        boolean loop;
        String status;
        synchronized (STATE_LOCK) {
            speed = Math.max(0.1, state.optDouble("speedMps", 1.4));
            loop = state.optBoolean("loop", false);
            status = state.optString("status", "starting");
        }
        double rawDistance = routeProgressMeters + elapsedSeconds * speed;
        double progress;
        boolean completed = false;
        if (routeDistanceMeters > 0.0 && rawDistance >= routeDistanceMeters) {
            if (loop) {
                progress = rawDistance % routeDistanceMeters;
            } else {
                progress = routeDistanceMeters;
                completed = true;
            }
        } else {
            progress = Math.min(routeDistanceMeters, rawDistance);
        }
        GeoMath.RoutePosition position = GeoMath.pointAtDistance(routePoints, progress);
        if (position == null) {
            return;
        }
        synchronized (STATE_LOCK) {
            if (!running || stopRequested || generation != runGeneration.get()) {
                return;
            }
            put(state, "lat", position.lat);
            put(state, "lon", position.lon);
            put(state, "bearing", position.bearing);
            put(state, "progressMeters", progress);
            put(state, "speedMps", completed ? 0.0 : speed);
            put(state, "elapsedMs", (now - startedElapsed));
            put(state, "status", completed ? "completed" : "running");
            put(state, "verification", tickCount == 0 ? "pending" : state.optString("verification", "pending"));
            put(state, "updatedAt", System.currentTimeMillis());
        }
        if (!running || stopRequested || generation != runGeneration.get()) {
            return;
        }
        if (completed) {
            routeProgressMeters = progress;
            routeCompleted = true;
        } else if (loop) {
            routeProgressMeters = progress;
            routeStartedElapsed = now;
        } else {
            routeProgressMeters = progress;
            routeStartedElapsed = now;
        }
        if ("starting".equals(status)) {
            synchronized (STATE_LOCK) {
                put(state, "status", completed ? "completed" : "running");
            }
        }
    }

    private void applyGuardMode() {
        JSONObject settings = AppRepository.getData(this).optJSONObject("settings");
        String mode = settings == null ? "strong"
                : AppRepository.normalizeGuardMode(
                settings.optString("guardMode", "strong"));
        long interval = "standard".equals(mode) ? STANDARD_TICK_MS : STRONG_TICK_MS;
        tickIntervalMs = interval;
        synchronized (STATE_LOCK) {
            put(state, "guardMode", mode);
            put(state, "guardIntervalMs", interval);
        }
    }

    private void registerLocationModeReceiver() {
        if (locationModeReceiver != null) {
            return;
        }
        locationModeReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                if (!running || stopRequested) {
                    return;
                }
                guardRequested = true;
                Log.i(TAG, "guard queued by system location change: "
                        + (intent == null ? "" : intent.getAction()));
            }
        };
        IntentFilter filter = new IntentFilter();
        filter.addAction(LocationManager.MODE_CHANGED_ACTION);
        filter.addAction(LocationManager.PROVIDERS_CHANGED_ACTION);
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                registerReceiver(locationModeReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
            } else {
                registerReceiver(locationModeReceiver, filter);
            }
        } catch (Throwable error) {
            Log.w(TAG, "Unable to register location mode receiver", error);
            locationModeReceiver = null;
        }
    }

    private void unregisterLocationModeReceiver() {
        if (locationModeReceiver == null) {
            return;
        }
        try {
            unregisterReceiver(locationModeReceiver);
        } catch (Throwable ignored) {
        }
        locationModeReceiver = null;
    }

    private void runGuardProbe(long generation) {
        if (!running || stopRequested || generation != runGeneration.get()
                || locationManager == null) {
            return;
        }
        boolean rebuild = guardRequested;
        guardRequested = false;
        double lat;
        double lon;
        double speed;
        synchronized (STATE_LOCK) {
            lat = state.optDouble("lat", Double.NaN);
            lon = state.optDouble("lon", Double.NaN);
            speed = Math.max(0.0, state.optDouble("speedMps", 0.0));
        }
        if (!GeoMath.valid(lat, lon)) {
            return;
        }
        String drift = rebuild ? "system_provider_change" : "";
        double intervalSeconds = Math.max(0.1, tickIntervalMs / 1000.0);
        double threshold = Math.max(15.0, speed * intervalSeconds * 1.5 + 4.0);
        if (drift.isEmpty()) {
            for (String provider : new ArrayList<>(activeProviders)) {
                if (!running || stopRequested || generation != runGeneration.get()) {
                    return;
                }
                Location check;
                try {
                    check = locationManager.getLastKnownLocation(provider);
                } catch (Throwable error) {
                    continue;
                }
                if (check == null) {
                    if (guardReadableProviders.contains(provider)) {
                        drift = "missing:" + provider;
                        break;
                    }
                    continue;
                }
                guardReadableProviders.add(provider);
                double delta = GeoMath.distanceMeters(
                        lat, lon, check.getLatitude(), check.getLongitude());
                boolean mockOk = Build.VERSION.SDK_INT < Build.VERSION_CODES.S
                        || check.isMock();
                if (!mockOk || delta > threshold) {
                    drift = (mockOk ? "drift:" : "non_mock:") + provider + " "
                            + String.format(Locale.US,
                            "delta=%.1fm threshold=%.1fm", delta, threshold);
                    break;
                }
            }
        }
        long now = System.currentTimeMillis();
        synchronized (STATE_LOCK) {
            if (!running || stopRequested || generation != runGeneration.get()) {
                return;
            }
            put(state, "guardChecks", state.optLong("guardChecks", 0L) + 1L);
            if (!drift.isEmpty()) {
                put(state, "guardCorrections",
                        state.optLong("guardCorrections", 0L) + 1L);
                put(state, "lastGuardAction", drift);
                put(state, "lastGuardAt", now);
                put(state, "verification", "pending");
                put(state, "verificationDetail", "Guard re-applied · " + drift);
            }
        }
        if (!drift.isEmpty()) {
            Log.w(TAG, "guard correction: " + drift);
            if (rebuild) {
                rebuildTestProviders();
            }
        }
    }

    private void injectCurrentLocation(int verificationAttempt, long generation) {
        if (!running || stopRequested || generation != runGeneration.get()) {
            return;
        }
        double lat;
        double lon;
        double speed;
        double bearing;
        boolean routeCompleted;
        synchronized (STATE_LOCK) {
            lat = state.optDouble("lat", Double.NaN);
            lon = state.optDouble("lon", Double.NaN);
            speed = Math.max(0.0f, (float) state.optDouble("speedMps", 0.0));
            bearing = (float) state.optDouble("bearing", 0.0);
            routeCompleted = "completed".equals(state.optString("status", ""));
        }
        if (!GeoMath.valid(lat, lon)) {
            throw new IllegalStateException("Invalid simulation coordinates");
        }
        int success = 0;
        List<String> succeeded = new ArrayList<>();
        RuntimeException lastError = null;
        long nowWall = System.currentTimeMillis();
        long nowElapsed = SystemClock.elapsedRealtimeNanos();
        for (String provider : new ArrayList<>(activeProviders)) {
            if (!running || stopRequested || generation != runGeneration.get()) {
                return;
            }
            Location location = new Location(provider);
            location.setLatitude(lat);
            location.setLongitude(lon);
            location.setTime(nowWall);
            location.setElapsedRealtimeNanos(nowElapsed);
            location.setAccuracy("network".equals(provider) ? 15.0f : 2.5f);
            location.setAltitude(3.0);
            location.setSpeed((float) speed);
            location.setBearing((float) bearing);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                location.setVerticalAccuracyMeters(1.0f);
                location.setSpeedAccuracyMetersPerSecond(0.2f);
                location.setBearingAccuracyDegrees(2.0f);
            }
            try {
                try {
                    locationManager.setTestProviderLocation(provider, location);
                } catch (IllegalArgumentException notTestProvider) {
                    if (!running || stopRequested || generation != runGeneration.get()) {
                        return;
                    }
                    if (configureProvider(provider)) {
                        locationManager.setTestProviderLocation(provider, location);
                    } else {
                        throw notTestProvider;
                    }
                }
                success++;
                succeeded.add(provider);
            } catch (SecurityException error) {
                lastError = error;
                activeProviders.remove(provider);
            } catch (RuntimeException error) {
                lastError = error;
            }
        }
        if (success == 0) {
            throw lastError == null ? new IllegalStateException("No mock provider accepted location") : lastError;
        }
        if (verificationAttempt >= 2 && "pending".equals(readString(state, "verification", "pending"))) {
            if (!running || stopRequested || generation != runGeneration.get()) {
                return;
            }
            verifyInjection(lat, lon, verificationAttempt);
        }
        synchronized (STATE_LOCK) {
            if (!running || stopRequested || generation != runGeneration.get()) {
                return;
            }
            put(state, "providers", new JSONArray(succeeded));
            put(state, "elapsedMs", SystemClock.elapsedRealtime() - startedElapsed);
            put(state, "running", true);
            put(state, "wantRunning", true);
            if (!routeCompleted && !"completed".equals(state.optString("status", ""))) {
                put(state, "status", "running");
            }
            put(state, "updatedAt", nowWall);
        }
    }

    private void verifyInjection(double expectedLat, double expectedLon, int attempt) {
        String detail = "";
        String result = "unverified";
        try {
            Location best = null;
            double bestDelta = Double.MAX_VALUE;
            boolean bestMock = false;
            for (String provider : new ArrayList<>(activeProviders)) {
                Location check = locationManager.getLastKnownLocation(provider);
                if (check == null) {
                    continue;
                }
                double delta = GeoMath.distanceMeters(
                        expectedLat, expectedLon, check.getLatitude(), check.getLongitude());
                boolean mockFlag = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || check.isMock();
                if (delta < bestDelta) {
                    best = check;
                    bestDelta = delta;
                    bestMock = mockFlag;
                }
                if (delta <= 2.0 && mockFlag) {
                    Log.i(TAG, "injection verified provider=" + provider);
                    synchronized (STATE_LOCK) {
                        put(state, "verification", "verified");
                        put(state, "verificationDetail", String.format(Locale.US,
                                "provider=%s delta=%.3fm mock=true providers=%s",
                                provider, delta, join(activeProviders)));
                    }
                    return;
                }
            }
            if (best == null) {
                result = attempt >= 4 ? "unverified" : "pending";
                detail = "Provider returned no verification fix";
            } else {
                detail = String.format(Locale.US, "delta=%.3fm mock=%s providers=%s",
                        bestDelta, bestMock, join(activeProviders));
                if (attempt >= 4) {
                    result = "mismatch";
                } else {
                    result = "pending";
                }
            }
        } catch (SecurityException error) {
            result = "unverified";
            detail = "Location permission denied";
        } catch (Throwable error) {
            result = attempt >= 4 ? "unverified" : "pending";
            detail = safeMessage(error);
        }
        synchronized (STATE_LOCK) {
            put(state, "verification", result);
            put(state, "verificationDetail", detail);
        }
    }

    private void setupTestProviders() {
        synchronized (PROVIDER_LOCK) {
            activeProviders.clear();
            if (locationManager == null) {
                return;
            }
            Set<String> attempted = new HashSet<>();
            for (String provider : PROVIDER_ORDER) {
                if (configureProvider(provider)) {
                    activeProviders.add(provider);
                }
                attempted.add(provider);
            }
            try {
                for (String provider : locationManager.getAllProviders()) {
                    if (provider == null || provider.length() == 0
                            || "passive".equals(provider) || attempted.contains(provider)) {
                        continue;
                    }
                    attempted.add(provider);
                    if (configureProvider(provider)) {
                        activeProviders.add(provider);
                    }
                }
            } catch (Throwable ignored) {
            }
        }
    }

    private void rebuildTestProviders() {
        setupTestProviders();
    }

    private boolean configureProvider(String provider) {
        synchronized (PROVIDER_LOCK) {
            if (locationManager == null || provider == null || provider.length() == 0) {
                return false;
            }
            String normalized = provider.toLowerCase(Locale.US);
            boolean requiresNetwork = normalized.contains("network");
            boolean requiresSatellite = normalized.contains("gps") || normalized.contains("gnss");
            boolean supportsAltitude = !requiresNetwork;
            boolean supportsSpeed = !requiresNetwork;
            boolean supportsBearing = !requiresNetwork;
            int power = requiresSatellite || normalized.contains("fused")
                    ? android.location.Criteria.POWER_HIGH
                    : android.location.Criteria.POWER_LOW;
            int accuracy = requiresNetwork
                    ? android.location.Criteria.ACCURACY_COARSE
                    : android.location.Criteria.ACCURACY_FINE;
            try {
                locationManager.addTestProvider(
                        provider,
                        requiresNetwork,
                        requiresSatellite,
                        false,
                        false,
                        supportsAltitude,
                        supportsSpeed,
                        supportsBearing,
                        power,
                        accuracy);
            } catch (IllegalArgumentException alreadyExists) {
                try {
                    locationManager.removeTestProvider(provider);
                } catch (Throwable ignored) {
                }
                try {
                    locationManager.addTestProvider(
                            provider,
                            requiresNetwork,
                            requiresSatellite,
                            false,
                            false,
                            supportsAltitude,
                            supportsSpeed,
                            supportsBearing,
                            power,
                            accuracy);
                } catch (Throwable ignored) {
                    return false;
                }
            } catch (Throwable ignored) {
                return false;
            }
            try {
                locationManager.setTestProviderEnabled(provider, true);
                return true;
            } catch (Throwable ignored) {
                try {
                    locationManager.removeTestProvider(provider);
                } catch (Throwable ignoredAgain) {
                }
                return false;
            }
        }
    }

    private void removeTestProviders() {
        synchronized (PROVIDER_LOCK) {
            if (locationManager == null) {
                return;
            }
            for (String provider : new ArrayList<>(activeProviders)) {
                try {
                    locationManager.setTestProviderEnabled(provider, false);
                } catch (Throwable ignored) {
                }
                try {
                    locationManager.removeTestProvider(provider);
                } catch (Throwable ignored) {
                }
            }
            activeProviders.clear();
        }
    }

    private String missingPrerequisite() {
        return firstStartBlocker(this);
    }

    static JSONArray missingStartBlockers(Context context) {
        JSONArray blockers = new JSONArray();
        if (context == null) {
            return blockers;
        }
        boolean fine = context.checkSelfPermission(
                android.Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        if (!fine) {
            blockers.put("permission_location");
        }
        if (!mockLocationAllowed(context)) {
            blockers.put("permission_mock_location");
        }
        LocationManager manager = (LocationManager) context.getSystemService(Context.LOCATION_SERVICE);
        boolean enabled;
        try {
            enabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P
                    ? manager != null && manager.isLocationEnabled()
                    : manager != null
                    && (manager.isProviderEnabled(LocationManager.GPS_PROVIDER)
                    || manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER));
        } catch (Throwable ignored) {
            enabled = false;
        }
        if (!enabled) {
            blockers.put("location_switch_off");
        }
        return blockers;
    }

    static String firstStartBlocker(Context context) {
        JSONArray blockers = missingStartBlockers(context);
        return blockers.length() == 0 ? null : blockers.optString(0, null);
    }

    static void requestTileRefresh(Context context) {
        if (context != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            QuickTileBridge.requestListening(context);
        }
    }

    static boolean mockLocationAllowed(Context context) {
        try {
            AppOpsManager appOps = (AppOpsManager) context.getSystemService(Context.APP_OPS_SERVICE);
            if (appOps == null) {
                return Settings.Secure.getInt(context.getContentResolver(), Settings.Secure.ALLOW_MOCK_LOCATION, 0) != 0;
            }
            int mode;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                mode = appOps.unsafeCheckOpNoThrow("android:mock_location", Process.myUid(), context.getPackageName());
            } else {
                // noinspection deprecation
                mode = appOps.checkOpNoThrow("android:mock_location", Process.myUid(), context.getPackageName());
            }
            return mode == AppOpsManager.MODE_ALLOWED;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private void cancelCurrentRun(boolean removeProviders) {
        running = false;
        runGeneration.incrementAndGet();
        joystickTickSequence.incrementAndGet();
        resetJoystickVector();
        if (removeProviders) {
            removeTestProviders();
            releaseWakeLock();
        }
    }

    private void stopSimulation() {
        Log.i(TAG, "stop requested");
        stopRequested = true;
        cancelCurrentRun(true);
        hideJoystickInternal();
        synchronized (STATE_LOCK) {
            put(state, "wantRunning", false);
            put(state, "running", false);
            put(state, "status", "stopped");
            put(state, "lastError", "");
            put(state, "joystick", false);
            put(state, "speedMps", 0.0);
            put(state, "updatedAt", System.currentTimeMillis());
        }
        publishRuntime(true);
        persistState();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE);
        } else {
            stopForeground(true);
        }
        stopSelf();
    }

    private void failStart(String code) {
        Log.w(TAG, "start failed: " + code);
        cancelCurrentRun(true);
        synchronized (STATE_LOCK) {
            put(state, "wantRunning", false);
            put(state, "running", false);
            put(state, "status", "error");
            put(state, "lastError", code == null ? "unknown_error" : code);
            put(state, "verification", "blocked");
            put(state, "verificationDetail", "");
            put(state, "joystick", false);
            put(state, "updatedAt", System.currentTimeMillis());
        }
        publishRuntime(true);
        persistState();
        if (notificationCreated) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(STOP_FOREGROUND_REMOVE);
            } else {
                stopForeground(true);
            }
        }
        stopSelf();
    }

    private void failRunning(String code, String detail) {
        Log.e(TAG, "run failed: " + code + " " + detail);
        cancelCurrentRun(true);
        hideJoystickInternal();
        synchronized (STATE_LOCK) {
            put(state, "wantRunning", false);
            put(state, "running", false);
            put(state, "status", "error");
            put(state, "lastError", code == null ? "unknown_error" : code);
            put(state, "verification", "failed");
            put(state, "verificationDetail", detail == null ? "" : detail);
            put(state, "joystick", false);
            put(state, "updatedAt", System.currentTimeMillis());
        }
        publishRuntime(true);
        persistState();
        updateNotification();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE);
        } else {
            stopForeground(true);
        }
        stopSelf();
    }

    private void showJoystick() {
        final long generation = runGeneration.get();
        mainHandler.post(new Runnable() {
            @Override
            public void run() {
                if (generation != runGeneration.get() || !running || stopRequested
                        || joystickOverlay != null) {
                    return;
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(SimulationService.this)) {
                    failJoystick("overlay_permission_required");
                    return;
                }
                joystickOverlay = new JoystickOverlay(SimulationService.this, new JoystickOverlay.Callback() {
                    @Override
                    public void onMove(double dx, double dy, double power) {
                        joystickNx = dx;
                        joystickNy = dy;
                        joystickPower = power;
                        if (power > 0.0) {
                            lastJoystickStepElapsed = SystemClock.elapsedRealtime();
                            long generation = runGeneration.get();
                            long sequence = joystickTickSequence.incrementAndGet();
                            postJoystickTick(generation, sequence, 0L);
                        } else {
                            joystickTickSequence.incrementAndGet();
                            synchronized (STATE_LOCK) {
                                put(state, "speedMps", 0.0);
                                put(state, "updatedAt", System.currentTimeMillis());
                            }
                            publishRuntime(false);
                        }
                    }

                    @Override
                    public void onSpeedChanged(double speedMps) {
                        joystickSpeedMps = speedMps;
                    }

                    @Override
                    public void onClose() {
                        mainHandler.post(new Runnable() {
                            @Override
                            public void run() {
                                hideJoystick(true);
                            }
                        });
                    }
                });
                joystickOverlay.show();
                if (!joystickOverlay.isOverlayShown()) {
                    joystickOverlay = null;
                    failJoystick("overlay_add_failed");
                    return;
                }
                synchronized (STATE_LOCK) {
                    put(state, "joystick", true);
                    put(state, "lastError", "");
                    put(state, "updatedAt", System.currentTimeMillis());
                }
                publishRuntime(false);
                persistState();
            }
        });
    }

    private void failJoystick(String code) {
        synchronized (STATE_LOCK) {
            put(state, "joystick", false);
            put(state, "lastError", code);
            put(state, "updatedAt", System.currentTimeMillis());
        }
        publishRuntime(false);
        persistState();
    }

    private void hideJoystick(boolean publish) {
        mainHandler.post(new Runnable() {
            @Override
            public void run() {
                hideJoystickInternal();
                if (publish && running) {
                    publishRuntime(false);
                    persistState();
                }
            }
        });
    }

    private void hideJoystickInternal() {
        joystickTickSequence.incrementAndGet();
        resetJoystickVector();
        if (joystickOverlay != null) {
            joystickOverlay.hide();
            joystickOverlay = null;
        }
        synchronized (STATE_LOCK) {
            put(state, "joystick", false);
        }
    }

    private void hideIslandInternal() {
        if (islandOverlay != null) {
            islandOverlay.hide();
            islandOverlay = null;
        }
    }

    private void resetJoystickVector() {
        joystickNx = 0.0;
        joystickNy = 0.0;
        joystickPower = 0.0;
        lastJoystickStepElapsed = 0L;
    }

    private static int foregroundServiceType() {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE
                ? ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                : ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION;
    }

    private void acquireWakeLock() {
        if (wakeLock != null && wakeLock.isHeld()) {
            return;
        }
        try {
            PowerManager powerManager = (PowerManager) getSystemService(Context.POWER_SERVICE);
            if (powerManager != null) {
                wakeLock = powerManager.newWakeLock(
                        PowerManager.PARTIAL_WAKE_LOCK,
                        "VirtualLocation:simulation");
                wakeLock.setReferenceCounted(false);
                wakeLock.acquire();
            }
        } catch (Throwable ignored) {
        }
    }

    private void releaseWakeLock() {
        try {
            if (wakeLock != null && wakeLock.isHeld()) {
                wakeLock.release();
            }
        } catch (Throwable ignored) {
        }
        wakeLock = null;
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return;
        }
        NotificationManager manager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) {
            return;
        }
        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW);
        channel.setDescription(getString(R.string.notification_channel_description));
        channel.setShowBadge(false);
        channel.enableLights(false);
        channel.enableVibration(false);
        channel.setSound(null, null);
        manager.createNotificationChannel(channel);
    }

    private void ensureForeground(String text, int foregroundType) {
        Notification notification = buildNotification(text);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, notification, foregroundType);
        } else {
            startForeground(NOTIFICATION_ID, notification);
        }
    }

    private void updateNotification() {
        if (!notificationCreated) {
            return;
        }
        String text;
        synchronized (STATE_LOCK) {
            String status = state.optString("status", "running");
            if ("error".equals(status)) {
                text = loc("启动失败", "Start failed")
                        + " · " + state.optString("lastError", "");
            } else if ("completed".equals(status)) {
                text = loc("路线已完成", "Route completed")
                        + " · " + coordinatesText();
            } else if ("route".equals(state.optString("mode", "fixed"))) {
                double progress = state.optDouble("progressMeters", 0.0);
                double total = Math.max(0.1, state.optDouble("distanceMeters", 0.0));
                text = String.format(Locale.US, loc("路线 %d%% · %.0f / %.0f m",
                                "Route %d%% · %.0f / %.0f m"),
                        Math.round(progress / total * 100.0), progress, total);
            } else {
                text = loc("固定位置", "Fixed location")
                        + " · " + coordinatesText();
            }
        }
        NotificationManager manager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager != null) {
            manager.notify(NOTIFICATION_ID, buildNotification(text));
        }
    }

    private Notification buildNotification(String text) {
        Intent openIntent = new Intent(this, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }
        PendingIntent openPending = PendingIntent.getActivity(this, 100, openIntent, flags);
        PendingIntent stopPending = PendingIntent.getService(
                this,
                101,
                new Intent(this, SimulationService.class).setAction(ACTION_STOP),
                flags);
        Notification.Builder builder = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? new Notification.Builder(this, CHANNEL_ID)
                : new Notification.Builder(this);
        builder.setSmallIcon(R.drawable.ic_notification)
                .setLargeIcon(Icon.createWithResource(this, R.drawable.ic_launcher_brand))
                .setContentTitle(getString(R.string.notification_title))
                .setContentText(text)
                .setContentIntent(openPending)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setShowWhen(false)
                .setColor(0xFF007AFF)
                .setCategory(Notification.CATEGORY_PROGRESS)
                .setVisibility(Notification.VISIBILITY_PRIVATE)
                .addAction(new Notification.Action.Builder(
                        R.drawable.ic_notification_stop,
                        getString(R.string.notification_stop),
                        stopPending).build());
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            builder.setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE);
        }
        applyPromotedLiveUpdate(builder);
        return builder.build();
    }

    private void applyPromotedLiveUpdate(Notification.Builder builder) {
        String islandProvider = CapabilityManager.resolveIsland(this)
                .optString("provider", CapabilityManager.PROVIDER_NOTIFICATION);
        if (Build.VERSION.SDK_INT < API_LEVEL_PROMOTED_NOTIFICATIONS
                || !CapabilityManager.PROVIDER_SYSTEM.equals(islandProvider)) {
            return;
        }
        boolean indeterminate;
        int progress;
        String shortText;
        synchronized (STATE_LOCK) {
            String status = state.optString("status", "running");
            String mode = state.optString("mode", "fixed");
            double current = state.optDouble("progressMeters", 0.0);
            double total = Math.max(0.1, state.optDouble("distanceMeters", 0.0));
            if ("error".equals(status)) {
                indeterminate = false;
                progress = 0;
                shortText = loc("异常", "ERROR");
            } else if ("completed".equals(status)) {
                indeterminate = false;
                progress = 100;
                shortText = loc("完成", "DONE");
            } else if ("route".equals(mode)) {
                indeterminate = false;
                progress = (int) Math.max(0, Math.min(100, Math.round(current / total * 100.0)));
                shortText = progress + "%";
            } else {
                indeterminate = true;
                progress = 0;
                shortText = "LIVE";
            }
        }
        try {
            // Android 16/17 live updates. Reflection keeps minSdk 23 and API 35 builds valid.
            builder.getExtras().putBoolean("android.requestPromotedOngoing", true);
            builder.getExtras().putString("android.shortCriticalText", shortText);
            builder.setProgress(100, progress, indeterminate);

            Class<?> progressStyleClass = Class.forName("android.app.Notification$ProgressStyle");
            Object progressStyle = progressStyleClass.getDeclaredConstructor().newInstance();
            progressStyleClass.getMethod("setProgressIndeterminate", boolean.class)
                    .invoke(progressStyle, indeterminate);
            progressStyleClass.getMethod("setProgress", int.class)
                    .invoke(progressStyle, progress);
            progressStyleClass.getMethod("setStyledByProgress", boolean.class)
                    .invoke(progressStyle, true);
            Icon icon = Icon.createWithResource(this, R.drawable.ic_notification);
            progressStyleClass.getMethod("setProgressStartIcon", Icon.class)
                    .invoke(progressStyle, icon);
            progressStyleClass.getMethod("setProgressTrackerIcon", Icon.class)
                    .invoke(progressStyle, icon);
            Class<?> styleClass = Class.forName("android.app.Notification$Style");
            Notification.Builder.class.getMethod("setStyle", styleClass)
                    .invoke(builder, progressStyle);
            try {
                Notification.Builder.class.getMethod("setRequestPromotedOngoing", boolean.class)
                        .invoke(builder, true);
                Notification.Builder.class.getMethod("setShortCriticalText", String.class)
                        .invoke(builder, shortText);
            } catch (ReflectiveOperationException ignored) {
                // Extras above carry the same values on builds that hide the convenience methods.
            }
        } catch (Throwable error) {
            if (!liveUpdateFailureLogged) {
                liveUpdateFailureLogged = true;
                Log.w(TAG, "Live update style unavailable; keeping standard FGS notification", error);
            }
        }
    }

    private String coordinatesText() {
        double lat = state.optDouble("lat", Double.NaN);
        double lon = state.optDouble("lon", Double.NaN);
        if (!GeoMath.valid(lat, lon)) {
            return loc("等待坐标", "Waiting for coordinates");
        }
        return String.format(Locale.US, "%.6f, %.6f", lat, lon);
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

    private void publishRuntime(boolean saveSnapshot) {
        JSONObject snapshot;
        synchronized (STATE_LOCK) {
            String provider = CapabilityManager.resolveIsland(this)
                    .optString("provider", CapabilityManager.PROVIDER_NOTIFICATION);
            boolean active = state.optBoolean("running", false)
                    && ("running".equals(state.optString("status", "running"))
                    || "starting".equals(state.optString("status", "running"))
                    || "completed".equals(state.optString("status", "running")));
            put(state, "islandProvider", provider);
            put(state, "islandVisible", active
                    && !CapabilityManager.PROVIDER_NOTIFICATION.equals(provider));
            snapshot = clone(state);
        }
        runtimeState = snapshot;
        STATE_VERSION.incrementAndGet();
        refreshIslandOverlay(snapshot);
        refreshTileIfStateChanged(snapshot);
        if (saveSnapshot) {
            persistState();
        }
    }

    private void refreshTileIfStateChanged(JSONObject snapshot) {
        String signature = (snapshot.optBoolean("running", false) ? "1" : "0")
                + "|" + snapshot.optString("status", "")
                + "|" + snapshot.optString("mode", "")
                + "|" + snapshot.optString("lastError", "")
                + "|" + snapshot.optString("label", "")
                + "|" + snapshot.optDouble("lat", 0.0)
                + "|" + snapshot.optDouble("lon", 0.0);
        if (signature.equals(lastTileRefreshSignature)) {
            return;
        }
        lastTileRefreshSignature = signature;
        requestTileRefresh(this);
    }

    private void refreshIslandOverlay(JSONObject snapshot) {
        if (mainHandler == null) {
            return;
        }
        boolean wanted = snapshot.optBoolean("running", false)
                && CapabilityManager.PROVIDER_OVERLAY.equals(
                snapshot.optString("islandProvider", ""));
        final JSONObject update = clone(snapshot);
        final long generation = runGeneration.get();
        mainHandler.post(() -> {
            if (generation != runGeneration.get()) {
                return;
            }
            if (!wanted || !running || stopRequested) {
                hideIslandInternal();
                return;
            }
            if (!CapabilityManager.overlayAllowed(this)) {
                hideIslandInternal();
                return;
            }
            if (islandOverlay == null) {
                islandOverlay = new IslandOverlay(this, () -> {
                    Intent open = new Intent(SimulationService.this, MainActivity.class)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                                    | Intent.FLAG_ACTIVITY_SINGLE_TOP
                                    | Intent.FLAG_ACTIVITY_CLEAR_TOP);
                    try {
                        startActivity(open);
                    } catch (RuntimeException ignored) {
                    }
                });
                if (!islandOverlay.show()) {
                    islandOverlay = null;
                    return;
                }
            }
            islandOverlay.update(update);
        });
    }

    private void persistState() {
        JSONObject snapshot;
        synchronized (STATE_LOCK) {
            snapshot = clone(state);
        }
        AppRepository.saveSimulation(this, snapshot);
    }

    private boolean isRouteMode() {
        synchronized (STATE_LOCK) {
            return "route".equals(state.optString("mode", "fixed"));
        }
    }

    private boolean isFixedMode() {
        synchronized (STATE_LOCK) {
            return "fixed".equals(state.optString("mode", "fixed"))
                    && "running".equals(state.optString("status", "running"));
        }
    }

    private void putRuntimeChecked(String key, Object value) {
        synchronized (STATE_LOCK) {
            put(state, key, value);
        }
        publishRuntime(false);
    }

    private static JSONArray toJson(double[][] points) {
        JSONArray array = new JSONArray();
        for (double[] point : points) {
            JSONArray pair = new JSONArray();
            try {
                pair.put(point[0]);
                pair.put(point[1]);
            } catch (JSONException ignored) {
            }
            array.put(pair);
        }
        return array;
    }

    private static JSONObject clone(JSONObject value) {
        try {
            return new JSONObject(value.toString());
        } catch (JSONException ignored) {
            return new JSONObject();
        }
    }

    private static void copyInto(JSONObject target, JSONObject source) {
        if (source == null) {
            return;
        }
        java.util.Iterator<String> keys = source.keys();
        while (keys.hasNext()) {
            String key = keys.next();
            try {
                target.put(key, source.get(key));
            } catch (JSONException ignored) {
            }
        }
    }

    private static void put(JSONObject object, String key, Object value) {
        try {
            object.put(key, value);
        } catch (JSONException ignored) {
        }
    }

    private static String readString(JSONObject object, String key, String fallback) {
        synchronized (STATE_LOCK) {
            return object.optString(key, fallback);
        }
    }

    private static boolean readBoolean(JSONObject object, String key, boolean fallback) {
        synchronized (STATE_LOCK) {
            return object.optBoolean(key, fallback);
        }
    }

    private static String safeMessage(Throwable error) {
        String message = error.getMessage();
        return message == null || message.length() == 0 ? error.getClass().getSimpleName() : message;
    }

    private static String join(List<String> values) {
        StringBuilder builder = new StringBuilder();
        for (String value : values) {
            if (builder.length() > 0) {
                builder.append(',');
            }
            builder.append(value);
        }
        return builder.toString();
    }
}
