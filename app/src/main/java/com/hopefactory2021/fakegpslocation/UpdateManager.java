package com.hopefactory2021.fakegpslocation;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Locale;

final class UpdateManager {
    interface Listener {
        void onStateChanged();
    }

    static final String REPOSITORY = "Peregrine-bayu/virtual-location-local";
    private static final String LATEST_MANIFEST_URL =
            "https://github.com/" + REPOSITORY + "/releases/latest/download/update.json";
    private static final String LATEST_RELEASE_API =
            "https://api.github.com/repos/" + REPOSITORY + "/releases/latest";
    private static final String PREFS = "update_state_v1";
    private static final String KEY_STATE = "state";
    private static final String UPDATE_MANIFEST_ASSET = "update.json";
    private static final int CONNECT_TIMEOUT_MS = 10000;
    private static final int READ_TIMEOUT_MS = 16000;
    private static final int MAX_JSON_BYTES = 1024 * 1024;
    private static final Object STATE_LOCK = new Object();

    private static volatile boolean checking;
    private static volatile boolean downloading;

    private UpdateManager() {
    }

    static JSONObject getState(Context context) {
        JSONObject out = readState(context);
        synchronized (STATE_LOCK) {
            String status = out.optString("status", "idle");
            if ("checking".equals(status) && !checking) {
                put(out, "status", "idle");
                save(context, out);
            } else if ("downloading".equals(status) && !downloading) {
                File file = UpdateFileProvider.updateFile(context);
                if (file.isFile() && file.length() > 0) {
                    put(out, "status", "ready_to_install");
                } else {
                    put(out, "status", "error");
                    put(out, "error", "download_interrupted");
                }
                save(context, out);
            }
        }
        return out;
    }

    static JSONObject check(Context context, Listener listener) {
        return startCheck(context, listener, false);
    }

    static JSONObject refresh(Context context, Listener listener) {
        return startCheck(context, listener, true);
    }

    private static synchronized JSONObject startCheck(Context context, Listener listener, boolean force) {
        if (checking || downloading) {
            return response(true, "update_busy", "An update task is already running");
        }
        checking = true;
        final Context appContext = context.getApplicationContext();
        JSONObject initial = getState(appContext);
        put(initial, "status", "checking");
        put(initial, "error", "");
        put(initial, "errorDetail", "");
        put(initial, "progress", 0);
        put(initial, "refreshForced", force);
        put(initial, "checkStartedAt", System.currentTimeMillis());
        put(initial, "source", "");
        if (force) {
            for (String key : new String[]{
                    "latestVersionCode", "latestVersionName", "tag", "releaseUrl",
                    "notes", "apkAsset", "apkUrl", "apkSize", "sha256"
            }) {
                initial.remove(key);
            }
        }
        save(appContext, initial);
        notifyChanged(listener);
        new Thread(() -> {
            Throwable directError = null;
            try {
                try {
                    JSONObject result = fetchDirectManifest(appContext);
                    put(result, "source", "direct_manifest");
                    save(appContext, result);
                } catch (Throwable error) {
                    directError = error;
                    try {
                        JSONObject result = fetchLatestRelease(appContext);
                        put(result, "source", "github_api_fallback");
                        save(appContext, result);
                    } catch (Throwable apiError) {
                        saveError(appContext, "update_check_failed",
                                "direct=" + safeMessage(directError)
                                        + "; api=" + safeMessage(apiError));
                    }
                }
            } finally {
                checking = false;
                notifyChanged(listener);
            }
        }, "virtual-location-update-check").start();
        return response(true, force ? "update_refreshing" : "update_checking",
                force ? "Refreshing release metadata" : "Checking GitHub releases");
    }

