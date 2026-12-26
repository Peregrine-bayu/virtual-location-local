package com.hopefactory2021.fakegpslocation;

import org.json.JSONObject;

public final class CapabilityHarness {
    private static int passed;

    private CapabilityHarness() {
    }

    public static void main(String[] args) throws Exception {
        expect("auto -> standard live updates",
                CapabilityManager.resolve("auto", 37, true, true, true),
                "system", "standard_live_updates", "system");
        expect("auto on older Android -> floating capsule",
                CapabilityManager.resolve("auto", 35, false, true, true),
                "overlay", "floating_capsule_fallback", "overlay");
        expect("auto without overlay -> ongoing notification",
                CapabilityManager.resolve("auto", 35, false, false, true),
                "notification", "notifications_only", "notification");
        expect("explicit overlay overrides system provider",
                CapabilityManager.resolve("overlay", 37, true, true, true),
                "overlay", "floating_capsule_ready", "system");
        expect("explicit overlay without permission falls back",
                CapabilityManager.resolve("overlay", 37, true, false, true),
                "notification", "overlay_permission_required", "system");
        expect("explicit system on older Android falls back",
                CapabilityManager.resolve("system", 35, false, true, true),
                "notification", "system_live_updates_unavailable", "overlay");
        expect("notification-only preference",
                CapabilityManager.resolve("notification", 37, true, true, true),
                "notification", "notifications_preferred", "system");
        expect("missing notification permission",
                CapabilityManager.resolve("auto", 35, false, false, false),
                "notification", "island_setup_required", "notification");
        expect("system permission missing on API 36",
                CapabilityManager.resolve("auto", 36, false, true, true),
                "overlay", "floating_capsule_fallback", "overlay");

        JSONObject selected = new JSONObject()
                .put("lat", 39.9042)
                .put("lon", 116.4074)
                .put("label", "Beijing")
                .put("address", "Dongcheng");
        JSONObject simulation = new JSONObject()
                .put("lat", 31.230416)
                .put("lon", 121.473701)
                .put("label", "Shanghai")
                .put("address", "Huangpu");
        JSONObject preferred = AppRepository.resolveTilePlace(selected, simulation);
        check("tile uses the latest selected place",
                preferred != null
                        && Math.abs(preferred.optDouble("lat") - 39.9042) < 0.000001
                        && "Beijing".equals(preferred.optString("label")));

        JSONObject invalidSelected = new JSONObject().put("lat", 95.0).put("lon", 0.0);
        JSONObject fallback = AppRepository.resolveTilePlace(invalidSelected, simulation);
        check("tile falls back to the last simulation point",
                fallback != null
                        && Math.abs(fallback.optDouble("lat") - 31.230416) < 0.000001
                        && "Shanghai".equals(fallback.optString("label")));
        check("tile rejects missing coordinates",
                AppRepository.resolveTilePlace(new JSONObject(), new JSONObject()) == null);
        System.out.println("CapabilityHarness: " + passed + " checks passed");
    }

    private static void expect(String name, JSONObject result, String provider,
            String reason, String recommended) {
        boolean ok = provider.equals(result.optString("provider"))
                && reason.equals(result.optString("reason"))
                && recommended.equals(result.optString("recommendedProvider"));
        if (!ok) {
            throw new AssertionError(name + " -> " + result);
        }
        passed += 1;
        System.out.println("PASS " + name);
    }

    private static void check(String name, boolean condition) {
        if (!condition) {
            throw new AssertionError(name);
        }
        passed += 1;
        System.out.println("PASS " + name);
    }
}
