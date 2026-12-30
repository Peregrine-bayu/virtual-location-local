package com.hopefactory2021.fakegpslocation;

import android.Manifest;
import android.app.Activity;
import android.app.StatusBarManager;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.drawable.Icon;
import android.graphics.Insets;
import android.location.Address;
import android.location.Geocoder;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.provider.Settings;
import android.util.Log;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.Window;
import android.view.WindowInsetsController;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.window.OnBackInvokedCallback;
import android.window.OnBackInvokedDispatcher;
import android.webkit.ConsoleMessage;
import android.webkit.JavascriptInterface;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class MainActivity extends Activity {
    private static final String TAG = "VirtualLocation";
    private static final String MAP_URL = "file:///android_asset/map/index.html";
    private static final int REQUEST_LOCATION_PERMISSION = 5001;
    private static final int REQUEST_NOTIFICATION_PERMISSION = 5002;
    private static final String PROMPT_PREFS = "permission_prompt_state";
    private static final long DIAGNOSTICS_CACHE_MS = 12000L;
    static final String EXTRA_OPEN_REQUIREMENTS =
            "com.hopefactory2021.fakegpslocation.extra.OPEN_REQUIREMENTS";

    private WebView webView;
    private Handler mainHandler;
    private ExecutorService networkExecutor;
    private boolean pageLoaded;
    private int pendingNotificationRefresh;
    private boolean openRequirementsWhenReady;
    private volatile boolean tileAddRequestPending;
    private volatile JSONObject diagnosticsCache;
    private volatile long diagnosticsCacheAt;
    private Object backCallback;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        openRequirementsWhenReady = getIntent() != null
                && getIntent().getBooleanExtra(EXTRA_OPEN_REQUIREMENTS, false);
        configureEdgeToEdge();
        registerBackCallback();
        mainHandler = new Handler(Looper.getMainLooper());
        networkExecutor = Executors.newFixedThreadPool(2);
        ShizukuController.attach(this, () -> mainHandler.post(this::notifyNativeState));
        webView = createWebView();
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(launchSurfaceColor());
        root.addView(webView, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));
        setContentView(root);
        installInsetsListener(root);
        webView.loadUrl(MAP_URL);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (pageLoaded) {
            notifyNativeState();
            openRequirementsIfReady();
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (intent != null && intent.getBooleanExtra(EXTRA_OPEN_REQUIREMENTS, false)) {
            openRequirementsWhenReady = true;
            openRequirementsIfReady();
        }
    }

    @Override
    protected void onDestroy() {
        unregisterBackCallback();
        ShizukuController.detach();
        if (networkExecutor != null) {
            networkExecutor.shutdownNow();
        }
        if (webView != null) {
            webView.removeJavascriptInterface("Android");
            webView.stopLoading();
            webView.destroy();
            webView = null;
        }
        super.onDestroy();
    }

    @Override
    public void onBackPressed() {
        handleBackRequested();
    }

    private void handleBackRequested() {
        if (webView == null || !pageLoaded) {
            finish();
            return;
        }
        webView.evaluateJavascript(
                "(window.VLNative && window.VLNative.handleBack) ? window.VLNative.handleBack() : false",
                value -> {
                    if (!"true".equals(value)) {
                        finish();
                    }
                });
    }

    private void registerBackCallback() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return;
        }
        OnBackInvokedCallback callback = this::handleBackRequested;
        backCallback = callback;
        getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                OnBackInvokedDispatcher.PRIORITY_DEFAULT, callback);
    }

    private void unregisterBackCallback() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return;
        }
        if (backCallback instanceof OnBackInvokedCallback) {
            getOnBackInvokedDispatcher().unregisterOnBackInvokedCallback(
                    (OnBackInvokedCallback) backCallback);
        }
        backCallback = null;
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        notifyNativeState();
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        configureEdgeToEdge();
        notifyNativeState();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_NOTIFICATION_PERMISSION) {
            pendingNotificationRefresh = 0;
            maybeStartPendingFixed();
        }
        notifyNativeState();
    }

    private void configureEdgeToEdge() {
        Window window = getWindow();
        boolean dark = (getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        window.setStatusBarColor(Color.TRANSPARENT);
        window.setNavigationBarColor(Color.TRANSPARENT);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.setDecorFitsSystemWindows(false);
            View decor = window.getDecorView();
            decor.post(() -> applySystemBarAppearance(window, dark));
        } else {
            window.getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                            | (!dark ? View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR : 0)
                            | (!dark && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                            ? View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR : 0));
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            WindowManager.LayoutParams attributes = window.getAttributes();
            attributes.layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            window.setAttributes(attributes);
        }
    }

    private void applySystemBarAppearance(Window window, boolean dark) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            return;
        }
        WindowInsetsController controller;
        try {
            controller = window.getInsetsController();
        } catch (RuntimeException ignored) {
            return;
        }
        if (controller == null) {
            return;
        }
        int mask = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
        controller.setSystemBarsAppearance(dark ? 0 : mask, mask);
    }

    private void installInsetsListener(View root) {
        root.setOnApplyWindowInsetsListener((view, insets) -> {
            int top;
            int bottom;
            int left;
            int right;
            int imeBottom = 0;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Insets bars = insets.getInsets(
                        WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                top = bars.top;
                bottom = bars.bottom;
                left = bars.left;
                right = bars.right;
                imeBottom = insets.getInsets(WindowInsets.Type.ime()).bottom;
            } else {
                top = insets.getSystemWindowInsetTop();
                bottom = insets.getSystemWindowInsetBottom();
                left = insets.getSystemWindowInsetLeft();
                right = insets.getSystemWindowInsetRight();
            }
            // With edge-to-edge enabled, the IME is delivered as an inset rather than
            // resizing the decor view automatically. Shrink the WebView surface so focused
            // inputs and bottom sheets remain visible above the keyboard.
            view.setPadding(0, 0, 0, imeBottom);
            int webBottom = imeBottom > bottom ? 0 : bottom;
            float density = getResources().getDisplayMetrics().density;
            callJs("window.VLNative && window.VLNative.setSafeArea("
                    + (top / density) + "," + (webBottom / density) + ","
                    + (left / density) + "," + (right / density) + ")");
            return insets;
        });
        root.requestApplyInsets();
    }

    private WebView createWebView() {
        WebView view = new WebView(this);
        view.setBackgroundColor(launchSurfaceColor());
        view.setOverScrollMode(View.OVER_SCROLL_NEVER);
        WebSettings settings = view.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setAllowFileAccess(true);
        settings.setAllowContentAccess(false);
        settings.setCacheMode(WebSettings.LOAD_DEFAULT);
        settings.setJavaScriptCanOpenWindowsAutomatically(false);
        settings.setSupportMultipleWindows(false);
        settings.setGeolocationEnabled(false);
        settings.setMediaPlaybackRequiresUserGesture(true);
        float fontScale = getResources().getConfiguration().fontScale;
        settings.setTextZoom(Math.max(85, Math.min(150, Math.round(fontScale * 100f))));
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            settings.setSafeBrowsingEnabled(true);
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN) {
            //noinspection deprecation
            settings.setAllowFileAccessFromFileURLs(false);
            //noinspection deprecation
            settings.setAllowUniversalAccessFromFileURLs(false);
        }
        view.addJavascriptInterface(new NativeBridge(), "Android");
        view.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onConsoleMessage(ConsoleMessage message) {
                if (message.messageLevel() == ConsoleMessage.MessageLevel.ERROR) {
                    Log.e(TAG, message.message() + " @" + message.sourceId() + ":" + message.lineNumber());
                }
                return true;
            }
        });
        view.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView webView, WebResourceRequest request) {
                Uri uri = request.getUrl();
                return handleExternalUrl(uri);
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView webView, String url) {
                return handleExternalUrl(Uri.parse(url));
            }

            @Override
            public void onPageFinished(WebView webView, String url) {
                pageLoaded = true;
                notifyNativeState();
                openRequirementsIfReady();
                rootRequestInsets(webView);
            }

            @Override
            public boolean onRenderProcessGone(WebView webView, RenderProcessGoneDetail detail) {
                Log.e(TAG, "WebView renderer gone, didCrash=" + detail.didCrash());
                recreate();
                return true;
            }
        });
        return view;
    }

    private int launchSurfaceColor() {
        boolean dark = (getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        return dark ? Color.rgb(19, 19, 20) : Color.rgb(242, 245, 244);
    }

    private void rootRequestInsets(WebView target) {
        View parent = (View) target.getParent();
        if (parent != null) {
            parent.requestApplyInsets();
        }
    }

    private boolean isInternalUrl(Uri uri) {
        if (uri == null) {
            return true;
        }
        String value = uri.toString();
        return value.startsWith("file:///android_asset/map/") || "about:blank".equals(value);
    }

    private boolean handleExternalUrl(Uri uri) {
        if (isInternalUrl(uri)) {
            return false;
        }
        String scheme = uri == null ? "" : uri.getScheme();
        if ("https".equalsIgnoreCase(scheme) || "http".equalsIgnoreCase(scheme)) {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, uri));
            } catch (RuntimeException ignored) {
            }
        }
        return true;
    }

    private void notifyNativeState() {
        if (webView == null || !pageLoaded) {
            return;
        }
        callJs("window.VLNative && window.VLNative.refreshFromNative()");
    }

    private void openRequirementsIfReady() {
        if (!openRequirementsWhenReady || webView == null || !pageLoaded) {
            return;
        }
        openRequirementsWhenReady = false;
        callJs("window.VLNative && window.VLNative.openRequirements()");
    }

    private void callJs(String script) {
        if (webView == null || !pageLoaded) {
            return;
        }
        webView.evaluateJavascript(script, null);
    }

    private void startSimulationService(Intent intent) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(intent);
            } else {
                startService(intent);
            }
        } catch (RuntimeException error) {
            Log.e(TAG, "Unable to start simulation service", error);
        }
    }

    private JSONObject buildState(boolean fresh) {
        JSONObject state = new JSONObject();
        JSONObject data = AppRepository.getData(this);
        JSONObject simulation = SimulationService.getState(this);
        JSONArray blockers = SimulationService.missingStartBlockers(this);
        long now = System.currentTimeMillis();
        JSONObject diagnostics = diagnosticsCache;
        if (fresh || diagnostics == null || now - diagnosticsCacheAt >= DIAGNOSTICS_CACHE_MS) {
            diagnostics = DeviceDiagnostics.collect(this);
            diagnosticsCache = diagnostics;
            diagnosticsCacheAt = now;
        }
        PackageInfo packageInfo = null;
        try {
            packageInfo = getPackageManager().getPackageInfo(getPackageName(), 0);
        } catch (PackageManager.NameNotFoundException ignored) {
        }
        try {
            state.put("data", data);
            state.put("simulation", simulation);
            state.put("blockers", blockers);
            state.put("environment", environmentState());
            state.put("diagnostics", diagnostics);
            state.put("update", UpdateManager.getState(this));
            state.put("versionName", packageInfo == null || packageInfo.versionName == null
                    ? "" : packageInfo.versionName);
            state.put("versionCode", packageInfo == null ? 0L
                    : Build.VERSION.SDK_INT >= Build.VERSION_CODES.P
                    ? packageInfo.getLongVersionCode() : packageInfo.versionCode);
            state.put("packageName", getPackageName());
            state.put("now", now);
        } catch (JSONException ignored) {
        }
        return state;
    }

    private JSONObject environmentState() {
        JSONObject env = new JSONObject();
        LocationManager locationManager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        PowerManager powerManager = (PowerManager) getSystemService(Context.POWER_SERVICE);
        boolean fine = checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        boolean notifications = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
                || checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
        boolean locationEnabled = false;
        try {
            locationEnabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P
                    ? locationManager != null && locationManager.isLocationEnabled()
                    : locationManager != null
                    && (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
                    || locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER));
        } catch (Throwable ignored) {
        }
        boolean developerOptions;
        try {
            developerOptions = Settings.Global.getInt(getContentResolver(), Settings.Global.DEVELOPMENT_SETTINGS_ENABLED, 0) != 0;
        } catch (Throwable ignored) {
            developerOptions = false;
        }
        boolean batteryExempt = false;
        try {
            batteryExempt = powerManager != null
                    && powerManager.isIgnoringBatteryOptimizations(getPackageName());
        } catch (Throwable ignored) {
        }
        boolean overlay = Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(this);
        try {
            env.put("fineLocation", fine);
            env.put("notifications", notifications);
            env.put("mockLocation", SimulationService.mockLocationAllowed(this));
            env.put("locationEnabled", locationEnabled);
            env.put("developerOptions", developerOptions);
            env.put("batteryExempt", batteryExempt);
            env.put("overlay", overlay);
            JSONObject island = CapabilityManager.resolveIsland(this);
            env.put("island", island);
            env.put("liveCapsule", island.optBoolean("systemAllowed", false));
            env.put("shizuku", ShizukuController.status(this));
            JSONObject privilege = CapabilityManager.privilegeState(this);
            JSONObject root = RootSetup.status(this);
            java.util.Iterator<String> rootKeys = root.keys();
            while (rootKeys.hasNext()) {
                String key = rootKeys.next();
                privilege.put(key, root.get(key));
            }
            env.put("privilege", privilege);
            env.put("serviceRunning", SimulationService.isSimulationServiceRunning(this));
            env.put("quickTile", QuickTileState.snapshot(this));
            env.put("manufacturer", Build.MANUFACTURER);
            env.put("model", Build.MODEL);
            env.put("androidRelease", Build.VERSION.RELEASE);
            env.put("sdkInt", Build.VERSION.SDK_INT);
            env.put("securityPatch", Build.VERSION.SECURITY_PATCH);
            env.put("supportedAbis", Build.SUPPORTED_ABIS == null
                    ? "" : android.text.TextUtils.join(",", Build.SUPPORTED_ABIS));
            env.put("locale", AppRepository.systemLocaleTag(this));
            env.put("systemLanguage", AppRepository.systemLanguage(this));
        } catch (JSONException ignored) {
        }
        return env;
    }

    private void requestLocationPermission() {
        runOnUiThread(() -> {
            if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)
                    == PackageManager.PERMISSION_GRANTED) {
                notifyNativeState();
                return;
            }
            boolean asked = getSharedPreferences(PROMPT_PREFS, MODE_PRIVATE)
                    .getBoolean("location", false);
            if (asked && !shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_FINE_LOCATION)) {
                try {
                    startActivity(appDetailsIntent());
                } catch (RuntimeException ignored) {
                }
                return;
            }
            getSharedPreferences(PROMPT_PREFS, MODE_PRIVATE)
                    .edit()
                    .putBoolean("location", true)
                    .apply();
            requestPermissions(
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION},
                    REQUEST_LOCATION_PERMISSION);
        });
    }

    private void requestNotificationPermission() {
        runOnUiThread(() -> {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
                    || checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                    == PackageManager.PERMISSION_GRANTED) {
                notifyNativeState();
                return;
            }
            boolean asked = getSharedPreferences(PROMPT_PREFS, MODE_PRIVATE)
                    .getBoolean("notifications", false);
            if (asked && !shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)) {
                openSetting("notifications");
                return;
            }
            getSharedPreferences(PROMPT_PREFS, MODE_PRIVATE)
                    .edit()
                    .putBoolean("notifications", true)
                    .apply();
            requestPermissions(
                    new String[]{Manifest.permission.POST_NOTIFICATIONS},
                    REQUEST_NOTIFICATION_PERMISSION);
        });
    }

    private void openSetting(String target) {
        runOnUiThread(() -> {
            try {
                Intent intent;
                boolean developmentEnabled;
                try {
                    developmentEnabled = Settings.Global.getInt(
                            getContentResolver(),
                            Settings.Global.DEVELOPMENT_SETTINGS_ENABLED,
                            0) != 0;
                } catch (Throwable ignored) {
                    developmentEnabled = false;
                }
                if ("permission_mock_location".equals(target) || "developer_options".equals(target)) {
                    intent = new Intent(developmentEnabled
                            ? Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS
                            : Settings.ACTION_DEVICE_INFO_SETTINGS);
                    if ("permission_mock_location".equals(target) && developmentEnabled) {
                        intent.putExtra(":settings:fragment_args_key", "mock_location_app");
                        Bundle fragmentArgs = new Bundle();
                        fragmentArgs.putString(":settings:fragment_args_key", "mock_location_app");
                        intent.putExtra(":settings:show_fragment_args", fragmentArgs);
                    }
                } else if ("location".equals(target) || "location_switch_off".equals(target)) {
                    intent = new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS);
                } else if ("battery".equals(target)) {
                    intent = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
                            .setData(Uri.parse("package:" + getPackageName()));
                } else if ("overlay".equals(target)) {
                    intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION)
                            .setData(Uri.parse("package:" + getPackageName()));
                } else if ("notifications".equals(target)) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        intent = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                .putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName());
                    } else {
                        intent = appDetailsIntent();
                    }
                } else if ("shizuku".equals(target)) {
                    intent = new Intent(Intent.ACTION_VIEW,
                            Uri.parse("https://shizuku.rikka.app/download/"));
                } else if ("shizuku_manager".equals(target)) {
                    intent = getPackageManager().getLaunchIntentForPackage(
                            "moe.shizuku.privileged.api");
                    if (intent == null) {
                        intent = new Intent(Intent.ACTION_VIEW,
                                Uri.parse("https://shizuku.rikka.app/download/"));
                    }
                } else if ("permission_location".equals(target)) {
                    requestLocationPermission();
                    return;
                } else {
                    intent = appDetailsIntent();
                }
                startActivity(intent);
            } catch (RuntimeException error) {
                try {
                    startActivity(new Intent(Settings.ACTION_SETTINGS));
                } catch (RuntimeException ignored) {
                }
            }
        });
    }

    private Intent appDetailsIntent() {
        return new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                .setData(Uri.fromParts("package", getPackageName(), null));
    }

    private JSONObject searchPlaces(String rawQuery) {
        JSONObject result = new JSONObject();
        JSONArray items = new JSONArray();
        String query = rawQuery == null ? "" : rawQuery.trim();
        try {
            result.put("query", query);
            if (query.length() == 0) {
                result.put("items", items);
                return result;
            }
            GeoMath.ParsedCoordinate parsed = GeoMath.parseCoordinates(query);
            if (parsed != null) {
                items.put(new JSONObject()
                        .put("lat", parsed.lat)
                        .put("lon", parsed.lon)
                        .put("label", GeoMath.formatCoordinate(parsed.lat) + ", " + GeoMath.formatCoordinate(parsed.lon))
                        .put("address", "WGS-84")
                        .put("source", "coordinates"));
                result.put("items", items);
                return result;
            }
            try {
                items = searchPhoton(query);
            } catch (Throwable error) {
                Log.w(TAG, "Photon search failed", error);
            }
            if (items.length() == 0) {
                items = searchGeocoder(query);
            }
            result.put("items", items);
        } catch (Throwable error) {
            try {
                result.put("items", items);
                result.put("error", error.getClass().getSimpleName());
            } catch (JSONException ignored) {
            }
        }
        return result;
    }

    private JSONArray searchPhoton(String query) throws Exception {
        boolean english = "en".equals(preferredLanguage());
        String url = "https://photon.komoot.io/api/?q="
                + URLEncoder.encode(query, StandardCharsets.UTF_8.name())
                + "&limit=8&lang=" + (english ? "en" : "zh");
        JSONObject json = readJson(url);
        JSONArray features = json.optJSONArray("features");
        JSONArray out = new JSONArray();
        if (features == null) {
            return out;
        }
        for (int i = 0; i < features.length(); i++) {
            JSONObject feature = features.optJSONObject(i);
            JSONObject geometry = feature == null ? null : feature.optJSONObject("geometry");
            JSONArray coordinates = geometry == null ? null : geometry.optJSONArray("coordinates");
            if (coordinates == null || coordinates.length() < 2) {
                continue;
            }
            double lon = coordinates.optDouble(0, Double.NaN);
            double lat = coordinates.optDouble(1, Double.NaN);
            if (!GeoMath.valid(lat, lon)) {
                continue;
            }
            JSONObject properties = feature.optJSONObject("properties");
            if (properties == null) {
                properties = new JSONObject();
            }
            String label = geocoderDisplay(properties);
            String address = geocoderAddress(properties);
            out.put(new JSONObject()
                    .put("lat", lat)
                    .put("lon", lon)
                    .put("label", label)
                    .put("address", address)
                    .put("source", "photon"));
            if (out.length() >= 8) {
                break;
            }
        }
        return out;
    }

    private JSONArray searchGeocoder(String query) {
        JSONArray out = new JSONArray();
        try {
            Geocoder geocoder = new Geocoder(this, Locale.getDefault());
            List<Address> addresses = geocoder.getFromLocationName(query, 6);
            if (addresses == null) {
                return out;
            }
            for (Address address : addresses) {
                if (address == null || !GeoMath.valid(address.getLatitude(), address.getLongitude())) {
                    continue;
                }
                String label = nonEmpty(address.getFeatureName(), address.getAddressLine(0));
                out.put(new JSONObject()
                        .put("lat", address.getLatitude())
                        .put("lon", address.getLongitude())
                        .put("label", label)
                        .put("address", nonEmpty(address.getAddressLine(0), ""))
                        .put("source", "geocoder"));
            }
        } catch (Throwable ignored) {
        }
        return out;
    }

    private JSONObject reverseGeocode(double lat, double lon) {
        JSONObject out = new JSONObject();
        try {
            boolean english = "en".equals(preferredLanguage());
            String url = String.format(Locale.US,
                    "https://photon.komoot.io/reverse?lat=%.7f&lon=%.7f&lang=%s",
                    lat, lon, english ? "en" : "zh");
            JSONObject json = readJson(url);
            JSONArray features = json.optJSONArray("features");
            if (features != null && features.length() > 0) {
                JSONObject feature = features.optJSONObject(0);
                JSONObject properties = feature == null ? null : feature.optJSONObject("properties");
                if (properties != null) {
                    out.put("label", geocoderDisplay(properties));
                    out.put("address", geocoderAddress(properties));
                    out.put("source", "photon");
                    return out;
                }
            }
        } catch (Throwable ignored) {
        }
        try {
            Geocoder geocoder = new Geocoder(this, Locale.getDefault());
            List<Address> addresses = geocoder.getFromLocation(lat, lon, 1);
            if (addresses != null && !addresses.isEmpty()) {
                Address address = addresses.get(0);
                out.put("label", nonEmpty(address.getFeatureName(), address.getAddressLine(0)));
                out.put("address", nonEmpty(address.getAddressLine(0), ""));
                out.put("source", "geocoder");
                return out;
            }
        } catch (Throwable ignored) {
        }
        try {
            out.put("label", GeoMath.formatCoordinate(lat) + ", " + GeoMath.formatCoordinate(lon));
            out.put("address", "");
            out.put("source", "coordinates");
        } catch (JSONException ignored) {
        }
        return out;
    }

    private JSONObject readJson(String urlText) throws Exception {
        HttpURLConnection connection = (HttpURLConnection) new URL(urlText).openConnection();
        connection.setConnectTimeout(3500);
        connection.setReadTimeout(5000);
        connection.setRequestProperty("User-Agent",
                "VirtualLocationLocal (Android; " + getPackageName() + ")");
        connection.setRequestProperty("Accept", "application/json");
        connection.setInstanceFollowRedirects(true);
        try {
            int code = connection.getResponseCode();
            if (code < 200 || code >= 300) {
                throw new IllegalStateException("HTTP " + code);
            }
            StringBuilder builder = new StringBuilder();
            try (InputStream input = connection.getInputStream();
                 BufferedReader reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
                char[] buffer = new char[4096];
                int read;
                int total = 0;
                while ((read = reader.read(buffer)) >= 0) {
                    total += read;
                    if (total > 512 * 1024) {
                        throw new IllegalStateException("Response too large");
                    }
                    builder.append(buffer, 0, read);
                }
            }
            return new JSONObject(builder.toString());
        } finally {
            connection.disconnect();
        }
    }

    private String geocoderDisplay(JSONObject properties) {
        List<String> parts = new ArrayList<>();
        addPart(parts, properties.optString("name", ""));
        String street = properties.optString("street", "");
        String house = properties.optString("housenumber", "");
        if (street.length() > 0) {
            addPart(parts, house.length() > 0 ? house + " " + street : street);
        }
        addPart(parts, properties.optString("district", ""));
        addPart(parts, properties.optString("city", ""));
        if (parts.isEmpty()) {
            addPart(parts, properties.optString("state", ""));
            addPart(parts, properties.optString("country", ""));
        }
        return joinParts(parts);
    }

    private String geocoderAddress(JSONObject properties) {
        List<String> parts = new ArrayList<>();
        String street = properties.optString("street", "");
        String house = properties.optString("housenumber", "");
        if (street.length() > 0) {
            addPart(parts, house.length() > 0 ? house + " " + street : street);
        }
        addPart(parts, properties.optString("district", ""));
        addPart(parts, properties.optString("city", ""));
        addPart(parts, properties.optString("state", ""));
        addPart(parts, properties.optString("country", ""));
        addPart(parts, properties.optString("postcode", ""));
        return joinParts(parts);
    }

    private static void addPart(List<String> parts, String value) {
        if (value == null) {
            return;
        }
        String clean = value.trim();
        if (clean.length() == 0) {
            return;
        }
        for (String existing : parts) {
            if (existing.equalsIgnoreCase(clean)) {
                return;
            }
        }
        parts.add(clean);
    }

    private static String joinParts(List<String> parts) {
        StringBuilder builder = new StringBuilder();
        for (String part : parts) {
            if (builder.length() > 0) {
                builder.append(" · ");
            }
            builder.append(part);
        }
        return builder.toString();
    }

    private static String nonEmpty(String first, String fallback) {
        return first == null || first.trim().length() == 0 ? (fallback == null ? "" : fallback) : first;
    }

    private String preferredLanguage() {
        JSONObject settings = AppRepository.getData(this).optJSONObject("settings");
        String preference = settings == null
                ? "system"
                : settings.optString("language", "system");
        if ("en".equals(preference) || "zh".equals(preference)) {
            return preference;
        }
        return AppRepository.systemLanguage(this);
    }

    private void maybeStartPendingFixed() {
        // Permission results are followed by a fresh JS state poll; the user can tap Start again.
    }

    private final class NativeBridge {
        @JavascriptInterface
        public String getStateJson() {
            return buildState(false).toString();
        }

        @JavascriptInterface
        public String getStateJsonFresh() {
            return buildState(true).toString();
        }

        @JavascriptInterface
        public String saveSelection(String json) {
            try {
                JSONObject updated = AppRepository.saveSelection(MainActivity.this, new JSONObject(json));
                runOnUiThread(() -> SimulationService.requestTileRefresh(MainActivity.this));
                return updated.toString();
            } catch (Throwable ignored) {
                return AppRepository.getData(MainActivity.this).toString();
            }
        }

        @JavascriptInterface
        public String toggleFavorite(String json) {
            try {
                return AppRepository.toggleFavorite(MainActivity.this, new JSONObject(json)).toString();
            } catch (Throwable ignored) {
                return AppRepository.getData(MainActivity.this).toString();
            }
        }

        @JavascriptInterface
        public String deleteItem(String type, String id) {
            if (!"recents".equals(type) && !"favorites".equals(type) && !"routes".equals(type)) {
                return AppRepository.getData(MainActivity.this).toString();
            }
            return AppRepository.deleteDataItem(MainActivity.this, type, id).toString();
        }

        @JavascriptInterface
        public String clearRecents() {
            return AppRepository.clearRecents(MainActivity.this).toString();
        }

        @JavascriptInterface
        public String updateSettings(String json) {
            try {
                JSONObject updated = AppRepository.updateSettings(
                        MainActivity.this, new JSONObject(json));
                if (SimulationService.isSimulationServiceRunning(MainActivity.this)) {
                    runOnUiThread(() -> startSimulationService(
                            new Intent(MainActivity.this, SimulationService.class)
                                    .setAction(SimulationService.ACTION_REFRESH_ISLAND)));
                }
                runOnUiThread(() -> SimulationService.requestTileRefresh(MainActivity.this));
                return updated.toString();
            } catch (Throwable ignored) {
                return AppRepository.getData(MainActivity.this).toString();
            }
        }

        @JavascriptInterface
        public String saveRoute(String json) {
            try {
                return AppRepository.saveRoute(MainActivity.this, new JSONObject(json)).toString();
            } catch (Throwable ignored) {
                return AppRepository.getData(MainActivity.this).toString();
            }
        }

        @JavascriptInterface
        public String startFixed(String json) {
            JSONArray blockers = SimulationService.missingStartBlockers(MainActivity.this);
            if (blockers.length() > 0) {
                return attemptResponse(false, "blocked", blockers);
            }
            double lat;
            double lon;
            String label = "";
            String address = "";
            try {
                JSONObject request = new JSONObject(json);
                lat = request.optDouble("lat", Double.NaN);
                lon = request.optDouble("lon", Double.NaN);
                label = request.optString("label", "");
                address = request.optString("address", "");
            } catch (Throwable error) {
                return attemptResponse(false, "invalid_request", new JSONArray());
            }
            if (!GeoMath.valid(lat, lon)) {
                return attemptResponse(false, "invalid_coordinates", new JSONArray());
            }
            Intent intent = new Intent(MainActivity.this, SimulationService.class)
                    .setAction(SimulationService.ACTION_START_FIXED)
                    .putExtra(SimulationService.EXTRA_LAT, lat)
                    .putExtra(SimulationService.EXTRA_LON, lon)
                    .putExtra(SimulationService.EXTRA_LABEL, label)
                    .putExtra(SimulationService.EXTRA_ADDRESS, address);
            runOnUiThread(() -> startSimulationService(intent));
            return attemptResponse(true, "queued", new JSONArray());
        }

        @JavascriptInterface
        public String startRoute(String json) {
            JSONArray blockers = SimulationService.missingStartBlockers(MainActivity.this);
            if (blockers.length() > 0) {
                return attemptResponse(false, "blocked", blockers);
            }
            try {
                JSONObject request = new JSONObject(json);
                JSONArray points = request.optJSONArray("points");
                if (points == null || points.length() < 2) {
                    return attemptResponse(false, "route_needs_two_points", new JSONArray());
                }
                double speedMps = request.optDouble("speedMps", 1.4);
                boolean loop = request.optBoolean("loop", false);
                String name = request.optString("name", "Route");
                Intent intent = new Intent(MainActivity.this, SimulationService.class)
                        .setAction(SimulationService.ACTION_START_ROUTE)
                        .putExtra(SimulationService.EXTRA_POINTS, points.toString())
                        .putExtra(SimulationService.EXTRA_ROUTE_NAME, name)
                        .putExtra(SimulationService.EXTRA_SPEED_MPS, speedMps)
                        .putExtra(SimulationService.EXTRA_LOOP, loop);
                runOnUiThread(() -> startSimulationService(intent));
                return attemptResponse(true, "queued", new JSONArray());
            } catch (Throwable error) {
                return attemptResponse(false, "invalid_request", new JSONArray());
            }
        }

        @JavascriptInterface
        public String stopSimulation() {
            runOnUiThread(() -> startSimulationService(
                    new Intent(MainActivity.this, SimulationService.class)
                            .setAction(SimulationService.ACTION_STOP)));
            return "{\"stopping\":true}";
        }

        @JavascriptInterface
        public String showJoystick() {
            runOnUiThread(() -> startSimulationService(
                    new Intent(MainActivity.this, SimulationService.class)
                            .setAction(SimulationService.ACTION_SHOW_JOYSTICK)));
            return "{\"queued\":true}";
        }

        @JavascriptInterface
        public String hideJoystick() {
            runOnUiThread(() -> startSimulationService(
                    new Intent(MainActivity.this, SimulationService.class)
                            .setAction(SimulationService.ACTION_HIDE_JOYSTICK)));
            return "{\"queued\":true}";
        }

        @JavascriptInterface
        public void requestLocationPermission() {
            MainActivity.this.requestLocationPermission();
        }

        @JavascriptInterface
        public void openSetting(String target) {
            MainActivity.this.openSetting(target);
        }

        @JavascriptInterface
        public void searchPlaces(String query, String requestId) {
            networkExecutor.execute(() -> {
                JSONObject result = MainActivity.this.searchPlaces(query);
                mainHandler.post(() -> callJs("window.VLNative && window.VLNative.onSearch("
                        + JSONObject.quote(requestId) + "," + result + ")"));
            });
        }

        @JavascriptInterface
        public void reverseGeocode(double lat, double lon, String requestId) {
            networkExecutor.execute(() -> {
                JSONObject result = MainActivity.this.reverseGeocode(lat, lon);
                mainHandler.post(() -> callJs("window.VLNative && window.VLNative.onReverseGeocode("
                        + JSONObject.quote(requestId) + "," + result + ")"));
            });
        }

        @JavascriptInterface
        public void copyText(String text) {
            runOnUiThread(() -> {
                ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                if (clipboard != null) {
                    clipboard.setPrimaryClip(ClipData.newPlainText("Virtual Location", text == null ? "" : text));
                }
            });
        }

        @JavascriptInterface
        public void shareText(String text, String title) {
            runOnUiThread(() -> {
                Intent intent = new Intent(Intent.ACTION_SEND)
                        .setType("text/plain")
                        .putExtra(Intent.EXTRA_TEXT, text == null ? "" : text);
                if (title != null && title.length() > 0) {
                    intent.putExtra(Intent.EXTRA_SUBJECT, title);
                }
                try {
                    startActivity(Intent.createChooser(intent, title));
                } catch (RuntimeException ignored) {
                }
            });
        }

        @JavascriptInterface
        public void haptic(String kind) {
            runOnUiThread(() -> {
                if (webView == null) {
                    return;
                }
                int effect = HapticFeedbackConstants.CLOCK_TICK;
                if ("confirm".equals(kind)) {
                    effect = HapticFeedbackConstants.CONTEXT_CLICK;
                } else if ("boundary".equals(kind)) {
                    effect = HapticFeedbackConstants.GESTURE_END;
                }
                webView.performHapticFeedback(effect);
            });
        }

        @JavascriptInterface
        public String exportData() {
            return AppRepository.exportAll(MainActivity.this).toString();
        }

        @JavascriptInterface
        public void requestNotificationPermission() {
            MainActivity.this.requestNotificationPermission();
        }

        @JavascriptInterface
        public String prepareWithShizuku() {
            return ShizukuController.requestPrepare(
                    MainActivity.this,
                    () -> mainHandler.post(MainActivity.this::notifyNativeState)).toString();
        }

        @JavascriptInterface
        public String prepareWithRoot() {
            return RootSetup.prepare(
                    MainActivity.this,
                    () -> mainHandler.post(MainActivity.this::notifyNativeState)).toString();
        }

        @JavascriptInterface
        public String checkForUpdates() {
            return UpdateManager.check(
                    MainActivity.this,
                    () -> mainHandler.post(MainActivity.this::notifyNativeState)).toString();
        }

        @JavascriptInterface
        public String refreshUpdates() {
            return UpdateManager.refresh(
                    MainActivity.this,
                    () -> mainHandler.post(MainActivity.this::notifyNativeState)).toString();
        }

        @JavascriptInterface
        public String downloadUpdate() {
            return UpdateManager.download(
                    MainActivity.this,
                    () -> mainHandler.post(MainActivity.this::notifyNativeState)).toString();
        }

        @JavascriptInterface
        public String installUpdate() {
            runOnUiThread(() -> UpdateManager.install(
                    MainActivity.this,
                    () -> mainHandler.post(MainActivity.this::notifyNativeState)));
            return "{\"accepted\":true,\"code\":\"install_requested\"}";
        }

        @JavascriptInterface
        public String addQuickSettingsTile() {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                return quickTileResponse(false, "tile_manual_required");
            }
            if (tileAddRequestPending) {
                return quickTileResponse(true, "tile_add_requested");
            }
            try {
                StatusBarManager manager = getSystemService(StatusBarManager.class);
                if (manager == null) {
                    return quickTileResponse(false, "tile_add_failed");
                }
                ComponentName component = new ComponentName(
                        getPackageName(),
                        "com.hopefactory2021.fakegpslocation.VirtualLocationTileService");
                tileAddRequestPending = true;
                manager.requestAddTileService(
                        component,
                        getString(R.string.quick_tile_label),
                        Icon.createWithResource(MainActivity.this, R.drawable.ic_notification),
                        getMainExecutor(),
                        result -> {
                            tileAddRequestPending = false;
                            String code;
                            if (result == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED) {
                                code = "tile_added";
                            } else if (result == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED) {
                                code = "tile_already_added";
                            } else {
                                code = "tile_add_failed";
                            }
                            finishTileAddRequest(code);
                        });
                return quickTileResponse(true, "tile_add_requested");
            } catch (Throwable error) {
                Log.w(TAG, "Unable to request quick settings tile", error);
                tileAddRequestPending = false;
                QuickTileState.setLastResult(MainActivity.this, "tile_add_failed");
                return quickTileResponse(false, "tile_add_failed");
            }
        }
    }

    private void finishTileAddRequest(String code) {
        QuickTileState.setLastResult(this, code);
        mainHandler.post(() -> callJs("window.VLNative && window.VLNative.onTileRequestResult("
                + JSONObject.quote(code) + ")"));
    }

    private static String quickTileResponse(boolean accepted, String code) {
        JSONObject out = new JSONObject();
        try {
            out.put("accepted", accepted);
            out.put("code", code);
        } catch (JSONException ignored) {
        }
        return out.toString();
    }

    private static String attemptResponse(boolean accepted, String code, JSONArray blockers) {
        JSONObject out = new JSONObject();
        try {
            out.put("accepted", accepted);
            out.put("code", code);
            out.put("blockers", blockers);
        } catch (JSONException ignored) {
        }
        return out.toString();
    }
}