    static synchronized JSONObject download(Context context, Listener listener) {
        if (checking || downloading) {
            return response(true, "update_busy", "An update task is already running");
        }
        final Context appContext = context.getApplicationContext();
        JSONObject state = getState(appContext);
        long currentCode = currentVersionCode(appContext);
        if (state.optLong("latestVersionCode", 0L) <= currentCode) {
            return response(false, "no_update", "The installed version is already current");
        }
        String apkUrl = state.optString("apkUrl", "");
        String expectedSha = state.optString("sha256", "");
        String apkAsset = state.optString("apkAsset", "");
        long size = state.optLong("apkSize", 0L);
        if (!httpsUrl(apkUrl) || !apkAsset.endsWith(".apk")
                || expectedSha.length() != 64) {
            return response(false, "update_metadata_invalid", "Release metadata is incomplete");
        }
        downloading = true;
        put(state, "status", "downloading");
        put(state, "progress", 0);
        put(state, "error", "");
        save(appContext, state);
        notifyChanged(listener);
        new Thread(() -> {
            try {
                File result = downloadApk(appContext, apkUrl, apkAsset, expectedSha, size,
                        progress -> {
                            JSONObject current = getState(appContext);
                            put(current, "status", "downloading");
                            put(current, "progress", progress);
                            save(appContext, current);
                        });
                JSONObject done = getState(appContext);
                put(done, "status", "ready_to_install");
                put(done, "progress", 100);
                put(done, "downloadedBytes", result.length());
                put(done, "downloadedAt", System.currentTimeMillis());
                put(done, "error", "");
                save(appContext, done);
            } catch (Throwable error) {
                saveError(appContext, "update_download_failed", safeMessage(error));
            } finally {
                downloading = false;
                notifyChanged(listener);
            }
        }, "virtual-location-update-download").start();
        return response(true, "update_downloading", "Downloading signed release APK");
    }

