import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public final class SourceRegressionHarness {
    private static int checks;

    private SourceRegressionHarness() {
    }

    public static void main(String[] args) throws Exception {
        String main = read("app/src/main/java/com/hopefactory2021/fakegpslocation/MainActivity.java");
        String manifest = read("app/src/main/AndroidManifest.xml");
        String tile = read("app/src/main/java/com/hopefactory2021/fakegpslocation/VirtualLocationTileService.java");
        String simulation = read("app/src/main/java/com/hopefactory2021/fakegpslocation/SimulationService.java");
        String updateManager = read("app/src/main/java/com/hopefactory2021/fakegpslocation/UpdateManager.java");
        String island = read("app/src/main/java/com/hopefactory2021/fakegpslocation/IslandOverlay.java");
        String launch = read("app/src/main/java/com/hopefactory2021/fakegpslocation/TileLaunchActivity.java");
        String appJs = read("app/src/main/assets/map/app.js");
        String styles = read("app/src/main/assets/map/styles.css");
        String splashStyle = read("app/src/main/res/values-v31/styles.xml");
        String splashLayer = read("app/src/main/res/drawable/launch_background.xml");
        String splashColors = read("app/src/main/res/values/colors.xml");
        String splashNightColors = read("app/src/main/res/values-night/colors.xml");
        String adaptiveIcon = read("app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml");
        String iconGenerator = read("tools/generate_icons.py");

        String onResume = methodBody(main, "protected void onResume()");
        check(!onResume.contains("startSimulationService"),
                "onResume does not start the simulation service");
        check(!main.contains("maybeResumeInterrupted"),
                "legacy auto-resume path is removed");
        check(manifest.contains("android.service.quicksettings.action.QS_TILE"),
                "manifest exposes the quick-settings tile service");
        check(manifest.contains("android.permission.BIND_QUICK_SETTINGS_TILE"),
                "tile service is protected by the platform tile permission");
        check(manifest.contains("android.service.quicksettings.ACTIVE_TILE")
                        && manifest.contains("android.service.quicksettings.TOGGLEABLE_TILE"),
                "tile is declared as an active toggle");
        check(tile.contains("TileLaunchActivity.class") && tile.contains("ACTION_STOP"),
                "tile keeps a transparent foreground bridge for older Android releases");
        check(launch.contains("ACTION_START_FIXED") && launch.contains("startForegroundService"),
                "transparent bridge starts the last fixed point from a TOP activity");
        check(tile.contains("requestStopFromTile"),
                "second tile tap stops the active service without background FGS abuse");
        check(tile.contains("missingStartBlockers") && tile.contains("MainActivity.class"),
                "tile checks prerequisites before opening setup");
        check(manifest.contains("FOREGROUND_SERVICE_SPECIAL_USE")
                        && manifest.contains("android:foregroundServiceType=\"location|specialUse\"")
                        && manifest.contains("PROPERTY_SPECIAL_USE_FGS_SUBTYPE"),
                "simulation service declares a dedicated special-use foreground type");
        check(tile.contains("ACTION_START_FIXED_TILE")
                        && tile.contains("startForegroundService(start)")
                        && tile.contains("TileLaunchActivity.class"),
                "Android 14+ tile starts directly while older systems keep the transparent bridge");
        check(tile.contains("scheduleTileRefresh")
                        && tile.contains("SimulationService.getState(this).optBoolean(\"running\", false)"),
                "tile refreshes its active state after start and stop");
        check(simulation.contains("FOREGROUND_SERVICE_TYPE_SPECIAL_USE"),
                "service requests special-use foreground type on Android 14+");
        check(main.contains("WindowInsets.Type.ime()") && main.contains("view.setPadding"),
                "IME insets keep search results and sheets above the keyboard");
        check(!island.contains("FLAG_BLUR_BEHIND") && !island.contains("setBlurBehindRadius"),
                "floating capsule no longer requests full-screen system blur");
        check(styles.contains("::-webkit-search-cancel-button"),
                "search field hides the duplicate native clear affordance");
        check(updateManager.contains("try {\n                try {\n                    JSONObject result = fetchDirectManifest")
                        && updateManager.contains("} finally {\n                checking = false;"),
                "update checks release busy state on every direct/fallback path");
        check(appJs.contains("function maybeAutoRefreshUpdates()")
                        && appJs.contains("openSettings()")
                        && appJs.contains("setTimeout(maybeAutoRefreshUpdates, 220)")
                        && appJs.contains("setTimeout(maybeAutoRefreshUpdates, 260)"),
                "Settings and Diagnostics auto-refresh stale update metadata");
        check(splashStyle.contains("windowSplashScreenAnimatedIcon\">@drawable/launch_background")
                        && !splashStyle.contains("windowSplashScreenIconBackgroundColor"),
                "Android 12+ splash uses the compact layer without an icon badge");
        check(splashLayer.contains("android:width=\"72dp\"")
                        && splashLayer.contains("android:height=\"72dp\"")
                        && splashLayer.contains("@color/splash_background"),
                "splash mark matches Google Maps' 72dp product-logo footprint");
        check(splashColors.contains("splash_background\">#FFFFFF")
                        && splashNightColors.contains("splash_background\">#131314")
                        && Paths.get("app/src/main/res/drawable-xxxhdpi/ic_splash_mark.png").toFile().isFile()
                        && Paths.get("app/src/main/res/drawable-night-xxxhdpi/ic_splash_mark.png").toFile().isFile(),
                "splash has white and night neutral surfaces with dedicated marks");
        check(adaptiveIcon.contains("@drawable/ic_launcher_background")
                        && adaptiveIcon.contains("@drawable/ic_launcher_foreground")
                        && adaptiveIcon.contains("@drawable/ic_launcher_monochrome"),
                "adaptive launcher icon separates full-bleed background and compact mark");
        check(iconGenerator.contains("white_silhouette(432, 0.46)")
                        && iconGenerator.contains("gradient_icon(size, 0.54, \"rounded\")"),
                "launcher mark stays at Google Maps-like safe-zone proportions");

        System.out.println("SourceRegressionHarness: " + checks + " checks passed");
    }

    private static String read(String path) throws Exception {
        Path resolved = Paths.get(path);
        return new String(Files.readAllBytes(resolved), StandardCharsets.UTF_8);
    }

    private static String methodBody(String source, String signature) {
        int start = source.indexOf(signature);
        if (start < 0) {
            throw new AssertionError("Missing method: " + signature);
        }
        int open = source.indexOf('{', start);
        int depth = 0;
        boolean inString = false;
        boolean escaped = false;
        for (int i = open; i < source.length(); i++) {
            char c = source.charAt(i);
            if (inString) {
                if (escaped) {
                    escaped = false;
                } else if (c == '\\') {
                    escaped = true;
                } else if (c == '"') {
                    inString = false;
                }
                continue;
            }
            if (c == '"') {
                inString = true;
            } else if (c == '{') {
                depth++;
            } else if (c == '}') {
                depth--;
                if (depth == 0) {
                    return source.substring(open, i + 1);
                }
            }
        }
        throw new AssertionError("Unclosed method: " + signature);
    }

    private static void check(boolean condition, String label) {
        if (!condition) {
            throw new AssertionError("Failed: " + label);
        }
        checks++;
        System.out.println("PASS " + label);
    }
}
