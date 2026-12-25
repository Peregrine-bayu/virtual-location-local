package com.hopefactory2021.fakegpslocation;

import android.app.AppOpsManager;
import android.app.admin.DevicePolicyManager;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Process;
import android.provider.Settings;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

final class CapabilityManager {
    static final String PROVIDER_SYSTEM = "system";
    static final String PROVIDER_OVERLAY = "overlay";
    static final String PROVIDER_NOTIFICATION = "notification";
    private static final int API_LEVEL_LIVE_UPDATES = 36;

    private CapabilityManager() {
    }

    static JSONObject resolveIsland(Context context) {
        JSONObject settings = AppRepository.getData(context).optJSONObject("settings");
        String preference = AppRepository.normalizeIslandMode(
                settings == null ? "auto" : settings.optString("islandMode", "auto"));
        return resolve(preference, Build.VERSION.SDK_INT,
                promotedNotificationsAllowed(context) && notificationsAllowed(context),
                overlayAllowed(context), notificationsAllowed(context));
    }

    static JSONObject resolve(String preference, int sdkInt, boolean systemAllowed,
            boolean overlayGranted, boolean notificationsAllowed) {
        String normalized = AppRepository.normalizeIslandMode(preference);
        boolean systemSupported = sdkInt >= API_LEVEL_LIVE_UPDATES && systemAllowed;
        String recommended = systemSupported ? PROVIDER_SYSTEM
                : overlayGranted ? PROVIDER_OVERLAY : PROVIDER_NOTIFICATION;
        String provider;
        String reason;
        if ("system".equals(normalized)) {
            if (systemSupported) {
                provider = PROVIDER_SYSTEM;
                reason = "standard_live_updates";
            } else {
                provider = PROVIDER_NOTIFICATION;
                reason = "system_live_updates_unavailable";
            }
        } else if (PROVIDER_OVERLAY.equals(normalized)) {
            if (overlayGranted) {
                provider = PROVIDER_OVERLAY;
                reason = "floating_capsule_ready";
            } else {
                provider = PROVIDER_NOTIFICATION;
                reason = "overlay_permission_required";
            }
        } else if (PROVIDER_NOTIFICATION.equals(normalized)) {
            provider = PROVIDER_NOTIFICATION;
            reason = notificationsAllowed ? "notifications_preferred" : "notification_permission_missing";
        } else if (systemSupported) {
            provider = PROVIDER_SYSTEM;
            reason = "standard_live_updates";
        } else if (overlayGranted) {
            provider = PROVIDER_OVERLAY;
            reason = "floating_capsule_fallback";
        } else {
            provider = PROVIDER_NOTIFICATION;
            reason = notificationsAllowed ? "notifications_only" : "island_setup_required";
        }

        JSONObject out = new JSONObject();
        JSONArray providers = new JSONArray();
        providers.put(PROVIDER_SYSTEM);
        providers.put(PROVIDER_OVERLAY);
        providers.put(PROVIDER_NOTIFICATION);
        try {
            out.put("preference", normalized);
            out.put("provider", provider);
            out.put("recommendedProvider", recommended);
            out.put("reason", reason);
            out.put("systemSupported", sdkInt >= API_LEVEL_LIVE_UPDATES);
            out.put("systemAllowed", systemSupported);
            out.put("overlayGranted", overlayGranted);
            out.put("notificationsAllowed", notificationsAllowed);
            out.put("providers", providers);
        } catch (JSONException ignored) {
        }
        return out;
    }

    static boolean notificationsAllowed(Context context) {
        if (Build.VERSION.SDK_INT < 33) {
            return true;
        }
        return context.checkSelfPermission("android.permission.POST_NOTIFICATIONS")
                == PackageManager.PERMISSION_GRANTED;
    }

    static boolean overlayAllowed(Context context) {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(context);
    }

    static boolean promotedNotificationsAllowed(Context context) {
        if (Build.VERSION.SDK_INT < API_LEVEL_LIVE_UPDATES) {
            return false;
        }
        try {
            if (context.checkSelfPermission("android.permission.POST_PROMOTED_NOTIFICATIONS")
                    != PackageManager.PERMISSION_GRANTED) {
                return false;
            }
            AppOpsManager appOps = (AppOpsManager) context.getSystemService(Context.APP_OPS_SERVICE);
            if (appOps == null) {
                return true;
            }
            int mode = appOps.unsafeCheckOpNoThrow(
                    "android:post_promoted_notifications",
                    Process.myUid(),
                    context.getPackageName());
            return mode == AppOpsManager.MODE_ALLOWED || mode == AppOpsManager.MODE_DEFAULT;
        } catch (Throwable ignored) {
            return false;
        }
    }

    static JSONObject privilegeState(Context context) {
        JSONObject out = new JSONObject();
        boolean deviceOwner = false;
        boolean profileOwner = false;
        try {
            DevicePolicyManager policyManager = (DevicePolicyManager) context
                    .getSystemService(Context.DEVICE_POLICY_SERVICE);
            if (policyManager != null) {
                deviceOwner = policyManager.isDeviceOwnerApp(context.getPackageName());
                profileOwner = policyManager.isProfileOwnerApp(context.getPackageName());
            }
        } catch (Throwable ignored) {
        }
        boolean dhizukuInstalled = false;
        try {
            context.getPackageManager().getPackageInfo("com.rosan.dhizuku", 0);
            dhizukuInstalled = true;
        } catch (Throwable ignored) {
        }
        String authority = deviceOwner ? "device_owner"
                : profileOwner ? "profile_owner" : "normal_app";
        try {
            out.put("deviceOwner", deviceOwner);
            out.put("profileOwner", profileOwner);
            out.put("dhizukuInstalled", dhizukuInstalled);
            out.put("authority", authority);
        } catch (JSONException ignored) {
        }
        return out;
    }
}
