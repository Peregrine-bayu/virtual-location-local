package com.hopefactory2021.fakegpslocation;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.Locale;

final class AppRepository {
    private static final String PREFS = "virtual_location_store_v2";
    private static final String KEY_DATA = "data";
    private static final String KEY_SIMULATION = "simulation";
    private static final int SCHEMA_VERSION = 2;
    private static final double SAME_POINT_EPSILON = 0.00001;

    private AppRepository() {
    }

    static synchronized JSONObject getData(Context context) {
        SharedPreferences preferences = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String raw = preferences.getString(KEY_DATA, null);
        JSONObject data;
        if (raw == null) {
            data = defaultData(context);
            preferences.edit().putString(KEY_DATA, data.toString()).apply();
            return data;
        }
        try {
            data = new JSONObject(raw);
        } catch (JSONException ignored) {
            data = defaultData(context);
            preferences.edit().putString(KEY_DATA, data.toString()).apply();
            return data;
        }
        String beforeRepair = data.toString();
        repairData(context, data);
        if (!beforeRepair.equals(data.toString())) {
            preferences.edit().putString(KEY_DATA, data.toString()).apply();
        }
        return data;
    }

    static synchronized JSONObject saveSelection(Context context, JSONObject incoming) {
        JSONObject data = getData(context);
        JSONObject selected = normalizePlace(incoming, "map");
        if (selected == null) {
            return data;
        }
        try {
            data.put("selected", selected);
            data.put("recents", putFirst(data.optJSONArray("recents"), selected, 20));
        } catch (JSONException ignored) {
            // The input was normalized above, so this is only defensive.
        }
        persist(context, data);
        return data;
    }

    static synchronized JSONObject toggleFavorite(Context context, JSONObject incoming) {
        JSONObject data = getData(context);
        JSONObject place = normalizePlace(incoming, "favorite");
        if (place == null) {
            return data;
        }
        JSONArray favorites = data.optJSONArray("favorites");
        if (favorites == null) {
            favorites = new JSONArray();
        }
        int existing = indexOfPoint(favorites, place.optDouble("lat"), place.optDouble("lon"));
        if (existing >= 0) {
            favorites.remove(existing);
        } else {
            try {
                place.put("id", placeId(place.optDouble("lat"), place.optDouble("lon")));
                place.put("createdAt", System.currentTimeMillis());
            } catch (JSONException ignored) {
                // Validated coordinates make this unreachable.
            }
            favorites.put(place);
            if (favorites.length() > 100) {
                favorites.remove(0);
            }
        }
        try {
            data.put("favorites", favorites);
        } catch (JSONException ignored) {
        }
        persist(context, data);
        return data;
    }

    static synchronized JSONObject deleteDataItem(Context context, String type, String id) {
        JSONObject data = getData(context);
        JSONArray array = data.optJSONArray(type);
        if (array != null && id != null) {
            for (int i = array.length() - 1; i >= 0; i--) {
                JSONObject item = array.optJSONObject(i);
                if (item != null && id.equals(item.optString("id"))) {
                    array.remove(i);
                }
            }
        }
        persist(context, data);
        return data;
    }

    static synchronized JSONObject clearRecents(Context context) {
        JSONObject data = getData(context);
        try {
            data.put("recents", new JSONArray());
        } catch (JSONException ignored) {
        }
        persist(context, data);
        return data;
    }

    static synchronized JSONObject updateSettings(Context context, JSONObject patch) {
        JSONObject data = getData(context);
        JSONObject settings = data.optJSONObject("settings");
        if (settings == null) {
            settings = new JSONObject();
        }
        if (patch != null) {
            String language = patch.optString("language", settings.optString("language", "system"));
            String units = patch.optString("units", settings.optString("units", "km"));
            String mapLayer = patch.optString("mapLayer", settings.optString("mapLayer", "road"));
            String guardMode = normalizeGuardMode(
                    patch.optString("guardMode", settings.optString("guardMode", "strong")));
            String islandMode = normalizeIslandMode(
                    patch.optString("islandMode", settings.optString("islandMode", "auto")));
            try {
                settings.put("language",
                        "en".equals(language) || "zh".equals(language) ? language : "system");
                settings.put("units", "mi".equals(units) ? "mi" : "km");
                settings.put("mapLayer", "satellite".equals(mapLayer) ? "satellite" : "road");
                settings.put("guardMode", guardMode);
                settings.put("islandMode", islandMode);
                data.put("settings", settings);
            } catch (JSONException ignored) {
            }
        }
        persist(context, data);
        return data;
    }

