package com.hopefactory2021.fakegpslocation;

import android.Manifest;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.ParcelFileDescriptor;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import moe.shizuku.server.IRemoteProcess;
import moe.shizuku.server.IShizukuService;
import rikka.shizuku.Shizuku;

final class ShizukuApi24 {
    private static final int REQUEST_CODE = 0x5348;
    private static final String MANAGER_PACKAGE = "moe.shizuku.privileged.api";
    private static final String SETUP_PREFS = "shizuku_setup_state";
    private static final int COMMAND_TIMEOUT_MS = 9000;
    private static final int API_LEVEL_PROMOTED_NOTIFICATIONS = 36;

    private static ShizukuController.StateListener stateListener;
    private static Shizuku.OnRequestPermissionResultListener permissionListener;
    private static Context attachedContext;
    private static volatile boolean setupRunning;
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private ShizukuApi24() {
    }

    static void attach(Context context, ShizukuController.StateListener listener) {
        stateListener = listener;
        attachedContext = context == null ? null : context.getApplicationContext();
        if (permissionListener == null) {
            permissionListener = (requestCode, grantResult) -> {
                if (requestCode != REQUEST_CODE || attachedContext == null) {
                    return;
                }
                Context appContext = attachedContext.getApplicationContext();
                if (grantResult == PackageManager.PERMISSION_GRANTED) {
                    executeSetupAsync(appContext);
                } else {
                    recordResult(appContext, "shizuku_permission_denied", false,
                            "Authorization was denied in Shizuku");
                    notifyChanged();
                }
            };
            Shizuku.addRequestPermissionResultListener(permissionListener);
        }
    }

    static void detach() {
        if (permissionListener != null) {
            Shizuku.removeRequestPermissionResultListener(permissionListener);
            permissionListener = null;
        }
        stateListener = null;
        attachedContext = null;
    }

    static JSONObject unsupported() {
        JSONObject out = baseStatus();
        put(out, "code", "unsupported_android");
        put(out, "detail", "Shizuku API requires Android 7.0 or newer");
        return out;
    }

    static JSONObject status(Context context) {
        JSONObject out = baseStatus();
        boolean installed = isPackageInstalled(context, MANAGER_PACKAGE);
        boolean running = false;
        boolean permissionGranted = false;
        int uid = -1;
        int version = 0;
        String selinux = "";
        try {
            running = Shizuku.pingBinder();
            if (running) {
                uid = Shizuku.getUid();
                version = Shizuku.getVersion();
                selinux = Shizuku.getSELinuxContext();
                permissionGranted = Shizuku.checkSelfPermission()
                        == PackageManager.PERMISSION_GRANTED;
            }
        } catch (Throwable ignored) {
            running = false;
        }
        installed = installed || running;
        SharedPreferences prefs = context.getSharedPreferences(SETUP_PREFS, Context.MODE_PRIVATE);
        put(out, "supported", true);
        put(out, "installed", installed);
        put(out, "running", running);
        put(out, "permissionGranted", permissionGranted);
        put(out, "busy", setupRunning);
        put(out, "uid", uid);
        put(out, "adbIdentity", uid == 2000);
        put(out, "rootIdentity", uid == 0);
        put(out, "version", version);
        put(out, "selinux", selinux == null ? "" : selinux);
        put(out, "lastAction", prefs.getString("last_action", ""));
        put(out, "lastOk", prefs.getBoolean("last_ok", false));
        put(out, "lastMessage", prefs.getString("last_message", ""));
        put(out, "lastAt", prefs.getLong("last_at", 0L));
        return out;
    }

    static JSONObject requestPrepare(Context context, ShizukuController.StateListener listener) {
        stateListener = listener;
        attachedContext = context.getApplicationContext();
        JSONObject current = status(context);
        if (!current.optBoolean("installed", false)) {
            return response(false, "shizuku_missing", "Install and start Shizuku first");
        }
        if (!current.optBoolean("running", false)) {
            return response(false, "shizuku_not_running", "Start Shizuku through wireless debugging");
        }
        if (current.optBoolean("permissionGranted", false)) {
            executeSetupAsync(attachedContext);
            return response(true, "shizuku_configuring", "Applying elevated setup");
        }
        MAIN.post(() -> {
            try {
                Shizuku.requestPermission(REQUEST_CODE);
            } catch (Throwable error) {
                recordResult(attachedContext, "shizuku_request_failed", false,
                        safeMessage(error));
                notifyChanged();
            }
        });
        return response(true, "shizuku_permission_requested",
                "Authorize Virtual Location in Shizuku");
    }

    private static void executeSetupAsync(Context context) {
        if (setupRunning) {
            return;
        }
        setupRunning = true;
        Context appContext = context.getApplicationContext();
        recordResult(appContext, "shizuku_configuring", false, "Applying shell permissions");
        notifyChanged();
        new Thread(() -> {
            try {
                JSONObject result = executeSetup(appContext);
                recordResult(appContext,
                        result.optString("code", "shizuku_setup_failed"),
                        result.optBoolean("accepted", false),
                        result.optString("detail", ""));
            } finally {
                setupRunning = false;
                notifyChanged();
            }
        }, "virtual-location-shizuku").start();
    }

