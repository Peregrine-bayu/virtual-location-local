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
        String launch = read("app/src/main/java/com/hopefactory2021/fakegpslocation/TileLaunchActivity.java");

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
                "tile routes Android 11+ starts through the transparent foreground bridge");
        check(launch.contains("ACTION_START_FIXED") && launch.contains("startForegroundService"),
                "transparent bridge starts the last fixed point from a TOP activity");
        check(tile.contains("requestStopFromTile"),
                "second tile tap stops the active service without background FGS abuse");
        check(tile.contains("missingStartBlockers") && tile.contains("MainActivity.class"),
                "tile checks prerequisites before opening setup");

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