    static JSONObject install(Activity activity, Listener listener) {
        Context appContext = activity.getApplicationContext();
        JSONObject state = getState(appContext);
        File file = UpdateFileProvider.updateFile(appContext);
        if (!file.isFile() || file.length() == 0) {
            saveError(appContext, "update_file_missing", "Download the update first");
            notifyChanged(listener);
            return response(false, "update_file_missing", "Download the update first");
        }
        String expectedSha = state.optString("sha256", "");
        try {
            if (!expectedSha.equalsIgnoreCase(sha256(file))) {
                file.delete();
                saveError(appContext, "update_hash_mismatch", "Downloaded APK hash changed");
                notifyChanged(listener);
                return response(false, "update_hash_mismatch", "Downloaded APK hash changed");
            }
        } catch (Throwable error) {
            saveError(appContext, "update_hash_failed", safeMessage(error));
            notifyChanged(listener);
            return response(false, "update_hash_failed", safeMessage(error));
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                && !activity.getPackageManager().canRequestPackageInstalls()) {
            put(state, "status", "permission_required");
            put(state, "error", "");
            save(appContext, state);
            try {
                activity.startActivity(new Intent(
                        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:" + activity.getPackageName())));
            } catch (RuntimeException ignored) {
            }
            notifyChanged(listener);
            return response(true, "install_permission_required",
                    "Allow install unknown apps, then tap Install again");
        }
        try {
            Intent installer = new Intent(Intent.ACTION_VIEW)
                    .setDataAndType(UpdateFileProvider.APK_URI,
                            "application/vnd.android.package-archive")
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                            | Intent.FLAG_ACTIVITY_NEW_TASK);
            activity.startActivity(installer);
            put(state, "status", "installing");
            put(state, "error", "");
            save(appContext, state);
            notifyChanged(listener);
            return response(true, "installer_opened", "System package installer opened");
        } catch (ActivityNotFoundException | SecurityException error) {
            saveError(appContext, "installer_unavailable", safeMessage(error));
            notifyChanged(listener);
            return response(false, "installer_unavailable", safeMessage(error));
        }
    }

    private static JSONObject fetchLatestRelease(Context context) throws Exception {
        JSONObject release = new JSONObject(fetchText(
                LATEST_RELEASE_API, true, CONNECT_TIMEOUT_MS, READ_TIMEOUT_MS, true));
        JSONArray assets = release.optJSONArray("assets");
        if (assets == null) {
            throw new IOException("Release has no assets");
        }
        String manifestUrl = "";
        for (int index = 0; index < assets.length(); index += 1) {
            JSONObject asset = assets.optJSONObject(index);
            if (asset != null && UPDATE_MANIFEST_ASSET.equals(asset.optString("name"))) {
                manifestUrl = asset.optString("browser_download_url", "");
                break;
            }
        }
        if (!httpsUrl(manifestUrl)) {
            throw new IOException("Release update.json asset is missing");
        }
        JSONObject manifest = new JSONObject(fetchText(
                manifestUrl, false, CONNECT_TIMEOUT_MS, READ_TIMEOUT_MS, true));
        long remoteCode = manifest.optLong("versionCode", 0L);
        String remoteName = manifest.optString("versionName", "").trim();
        String apkAsset = manifest.optString("apkAsset", "").trim();
        String sha256 = manifest.optString("sha256", "").trim().toLowerCase(Locale.US);
        if (remoteCode <= 0 || remoteName.length() == 0
                || !apkAsset.endsWith(".apk") || apkAsset.contains("/")
                || apkAsset.contains("\\") || !sha256.matches("[0-9a-f]{64}")) {
            throw new IOException("Release update.json is invalid");
        }
        JSONObject apkAssetObject = null;
        for (int index = 0; index < assets.length(); index += 1) {
            JSONObject asset = assets.optJSONObject(index);
            if (asset != null && apkAsset.equals(asset.optString("name"))) {
                apkAssetObject = asset;
                break;
            }
        }
        if (apkAssetObject == null
                || !httpsUrl(apkAssetObject.optString("browser_download_url", ""))) {
            throw new IOException("Release APK asset is missing");
        }
        long currentCode = currentVersionCode(context);
        JSONObject out = getState(context);
        put(out, "currentVersionCode", currentCode);
        put(out, "currentVersionName", currentVersionName(context));
        put(out, "latestVersionCode", remoteCode);
        put(out, "latestVersionName", remoteName);
        put(out, "tag", release.optString("tag_name", manifest.optString("tag", "")));
        put(out, "releaseUrl", release.optString("html_url", ""));
        put(out, "notes", limit(release.optString("body", ""), 1200));
        put(out, "apkAsset", apkAsset);
        put(out, "apkUrl", apkAssetObject.optString("browser_download_url", ""));
        put(out, "apkSize", apkAssetObject.optLong("size", 0L));
        put(out, "sha256", sha256);
        put(out, "checkedAt", System.currentTimeMillis());
        put(out, "error", "");
        put(out, "progress", 0);
        put(out, "status", remoteCode > currentCode ? "available" : "up_to_date");
        put(out, "source", "github_api_fallback");
        if (remoteCode <= currentCode) {
            File stale = UpdateFileProvider.updateFile(context);
            if (stale.exists()) {
                stale.delete();
            }
        }
        return out;
    }

    private static JSONObject fetchDirectManifest(Context context) throws Exception {
        String url = LATEST_MANIFEST_URL + "?refresh=" + System.currentTimeMillis();
        JSONObject manifest = new JSONObject(fetchText(url, false, 9000, 14000, true));
        long remoteCode = manifest.optLong("versionCode", 0L);
        String remoteName = manifest.optString("versionName", "").trim();
        String tag = manifest.optString("tag", "").trim();
        String apkAsset = manifest.optString("apkAsset", "").trim();
        String sha256 = manifest.optString("sha256", "").trim().toLowerCase(Locale.US);
        if (remoteCode <= 0 || remoteName.length() == 0
                || !tag.matches("[A-Za-z0-9._-]+")
                || !apkAsset.endsWith(".apk") || apkAsset.contains("/")
                || apkAsset.contains("\\") || !sha256.matches("[0-9a-f]{64}")) {
            throw new IOException("Latest update.json is invalid");
        }
        long currentCode = currentVersionCode(context);
        JSONObject out = getState(context);
        put(out, "currentVersionCode", currentCode);
        put(out, "currentVersionName", currentVersionName(context));
        put(out, "latestVersionCode", remoteCode);
        put(out, "latestVersionName", remoteName);
        put(out, "tag", tag);
        put(out, "releaseUrl",
                "https://github.com/" + REPOSITORY + "/releases/tag/" + tag);
        put(out, "notes", limit(manifest.optString("notes", ""), 1200));
        put(out, "apkAsset", apkAsset);
        put(out, "apkUrl",
                "https://github.com/" + REPOSITORY + "/releases/download/"
                        + tag + "/" + apkAsset);
        put(out, "apkSize", manifest.optLong("apkSize", 0L));
        put(out, "sha256", sha256);
        put(out, "checkedAt", System.currentTimeMillis());
        put(out, "error", "");
        put(out, "errorDetail", "");
        put(out, "progress", 0);
        put(out, "source", "direct_manifest");
        put(out, "status", remoteCode > currentCode ? "available" : "up_to_date");
        if (remoteCode <= currentCode) {
            File stale = UpdateFileProvider.updateFile(context);
            if (stale.exists()) {
                stale.delete();
            }
        }
        return out;
    }

    private interface ProgressCallback {
        void onProgress(int percent);
    }

    private static File downloadApk(Context context, String apkUrl, String apkAsset,
            String expectedSha, long expectedSize, ProgressCallback progress) throws Exception {
        File directory = UpdateFileProvider.updateDirectory(context);
        if (!directory.exists() && !directory.mkdirs()) {
            throw new IOException("Unable to create update directory");
        }
        File temp = UpdateFileProvider.temporaryFile(context);
        File target = UpdateFileProvider.updateFile(context);
        if (temp.exists() && !temp.delete()) {
            throw new IOException("Unable to clear previous download");
        }
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        long total = expectedSize;
        long downloaded = 0L;
        int lastPercent = -1;
        HttpURLConnection connection = openConnection(apkUrl, false);
        try (InputStream input = new BufferedInputStream(connection.getInputStream());
                FileOutputStream output = new FileOutputStream(temp)) {
            if (total <= 0L) {
                int headerLength = connection.getContentLength();
                total = headerLength > 0 ? headerLength : 0L;
            }
            byte[] buffer = new byte[32 * 1024];
            int count;
            while ((count = input.read(buffer)) != -1) {
                output.write(buffer, 0, count);
                digest.update(buffer, 0, count);
                downloaded += count;
                if (total > 0L) {
                    int percent = (int) Math.max(0L, Math.min(100L, downloaded * 100L / total));
                    if (percent != lastPercent) {
                        lastPercent = percent;
                        progress.onProgress(percent);
                    }
                }
            }
            output.flush();
        } finally {
            connection.disconnect();
        }
        String actualSha = hex(digest.digest());
        if (!expectedSha.equalsIgnoreCase(actualSha)) {
            temp.delete();
            throw new IOException("SHA-256 mismatch");
        }
        if (target.exists() && !target.delete()) {
            temp.delete();
            throw new IOException("Unable to replace previous update");
        }
        if (!temp.renameTo(target)) {
            temp.delete();
            throw new IOException("Unable to finalize update file");
        }
        return target;
    }

    private static String fetchText(String rawUrl, boolean githubApi) throws Exception {
        return fetchText(rawUrl, githubApi, CONNECT_TIMEOUT_MS, READ_TIMEOUT_MS, false);
    }

    private static String fetchText(String rawUrl, boolean githubApi,
            int connectTimeout, int readTimeout, boolean noCache) throws Exception {
        HttpURLConnection connection = openConnection(
                rawUrl, githubApi, connectTimeout, readTimeout, noCache);
        try (InputStream input = connection.getInputStream()) {
            byte[] bytes = readLimited(input, MAX_JSON_BYTES);
            return new String(bytes, StandardCharsets.UTF_8);
        } finally {
            connection.disconnect();
        }
    }

    private static HttpURLConnection openConnection(String rawUrl, boolean githubApi)
            throws Exception {
        return openConnection(rawUrl, githubApi, CONNECT_TIMEOUT_MS, READ_TIMEOUT_MS, false);
    }

    private static HttpURLConnection openConnection(String rawUrl, boolean githubApi,
            int connectTimeout, int readTimeout, boolean noCache) throws Exception {
        URL current = new URL(rawUrl);
        for (int redirect = 0; redirect < 6; redirect += 1) {
            if (!"https".equalsIgnoreCase(current.getProtocol())) {
                throw new IOException("Only HTTPS update URLs are allowed");
            }
            HttpURLConnection connection = (HttpURLConnection) current.openConnection();
            connection.setConnectTimeout(connectTimeout);
            connection.setReadTimeout(readTimeout);
            connection.setInstanceFollowRedirects(false);
            connection.setUseCaches(!noCache);
            connection.setRequestProperty("User-Agent", "VirtualLocationLocal");
            connection.setRequestProperty("Connection", "close");
            if (noCache) {
                connection.setRequestProperty("Cache-Control", "no-cache, no-store");
                connection.setRequestProperty("Pragma", "no-cache");
            }
            if (githubApi) {
                connection.setRequestProperty("Accept", "application/vnd.github+json");
                connection.setRequestProperty("X-GitHub-Api-Version", "2022-11-28");
            }
            int status = connection.getResponseCode();
            if (status == 301 || status == 302 || status == 303
                    || status == 307 || status == 308) {
                String location = connection.getHeaderField("Location");
                connection.disconnect();
                if (location == null || location.length() == 0) {
                    throw new IOException("Redirect without location");
                }
                current = new URL(current, location);
                continue;
            }
            if (status < 200 || status >= 300) {
                connection.disconnect();
                throw new IOException("GitHub returned HTTP " + status);
            }
            return connection;
        }
        throw new IOException("Too many redirects");
    }

    private static byte[] readLimited(InputStream input, int maxBytes) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int count;
        int total = 0;
        while ((count = input.read(buffer)) != -1) {
            total += count;
            if (total > maxBytes) {
                throw new IOException("Remote response is too large");
            }
            output.write(buffer, 0, count);
        }
        return output.toByteArray();
    }

