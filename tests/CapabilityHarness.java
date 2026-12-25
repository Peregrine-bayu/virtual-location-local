package com.hopefactory2021.fakegpslocation;

import org.json.JSONObject;

public final class CapabilityHarness {
    private static int passed;

    private CapabilityHarness() {
    }

    public static void main(String[] args) {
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
}