    static synchronized JSONObject saveRoute(Context context, JSONObject incoming) {
        JSONObject data = getData(context);
        JSONArray points = incoming == null ? null : incoming.optJSONArray("points");
        if (points == null || points.length() < 2) {
            return data;
        }
        JSONObject route = new JSONObject();
        long now = System.currentTimeMillis();
        String name = incoming.optString("name", "").trim();
        if (name.length() == 0) {
            name = String.format(Locale.US, "%s · %d", incoming.optString("modeLabel", "Route"), points.length());
        }
        try {
            route.put("id", "route_" + now);
            route.put("name", name);
            route.put("mode", incoming.optString("mode", "straight"));
            route.put("points", points);
            route.put("distanceMeters", incoming.optDouble("distanceMeters", GeoMath.polylineLengthMeters(GeoMath.fromJsonArray(points))));
            route.put("createdAt", now);
        } catch (JSONException ignored) {
        }
        JSONArray routes = data.optJSONArray("routes");
        if (routes == null) {
            routes = new JSONArray();
        }
        routes.put(route);
        while (routes.length() > 30) {
            routes.remove(0);
        }
        try {
            data.put("routes", routes);
        } catch (JSONException ignored) {
        }
        persist(context, data);
        return data;
    }

    static synchronized JSONObject getSimulation(Context context) {
        SharedPreferences preferences = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String raw = preferences.getString(KEY_SIMULATION, null);
        if (raw == null) {
            return defaultSimulation();
        }
        try {
            return new JSONObject(raw);
        } catch (JSONException ignored) {
            return defaultSimulation();
        }
    }

    static JSONObject resolveTilePlace(JSONObject selected, JSONObject simulation) {
        JSONObject normalized = normalizePlace(selected, "selected");
        if (normalized != null) {
            return normalized;
        }
        if (simulation == null) {
            return null;
        }
        double lat = simulation.optDouble("lat", Double.NaN);
        double lon = simulation.optDouble("lon", Double.NaN);
        if (!GeoMath.valid(lat, lon)) {
            return null;
        }
        JSONObject fallback = new JSONObject();
        try {
            fallback.put("lat", lat);
            fallback.put("lon", lon);
            fallback.put("label", simulation.optString("label", ""));
            fallback.put("address", simulation.optString("address", ""));
            fallback.put("source", "last_simulation");
        } catch (JSONException ignored) {
        }
        return normalizePlace(fallback, "last_simulation");
    }