    private static String sha256(File file) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        try (InputStream input = new FileInputStream(file)) {
            byte[] buffer = new byte[32 * 1024];
            int count;
            while ((count = input.read(buffer)) != -1) {
                digest.update(buffer, 0, count);
            }
        }
        return hex(digest.digest());
    }

    private static String hex(byte[] bytes) {
        StringBuilder builder = new StringBuilder(bytes.length * 2);
        for (byte value : bytes) {
            builder.append(String.format(Locale.US, "%02x", value & 0xFF));
        }
        return builder.toString();
    }

    private static long currentVersionCode(Context context) {
        try {
            PackageInfo info = context.getPackageManager()
                    .getPackageInfo(context.getPackageName(), 0);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                return info.getLongVersionCode();
            }
            //noinspection deprecation
            return info.versionCode;
        } catch (Throwable ignored) {
            return -1L;
        }
    }

    private static String currentVersionName(Context context) {
        try {
            PackageInfo info = context.getPackageManager()
                    .getPackageInfo(context.getPackageName(), 0);
            return info.versionName == null ? "" : info.versionName;
        } catch (Throwable ignored) {
            return "";
        }
    }

    private static JSONObject readState(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String raw = prefs.getString(KEY_STATE, null);
        JSONObject out = null;
        if (raw != null) {
            try {
                out = new JSONObject(raw);
            } catch (JSONException ignored) {
            }
        }
        if (out == null) {
            out = new JSONObject();
        }
        put(out, "status", out.optString("status", "idle"));
        put(out, "currentVersionCode", currentVersionCode(context));
        put(out, "currentVersionName", currentVersionName(context));
        put(out, "repository", REPOSITORY);
        put(out, "canInstall",
                Build.VERSION.SDK_INT < Build.VERSION_CODES.O
                        || context.getPackageManager().canRequestPackageInstalls());
        return out;
    }

    private static void save(Context context, JSONObject state) {
        synchronized (STATE_LOCK) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                    .edit()
                    .putString(KEY_STATE, state.toString())
                    .apply();
        }
    }

    private static void saveError(Context context, String code, String detail) {
        JSONObject state = getState(context);
        put(state, "status", "error");
        put(state, "error", code == null ? "update_failed" : code);
        put(state, "errorDetail", detail == null ? "" : detail);
        put(state, "checkedAt", System.currentTimeMillis());
        save(context, state);
    }

    private static boolean httpsUrl(String value) {
        return value != null && value.startsWith("https://");
    }

    private static String limit(String value, int max) {
        if (value == null) {
            return "";
        }
        String clean = value.trim();
        return clean.length() <= max ? clean : clean.substring(0, max);
    }

    private static String safeMessage(Throwable error) {
        String message = error.getMessage();
        return message == null || message.length() == 0
                ? error.getClass().getSimpleName() : message;
    }

    private static JSONObject response(boolean accepted, String code, String detail) {
        JSONObject out = new JSONObject();
        put(out, "accepted", accepted);
        put(out, "code", code);
        put(out, "detail", detail == null ? "" : detail);
        return out;
    }

    private static void notifyChanged(Listener listener) {
        if (listener != null) {
            listener.onStateChanged();
        }
    }

    private static void put(JSONObject object, String key, Object value) {
        try {
            object.put(key, value);
        } catch (JSONException ignored) {
        }
    }
}
