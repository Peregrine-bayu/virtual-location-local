package com.hopefactory2021.fakegpslocation;

import android.Manifest;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

final class RootSetup {
    interface Listener {
        void onStateChanged();
    }

    private static final String PREFS = "root_setup_state_v1";
    private static final String[] SU_PATHS = {
            "/system/bin/su", "/system/xbin/su", "/sbin/su", "/su/bin/su"
    };
    private static final int TIMEOUT_SECONDS = 18;
    private static volatile boolean running;

    private RootSetup() {
    }

    static JSONObject status(Context context) {
        JSONObject out = new JSONObject();
        boolean available = rootBinaryAvailable();
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        boolean fine = context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
        boolean granted = prefs.getBoolean("last_ok", false)
                && fine && SimulationService.mockLocationAllowed(context);
        put(out, "rootAvailable", available);
        put(out, "rootManager", rootManager());
        put(out, "rootGranted", granted);
        put(out, "rootBusy", running);
        put(out, "lastAction", prefs.getString("last_action", ""));
        put(out, "lastOk", prefs.getBoolean("last_ok", false));
        put(out, "lastMessage", prefs.getString("last_message", ""));
        put(out, "lastAt", prefs.getLong("last_at", 0L));
        return out;
    }

    static JSONObject prepare(Context context, Listener listener) {
        if (!rootBinaryAvailable()) {
            return response(false, "root_not_detected", "No su binary was detected");
        }
        if (running) {
            return response(true, "root_busy", "Root setup is already running");
        }
        running = true;
        final Context appContext = context.getApplicationContext();
        record(appContext, "root_configuring", false, "Waiting for root authorization");
        notifyChanged(listener);
        new Thread(() -> {
            JSONObject result = execute(appContext);
            record(appContext,
                    result.optString("code", "root_setup_failed"),
                    result.optBoolean("accepted", false),
                    result.optString("detail", ""));
            running = false;
            notifyChanged(listener);
        }, "virtual-location-root-setup").start();
        return response(true, "root_requested", "Approve the root prompt");
    }

    private static JSONObject execute(Context context) {
        Process process = null;
        try {
            String pkg = context.getPackageName();
            if (!pkg.matches("[A-Za-z0-9._]+")) {
                return response(false, "invalid_package", "Package name is invalid");
            }
            String postNotification = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                    ? "pm grant " + pkg + " android.permission.POST_NOTIFICATIONS; " : "";
            String promotedNotification = Build.VERSION.SDK_INT >= 36
                    ? "pm grant " + pkg
                    + " android.permission.POST_PROMOTED_NOTIFICATIONS 2>/dev/null; "
                    + "appops set " + pkg + " POST_PROMOTED_NOTIFICATIONS allow; " : "";
            String script =
                    "uid=$(id -u); "
                    + "if [ \"$uid\" != \"0\" ]; then echo ROOT_DENIED; exit 1; fi; "
                    + "pm grant " + pkg + " android.permission.ACCESS_FINE_LOCATION; "
                    + "pm grant " + pkg + " android.permission.ACCESS_COARSE_LOCATION; "
                    + postNotification
                    + promotedNotification
                    + "appops set " + pkg + " android:mock_location allow; "
                    + "appops set " + pkg + " SYSTEM_ALERT_WINDOW allow; "
                    + "appops set " + pkg + " REQUEST_INSTALL_PACKAGES allow; "
                    + "cmd location set-location-enabled true; "
                    + "dumpsys deviceidle whitelist +" + pkg + "; "
                    + "echo ROOT_SETUP_OK";
            process = new ProcessBuilder("su", "-c", script)
                    .redirectErrorStream(true)
                    .start();
            boolean finished = process.waitFor(TIMEOUT_SECONDS, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                return response(false, "root_timeout", "Root command timed out");
            }
            StringBuilder output = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                    process.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (output.length() < 500) {
                        output.append(line).append('\n');
                    }
                }
            }
            int exit = process.exitValue();
            boolean fine = context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)
                    == PackageManager.PERMISSION_GRANTED;
            boolean mock = SimulationService.mockLocationAllowed(context);
            boolean overlay = CapabilityManager.overlayAllowed(context);
            boolean accepted = exit == 0 && fine && mock;
            String code = accepted ? "root_setup_complete"
                    : output.indexOf("ROOT_DENIED") >= 0 ? "root_denied"
                    : "root_setup_partial";
            JSONObject out = response(accepted, code,
                    "exit=" + exit + " fine=" + fine + " mock=" + mock
                            + " overlay=" + overlay + " output="
                            + output.toString().trim().replace('\n', ' '));
            return out;
        } catch (Throwable error) {
            return response(false, "root_setup_failed", safeMessage(error));
        } finally {
            if (process != null && process.isAlive()) {
                process.destroyForcibly();
            }
        }
    }

    private static boolean rootBinaryAvailable() {
        for (String path : SU_PATHS) {
            try {
                if (new File(path).exists()) {
                    return true;
                }
            } catch (Throwable ignored) {
            }
        }
        return new File("/data/adb/magisk").exists()
                || new File("/data/adb/ksu").exists()
                || new File("/data/adb/ap").exists();
    }

    private static String rootManager() {
        if (new File("/data/adb/magisk").exists()) {
            return "Magisk";
        }
        if (new File("/data/adb/ksu").exists() || new File("/data/adb/ksud").exists()) {
            return "KernelSU";
        }
        if (new File("/data/adb/ap").exists() || new File("/data/adb/apd").exists()) {
            return "APatch";
        }
        return rootBinaryAvailable() ? "su" : "";
    }

    private static void record(Context context, String action, boolean ok, String message) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putString("last_action", action == null ? "" : action)
                .putBoolean("last_ok", ok)
                .putString("last_message", message == null ? "" : message)
                .putLong("last_at", System.currentTimeMillis())
                .apply();
    }

    private static void notifyChanged(Listener listener) {
        if (listener != null) {
            listener.onStateChanged();
        }
    }

    private static JSONObject response(boolean accepted, String code, String detail) {
        JSONObject out = new JSONObject();
        put(out, "accepted", accepted);
        put(out, "code", code);
        put(out, "detail", detail == null ? "" : detail);
        return out;
    }

    private static String safeMessage(Throwable error) {
        String message = error.getMessage();
        return message == null || message.length() == 0
                ? error.getClass().getSimpleName() : message;
    }

    private static void put(JSONObject object, String key, Object value) {
        try {
            object.put(key, value);
        } catch (JSONException ignored) {
        }
    }
}