    static synchronized void saveSimulation(Context context, JSONObject simulation) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_SIMULATION, simulation.toString())
                .apply();
    }

    static synchronized JSONObject exportAll(Context context) {
        JSONObject out = new JSONObject();
        try {
            out.put("format", "virtual-location-local-export");
            out.put("exportedAt", System.currentTimeMillis());
            out.put("data", getData(context));
            out.put("simulation", getSimulation(context));
        } catch (JSONException ignored) {
        }
        return out;
    }

    static JSONObject defaultSimulation() {
        JSONObject simulation = new JSONObject();
        try {
            simulation.put("wantRunning", false);
            simulation.put("running", false);
            simulation.put("status", "idle");
            simulation.put("mode", "fixed");
            simulation.put("lat", JSONObject.NULL);
            simulation.put("lon", JSONObject.NULL);
            simulation.put("label", "");
            simulation.put("address", "");
            simulation.put("points", new JSONArray());
            simulation.put("speedMps", 1.4);
            simulation.put("loop", false);
            simulation.put("distanceMeters", 0.0);
            simulation.put("progressMeters", 0.0);
            simulation.put("elapsedMs", 0L);
            simulation.put("bearing", 0.0);
            simulation.put("providers", new JSONArray());
            simulation.put("verification", "unchecked");
            simulation.put("verificationDetail", "");
            simulation.put("lastError", "");
            simulation.put("joystick", false);
            simulation.put("islandProvider", "notification");
            simulation.put("islandVisible", false);
            simulation.put("guardMode", "strong");
            simulation.put("guardIntervalMs", 500L);
            simulation.put("guardChecks", 0L);
            simulation.put("guardCorrections", 0L);
            simulation.put("lastGuardAction", "");
            simulation.put("lastGuardAt", 0L);
            simulation.put("recoveryAttempts", 0);
            simulation.put("lastRecoveryAt", 0L);
            simulation.put("updatedAt", System.currentTimeMillis());
        } catch (JSONException ignored) {
        }
        return simulation;
    }

    private static JSONObject defaultData(Context context) {
        JSONObject data = new JSONObject();
        JSONObject selected = new JSONObject();
        try {
            selected.put("lat", 31.230416);
            selected.put("lon", 121.473701);
            boolean english = "en".equals(systemLanguage(context));
            selected.put("label", english ? "Shanghai · People's Square" : "上海 · 人民广场");
            selected.put("address", english ? "Huangpu District, Shanghai" : "上海市黄浦区");
            selected.put("source", "default");
            selected.put("id", placeId(31.230416, 121.473701));

            JSONObject legacy = readLegacySelection(context);
            if (legacy != null) {
                selected = legacy;
            }

            JSONObject settings = new JSONObject();
            settings.put("language", "system");
            settings.put("units", "km");
            settings.put("mapLayer", "road");
            settings.put("guardMode", "strong");
            settings.put("islandMode", "auto");
            data.put("schemaVersion", SCHEMA_VERSION);
            data.put("selected", selected);
            data.put("recents", new JSONArray());
            data.put("favorites", new JSONArray());
            data.put("routes", new JSONArray());
            data.put("settings", settings);
        } catch (JSONException ignored) {
        }
        return data;
    }

    private static JSONObject readLegacySelection(Context context) {
        try {
            SharedPreferences core = context.getSharedPreferences("local_core", Context.MODE_PRIVATE);
            if (core.contains("last_lat_bits") && core.contains("last_lon_bits")) {
                double lat = Double.longBitsToDouble(core.getLong("last_lat_bits", 0L));
                double lon = Double.longBitsToDouble(core.getLong("last_lon_bits", 0L));
                if (GeoMath.valid(lat, lon)) {
                    JSONObject out = new JSONObject();
                    out.put("lat", lat);
                    out.put("lon", lon);
                    out.put("label", core.getString("last_label", ""));
                    out.put("address", "");
                    out.put("source", "legacy");
                    out.put("id", placeId(lat, lon));
                    return out;
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static void repairData(Context context, JSONObject data) {
        try {
            int schemaVersion = data.optInt("schemaVersion", 1);
            if (normalizePlace(data.optJSONObject("selected"), "map") == null) {
                boolean english = "en".equals(systemLanguage(context));
                data.put("selected", new JSONObject()
                        .put("lat", 31.230416)
                        .put("lon", 121.473701)
                        .put("label", english ? "Shanghai · People's Square" : "上海 · 人民广场")
                        .put("address", english ? "Huangpu District, Shanghai" : "上海市黄浦区")
                        .put("source", "default")
                        .put("id", placeId(31.230416, 121.473701)));
            }
            if (data.optJSONArray("recents") == null) {
                data.put("recents", new JSONArray());
            }
            if (data.optJSONArray("favorites") == null) {
                data.put("favorites", new JSONArray());
            }
            if (data.optJSONArray("routes") == null) {
                data.put("routes", new JSONArray());
            }
            JSONObject settings = data.optJSONObject("settings");
            if (settings == null) {
                settings = new JSONObject();
                data.put("settings", settings);
            }
            if (!settings.has("language")) {
                settings.put("language", "system");
            } else if (schemaVersion < SCHEMA_VERSION
                    && "zh".equals(settings.optString("language", "system"))) {
                // Version 1 always wrote Chinese, even when the device was English.
                settings.put("language", "system");
            }
            if (!settings.has("units")) {
                settings.put("units", "km");
            }
            if (!settings.has("mapLayer")) {
                settings.put("mapLayer", "road");
            }
            settings.put("guardMode",
                    normalizeGuardMode(settings.optString("guardMode", "strong")));
            settings.put("islandMode",
                    normalizeIslandMode(settings.optString("islandMode", "auto")));
            JSONObject selected = data.optJSONObject("selected");
            if (selected != null && "default".equals(selected.optString("source", ""))
                    && "system".equals(settings.optString("language", "system"))) {
                boolean english = "en".equals(systemLanguage(context));
                selected.put("label", english ? "Shanghai · People's Square" : "上海 · 人民广场");
                selected.put("address", english ? "Huangpu District, Shanghai" : "上海市黄浦区");
            }
            if (schemaVersion < SCHEMA_VERSION) {
                data.put("schemaVersion", SCHEMA_VERSION);
            }
        } catch (JSONException ignored) {
        }
    }

    static String systemLanguage(Context context) {
        try {
            android.content.res.Configuration configuration = context.getResources().getConfiguration();
            Locale locale = configuration.getLocales() != null && !configuration.getLocales().isEmpty()
                    ? configuration.getLocales().get(0)
                    : configuration.locale;
            return locale != null && "zh".equals(locale.getLanguage()) ? "zh" : "en";
        } catch (Throwable ignored) {
            return "en";
        }
    }

    static String systemLocaleTag(Context context) {
        try {
            android.content.res.Configuration configuration = context.getResources().getConfiguration();
            Locale locale = configuration.getLocales() != null && !configuration.getLocales().isEmpty()
                    ? configuration.getLocales().get(0)
                    : configuration.locale;
            return locale == null ? "en-US" : locale.toLanguageTag();
        } catch (Throwable ignored) {
            return "en-US";
        }
    }

    static String normalizeIslandMode(String value) {
        if ("system".equals(value) || "overlay".equals(value)
                || "notification".equals(value)) {
            return value;
        }
        return "auto";
    }

    static String normalizeGuardMode(String value) {
        return "standard".equals(value) ? "standard" : "strong";
    }

    private static JSONObject normalizePlace(JSONObject input, String source) {
        if (input == null) {
            return null;
        }
        double lat = input.optDouble("lat", Double.NaN);
        double lon = input.optDouble("lon", input.optDouble("lng", Double.NaN));
        if (!GeoMath.valid(lat, lon)) {
            return null;
        }
        JSONObject out = new JSONObject();
        try {
            String label = input.optString("label", "").trim();
            String address = input.optString("address", "").trim();
            if (label.length() == 0) {
                label = GeoMath.formatCoordinate(lat) + ", " + GeoMath.formatCoordinate(lon);
            }
            out.put("lat", lat);
            out.put("lon", lon);
            out.put("label", label);
            out.put("address", address);
            out.put("source", input.optString("source", source));
            out.put("id", placeId(lat, lon));
            out.put("updatedAt", System.currentTimeMillis());
        } catch (JSONException ignored) {
        }
        return out;
    }

    private static JSONArray putFirst(JSONArray existing, JSONObject item, int limit) {
        JSONArray out = new JSONArray();
        out.put(item);
        if (existing != null) {
            int existingIndex = indexOfPoint(existing, item.optDouble("lat"), item.optDouble("lon"));
            for (int i = 0; i < existing.length() && out.length() < limit; i++) {
                if (i == existingIndex) {
                    continue;
                }
                JSONObject candidate = existing.optJSONObject(i);
                if (candidate != null) {
                    out.put(candidate);
                }
            }
        }
        return out;
    }

    private static int indexOfPoint(JSONArray array, double lat, double lon) {
        for (int i = 0; i < array.length(); i++) {
            JSONObject item = array.optJSONObject(i);
            if (item != null
                    && Math.abs(item.optDouble("lat", Double.NaN) - lat) <= SAME_POINT_EPSILON
                    && Math.abs(item.optDouble("lon", Double.NaN) - lon) <= SAME_POINT_EPSILON) {
                return i;
            }
        }
        return -1;
    }

    static String placeId(double lat, double lon) {
        return String.format(Locale.US, "place_%.5f_%.5f", lat, lon).replace('-', 'm');
    }

    private static void persist(Context context, JSONObject data) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_DATA, data.toString())
                .apply();
    }
}
