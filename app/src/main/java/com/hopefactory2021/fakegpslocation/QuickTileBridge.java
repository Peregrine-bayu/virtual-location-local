package com.hopefactory2021.fakegpslocation;

import android.content.ComponentName;
import android.content.Context;
import android.os.Build;
import android.service.quicksettings.TileService;

final class QuickTileBridge {
    private static final String TILE_SERVICE =
            "com.hopefactory2021.fakegpslocation.VirtualLocationTileService";

    private QuickTileBridge() {
    }

    static void requestListening(Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) {
            return;
        }
        try {
            TileService.requestListeningState(
                    context,
                    new ComponentName(context.getPackageName(), TILE_SERVICE));
        } catch (Throwable ignored) {
        }
    }
}
