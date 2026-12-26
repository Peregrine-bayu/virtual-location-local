package com.hopefactory2021.fakegpslocation;

import android.app.ActivityManager;
import android.app.KeyguardManager;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.content.res.Configuration;
import android.location.LocationManager;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Environment;
import android.os.StatFs;
import android.provider.Settings;
import android.util.DisplayMetrics;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.security.MessageDigest;
import java.util.Locale;
import java.util.TimeZone;

final class DeviceDiagnostics {
    private DeviceDiagnostics() {
    }

    static JSONObject collect(Context context) {
        JSONObject out = new JSONObject();
        try {
            out.put("device", device(context));
            out.put("system", system(context));
            out.put("memory", memory(context));
            out.put("storage", storage(context));
            out.put("battery", battery(context));
            out.put("network", network(context));
            out.put("location", location(context));
            out.put("display", display(context));
            JSONObject privacy = new JSONObject();
            privacy.put("personalContentCollected", false);
            privacy.put("deviceIdentifiersCollected", false);
            privacy.put("cloudUpload", false);
            out.put("privacy", privacy);
        } catch (JSONException ignored) {
        }
        return out;
    }

    private static JSONObject device(Context context) {
        JSONObject out = new JSONObject();
        put(out, "manufacturer", value(Build.MANUFACTURER));
        put(out, "brand", value(Build.BRAND));
        put(out, "model", value(Build.MODEL));
        put(out, "device", value(Build.DEVICE));
        put(out, "product", value(Build.PRODUCT));
        put(out, "board", value(Build.BOARD));
        put(out, "hardware", value(Build.HARDWARE));
        put(out, "bootloader", value(Build.BOOTLOADER));
        put(out, "id", value(Build.ID));
        put(out, "display", value(Build.DISPLAY));
        put(out, "fingerprint", limit(Build.FINGERPRINT, 200));
        put(out, "radio", limit(Build.getRadioVersion(), 100));
        put(out, "supportedAbis", join(safe(Build.SUPPORTED_ABIS)));
        put(out, "supported64BitAbis", join(safe(Build.SUPPORTED_64_BIT_ABIS)));
        put(out, "supported32BitAbis", join(safe(Build.SUPPORTED_32_BIT_ABIS)));
        put(out, "cpuCores", Runtime.getRuntime().availableProcessors());
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            put(out, "socManufacturer", value(Build.SOC_MANUFACTURER));
            put(out, "socModel", value(Build.SOC_MODEL));
        }
        put(out, "javaVm", System.getProperty("java.vm.version", ""));
        put(out, "kernel", System.getProperty("os.version", ""));
        put(out, "appSignerSha256", signerSha256(context));
        return out;
    }

    private static JSONObject system(Context context) {
        JSONObject out = new JSONObject();
        Configuration config = context.getResources().getConfiguration();
        put(out, "release", value(Build.VERSION.RELEASE));
        put(out, "sdkInt", Build.VERSION.SDK_INT);
        put(out, "codename", value(Build.VERSION.CODENAME));
        put(out, "securityPatch", value(Build.VERSION.SECURITY_PATCH));
        put(out, "incremental", value(Build.VERSION.INCREMENTAL));
        put(out, "locale", AppRepository.systemLocaleTag(context));
        put(out, "defaultLanguage", Locale.getDefault().toLanguageTag());
        put(out, "timezone", TimeZone.getDefault().getID());
        put(out, "fontScale", config.fontScale);
        put(out, "nightMode", (config.uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES);
        put(out, "touchscreen", config.touchscreen);
        put(out, "keyboard", config.keyboard);
        put(out, "hardKeyboard", config.hardKeyboardHidden);
        put(out, "usbDebugging", settingInt(context,
                Settings.Global.ADB_ENABLED, 0) != 0);
        put(out, "developerOptions", settingInt(context,
                Settings.Global.DEVELOPMENT_SETTINGS_ENABLED, 0) != 0);
        put(out, "accessibilityEnabled", settingInt(context,
                Settings.Secure.ACCESSIBILITY_ENABLED, 0) != 0);
        put(out, "notificationsEnabled", notificationsEnabled(context));
        put(out, "installUnknownApps", canInstallUnknownApps(context));
        put(out, "packageInstaller", installerPackage(context));
        return out;
    }

    private static JSONObject memory(Context context) {
        JSONObject out = new JSONObject();
        ActivityManager manager = (ActivityManager) context
                .getSystemService(Context.ACTIVITY_SERVICE);
        if (manager != null) {
            ActivityManager.MemoryInfo info = new ActivityManager.MemoryInfo();
            manager.getMemoryInfo(info);
            put(out, "totalBytes", info.totalMem);
            put(out, "availableBytes", info.availMem);
            put(out, "thresholdBytes", info.threshold);
            put(out, "lowMemory", info.lowMemory);
            put(out, "memoryClassMb", manager.getMemoryClass());
            put(out, "largeHeapClassMb", manager.getLargeMemoryClass());
        }
        Runtime runtime = Runtime.getRuntime();
        put(out, "runtimeMaxBytes", runtime.maxMemory());
        put(out, "runtimeTotalBytes", runtime.totalMemory());
        put(out, "runtimeFreeBytes", runtime.freeMemory());
        return out;
    }

    private static JSONObject storage(Context context) {
        JSONObject out = new JSONObject();
        try {
            File data = Environment.getDataDirectory();
            StatFs stat = new StatFs(data.getPath());
            put(out, "dataTotalBytes", stat.getTotalBytes());
            put(out, "dataAvailableBytes", stat.getAvailableBytes());
            put(out, "dataFreeBytes", stat.getFreeBytes());
        } catch (Throwable ignored) {
        }
        try {
            File external = context.getExternalFilesDir(null);
            if (external != null) {
                StatFs stat = new StatFs(external.getPath());
                put(out, "appExternalTotalBytes", stat.getTotalBytes());
                put(out, "appExternalAvailableBytes", stat.getAvailableBytes());
            }
        } catch (Throwable ignored) {
        }
        return out;
    }

    private static JSONObject battery(Context context) {
        JSONObject out = new JSONObject();
        try {
            IntentFilter filter = new IntentFilter(Intent.ACTION_BATTERY_CHANGED);
            Intent battery = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                    ? context.registerReceiver(null, filter, Context.RECEIVER_NOT_EXPORTED)
                    : context.registerReceiver(null, filter);
            if (battery != null) {
                int level = battery.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
                int scale = battery.getIntExtra(BatteryManager.EXTRA_SCALE, -1);
                int percent = level >= 0 && scale > 0 ? Math.round(level * 100f / scale) : -1;
                put(out, "percent", percent);
                put(out, "status", battery.getIntExtra(BatteryManager.EXTRA_STATUS, -1));
                put(out, "plugged", battery.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0));
                put(out, "health", battery.getIntExtra(BatteryManager.EXTRA_HEALTH, -1));
                put(out, "temperatureC", battery.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10f);
                put(out, "voltageMv", battery.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1));
                put(out, "technology", battery.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY));
            }
        } catch (Throwable ignored) {
        }
        BatteryManager manager = (BatteryManager) context
                .getSystemService(Context.BATTERY_SERVICE);
        put(out, "charging", manager != null
                && manager.isCharging());
        return out;
    }

    private static JSONObject network(Context context) {
        JSONObject out = new JSONObject();
        ConnectivityManager manager = (ConnectivityManager) context
                .getSystemService(Context.CONNECTIVITY_SERVICE);
        if (manager == null) {
            put(out, "available", false);
            return out;
        }
        Network active = manager.getActiveNetwork();
        put(out, "available", active != null);
        NetworkCapabilities caps = active == null ? null
                : manager.getNetworkCapabilities(active);
        if (caps != null) {
            put(out, "internet", caps.hasCapability(
                    NetworkCapabilities.NET_CAPABILITY_INTERNET));
            put(out, "validated", caps.hasCapability(
                    NetworkCapabilities.NET_CAPABILITY_VALIDATED));
            put(out, "wifi", caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI));
            put(out, "cellular", caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR));
            put(out, "ethernet", caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET));
            put(out, "vpn", caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN));
        }
        put(out, "metered", manager.isActiveNetworkMetered());
        return out;
    }

    private static JSONObject location(Context context) {
        JSONObject out = new JSONObject();
        LocationManager manager = (LocationManager) context
                .getSystemService(Context.LOCATION_SERVICE);
        JSONArray providers = new JSONArray();
        if (manager != null) {
            try {
                for (String provider : manager.getAllProviders()) {
                    JSONObject item = new JSONObject();
                    item.put("name", provider);
                    try {
                        item.put("enabled", manager.isProviderEnabled(provider));
                    } catch (Throwable ignored) {
                        item.put("enabled", false);
                    }
                    providers.put(item);
                }
            } catch (Throwable ignored) {
            }
            try {
                put(out, "locationEnabled", Build.VERSION.SDK_INT >= Build.VERSION_CODES.P
                        ? manager.isLocationEnabled()
                        : manager.isProviderEnabled(LocationManager.GPS_PROVIDER)
                        || manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER));
            } catch (Throwable ignored) {
                put(out, "locationEnabled", false);
            }
        }
        put(out, "providers", providers);
        put(out, "mockLocationAllowed", SimulationService.mockLocationAllowed(context));
        PackageManager packageManager = context.getPackageManager();
        put(out, "gpsHardware", packageManager.hasSystemFeature(
                PackageManager.FEATURE_LOCATION_GPS));
        put(out, "networkLocationHardware", packageManager.hasSystemFeature(
                PackageManager.FEATURE_LOCATION_NETWORK));
        return out;
    }

    private static JSONObject display(Context context) {
        JSONObject out = new JSONObject();
        Configuration config = context.getResources().getConfiguration();
        DisplayMetrics metrics = context.getResources().getDisplayMetrics();
        put(out, "widthDp", config.screenWidthDp);
        put(out, "heightDp", config.screenHeightDp);
        put(out, "smallestWidthDp", config.smallestScreenWidthDp);
        put(out, "widthPx", metrics.widthPixels);
        put(out, "heightPx", metrics.heightPixels);
        put(out, "density", metrics.density);
        put(out, "densityDpi", metrics.densityDpi);
        put(out, "scaledDensity", metrics.scaledDensity);
        put(out, "xdpi", metrics.xdpi);
        put(out, "ydpi", metrics.ydpi);
        put(out, "orientation", config.orientation);
        KeyguardManager keyguard = (KeyguardManager) context
                .getSystemService(Context.KEYGUARD_SERVICE);
        put(out, "deviceLocked", keyguard != null && keyguard.isKeyguardLocked());
        put(out, "deviceSecure", keyguard != null && keyguard.isDeviceSecure());
        return out;
    }

    private static String signerSha256(Context context) {
        try {
            PackageInfo info;
            Signature[] signatures;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                info = context.getPackageManager().getPackageInfo(
                        context.getPackageName(), PackageManager.GET_SIGNING_CERTIFICATES);
                if (info.signingInfo == null) {
                    return "";
                }
                signatures = info.signingInfo.hasMultipleSigners()
                        ? info.signingInfo.getApkContentsSigners()
                        : info.signingInfo.getSigningCertificateHistory();
            } else {
                info = context.getPackageManager().getPackageInfo(
                        context.getPackageName(), PackageManager.GET_SIGNATURES);
                signatures = info.signatures;
            }
            if (signatures == null || signatures.length == 0) {
                return "";
            }
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(signatures[0].toByteArray());
            return hex(hash);
        } catch (Throwable ignored) {
            return "";
        }
    }

    private static String installerPackage(Context context) {
        try {
            PackageManager manager = context.getPackageManager();
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                String installer = manager.getInstallSourceInfo(
                        context.getPackageName()).getInstallingPackageName();
                return installer == null ? "" : installer;
            }
            //noinspection deprecation
            String installer = manager.getInstallerPackageName(context.getPackageName());
            return installer == null ? "" : installer;
        } catch (Throwable ignored) {
            return "";
        }
    }

    private static boolean notificationsEnabled(Context context) {
        NotificationManager manager = (NotificationManager) context
                .getSystemService(Context.NOTIFICATION_SERVICE);
        return manager != null && manager.areNotificationsEnabled();
    }

    private static boolean canInstallUnknownApps(Context context) {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.O
                || context.getPackageManager().canRequestPackageInstalls();
    }

    private static int settingInt(Context context, String key, int fallback) {
        try {
            return Settings.Global.getInt(context.getContentResolver(), key, fallback);
        } catch (Throwable ignored) {
            try {
                return Settings.Secure.getInt(context.getContentResolver(), key, fallback);
            } catch (Throwable ignoredAgain) {
                return fallback;
            }
        }
    }

    private static String hex(byte[] bytes) {
        StringBuilder builder = new StringBuilder(bytes.length * 2);
        for (byte value : bytes) {
            builder.append(String.format(Locale.US, "%02x", value & 0xFF));
        }
        return builder.toString();
    }

    private static String[] safe(String[] values) {
        return values == null ? new String[0] : values;
    }

    private static String join(String[] values) {
        StringBuilder builder = new StringBuilder();
        for (String value : values) {
            if (value == null || value.length() == 0) {
                continue;
            }
            if (builder.length() > 0) {
                builder.append(',');
            }
            builder.append(value);
        }
        return builder.toString();
    }

    private static String value(String value) {
        return value == null ? "" : value;
    }

    private static String limit(String value, int max) {
        String clean = value == null ? "" : value;
        return clean.length() <= max ? clean : clean.substring(0, max);
    }

    private static void put(JSONObject object, String key, Object value) {
        try {
            object.put(key, value == null ? JSONObject.NULL : value);
        } catch (JSONException ignored) {
        }
    }
}