    private static JSONObject executeSetup(Context context) {
        try {
            if (!Shizuku.pingBinder()) {
                return response(false, "shizuku_not_running", "Shizuku binder disconnected");
            }
            if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
                return response(false, "shizuku_permission_denied", "Shizuku permission is missing");
            }
            IShizukuService service = IShizukuService.Stub.asInterface(Shizuku.getBinder());
            if (service == null) {
                return response(false, "shizuku_service_unavailable", "Shizuku service is unavailable");
            }
            String pkg = context.getPackageName();
            if (!pkg.matches("[A-Za-z0-9._]+")) {
                return response(false, "invalid_package", "Package name is invalid");
            }
            List<String> commands = new ArrayList<>();
            commands.add("pm grant " + pkg + " android.permission.ACCESS_FINE_LOCATION");
            commands.add("pm grant " + pkg + " android.permission.ACCESS_COARSE_LOCATION");
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                commands.add("pm grant " + pkg + " android.permission.POST_NOTIFICATIONS");
            }
            if (Build.VERSION.SDK_INT >= API_LEVEL_PROMOTED_NOTIFICATIONS) {
                if (context.checkSelfPermission("android.permission.POST_PROMOTED_NOTIFICATIONS")
                        != PackageManager.PERMISSION_GRANTED) {
                    commands.add("pm grant " + pkg
                            + " android.permission.POST_PROMOTED_NOTIFICATIONS");
                }
                commands.add("appops set " + pkg + " POST_PROMOTED_NOTIFICATIONS allow");
            }
            commands.add("appops set " + pkg + " android:mock_location allow");
            commands.add("appops set " + pkg + " SYSTEM_ALERT_WINDOW allow");
            commands.add("appops set " + pkg + " REQUEST_INSTALL_PACKAGES allow");
            commands.add("cmd location set-location-enabled true");
            commands.add("dumpsys deviceidle whitelist +" + pkg);

            List<JSONObject> steps = new ArrayList<>();
            int failures = 0;
            for (String command : commands) {
                JSONObject step = runShell(service, command);
                steps.add(step);
                if (step.optInt("exit", -1) != 0) {
                    failures += 1;
                }
            }
            boolean fine = context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)
                    == PackageManager.PERMISSION_GRANTED;
            boolean mock = SimulationService.mockLocationAllowed(context);
            boolean overlay = CapabilityManager.overlayAllowed(context);
            JSONObject out = response(fine && mock, fine && mock
                            ? "shizuku_setup_complete" : "shizuku_setup_partial",
                    "fine=" + fine + " mock=" + mock + " overlay=" + overlay
                            + " commandFailures=" + failures);
            put(out, "steps", steps);
            return out;
        } catch (Throwable error) {
            return response(false, "shizuku_setup_failed", safeMessage(error));
        }
    }

    private static JSONObject runShell(IShizukuService service, String command) {
        JSONObject out = new JSONObject();
        IRemoteProcess process = null;
        try {
            process = service.newProcess(
                    new String[]{"/system/bin/sh", "-c", command}, null, null);
            boolean completed = process.waitForTimeout(COMMAND_TIMEOUT_MS, null);
            if (!completed) {
                process.destroy();
                put(out, "command", command);
                put(out, "exit", -1);
                put(out, "output", "timeout");
                return out;
            }
            int exit = process.exitValue();
            String output = read(process.getInputStream()) + read(process.getErrorStream());
            put(out, "command", command);
            put(out, "exit", exit);
            put(out, "output", trim(output, 320));
        } catch (Throwable error) {
            put(out, "command", command);
            put(out, "exit", -1);
            put(out, "output", safeMessage(error));
        }
        return out;
    }

    private static String read(ParcelFileDescriptor descriptor) {
        if (descriptor == null) {
            return "";
        }
        try (InputStream input = new ParcelFileDescriptor.AutoCloseInputStream(descriptor);
                ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[1024];
            int count;
            while ((count = input.read(buffer)) >= 0) {
                output.write(buffer, 0, count);
            }
            return new String(output.toByteArray(), StandardCharsets.UTF_8);
        } catch (Throwable ignored) {
            return "";
        }
    }

    private static boolean isPackageInstalled(Context context, String packageName) {
        try {
            context.getPackageManager().getPackageInfo(packageName, 0);
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static JSONObject baseStatus() {
        JSONObject out = new JSONObject();
        put(out, "supported", false);
        put(out, "installed", false);
        put(out, "running", false);
        put(out, "permissionGranted", false);
        put(out, "uid", -1);
        put(out, "adbIdentity", false);
        put(out, "rootIdentity", false);
        put(out, "version", 0);
        put(out, "selinux", "");
        return out;
    }

    private static JSONObject response(boolean accepted, String code, String detail) {
        JSONObject out = new JSONObject();
        put(out, "accepted", accepted);
        put(out, "code", code);
        put(out, "detail", detail == null ? "" : detail);
        return out;
    }

    private static void recordResult(Context context, String action, boolean ok, String message) {
        context.getSharedPreferences(SETUP_PREFS, Context.MODE_PRIVATE)
                .edit()
                .putString("last_action", action == null ? "" : action)
                .putBoolean("last_ok", ok)
                .putString("last_message", message == null ? "" : message)
                .putLong("last_at", System.currentTimeMillis())
                .apply();
    }

    private static void notifyChanged() {
        ShizukuController.StateListener listener = stateListener;
        if (listener != null) {
            listener.onStateChanged();
        }
    }

    private static String trim(String value, int max) {
        if (value == null) {
            return "";
        }
        String clean = value.trim();
        return clean.length() <= max ? clean : clean.substring(0, max);
    }

    private static String safeMessage(Throwable error) {
        String value = error.getMessage();
        return value == null || value.length() == 0
                ? error.getClass().getSimpleName() : value;
    }

    private static void put(JSONObject object, String key, Object value) {
        try {
            object.put(key, value);
        } catch (JSONException ignored) {
        }
    }
}
