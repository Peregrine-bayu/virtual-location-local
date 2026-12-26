package com.hopefactory2021.fakegpslocation;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;

import org.json.JSONException;
import org.json.JSONObject;

final class QuickTileState {
    private static final String PREFS = "quick_tile_state";
    private static final String KEY_ADDED = "added";
    private static final String KEY_LAST_CODE = "last_code";
    private static final String KEY_LAST_UPDATED_AT = "last_updated_at";

    private QuickTileState() {
    }

    static boolean isAdded(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getBoolean(KEY_ADDED, false);
    }

    static void setAdded(Context context, boolean added) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_ADDED, added)
                .apply();
    }

    static void setLastResult(Context context, String code) {
        SharedPreferences.Editor editor = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_LAST_CODE, code == null ? "" : code)
                .putLong(KEY_LAST_UPDATED_AT, System.currentTimeMillis());
        if ("tile_added".equals(code) || "tile_already_added".equals(code)) {
            editor.putBoolean(KEY_ADDED, true);
        } else if ("tile_add_failed".equals(code)) {
            editor.putBoolean(KEY_ADDED, false);
        }
        editor.apply();
    }

    static JSONObject snapshot(Context context) {
        SharedPreferences preferences = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        JSONObject out = new JSONObject();
        try {
            out.put("supported", Build.VERSION.SDK_INT >= Build.VERSION_CODES.N);
            out.put("canAutoAdd", Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU);
            out.put("added", preferences.getBoolean(KEY_ADDED, false));
            out.put("lastCode", preferences.getString(KEY_LAST_CODE, ""));
            out.put("lastUpdatedAt", preferences.getLong(KEY_LAST_UPDATED_AT, 0L));
        } catch (JSONException ignored) {
        }
        return out;
    }
}
