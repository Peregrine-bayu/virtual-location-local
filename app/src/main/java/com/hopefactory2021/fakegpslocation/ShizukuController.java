package com.hopefactory2021.fakegpslocation;

import android.content.Context;
import android.os.Build;

import org.json.JSONObject;

final class ShizukuController {
    interface StateListener {
        void onStateChanged();
    }

    private ShizukuController() {
    }

    static void attach(Context context, StateListener listener) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            ShizukuApi24.attach(context, listener);
        }
    }

    static void detach() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            ShizukuApi24.detach();
        }
    }

    static JSONObject status(Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) {
            return ShizukuApi24.unsupported();
        }
        return ShizukuApi24.status(context);
    }

    static JSONObject requestPrepare(Context context, StateListener listener) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) {
            return ShizukuApi24.unsupported();
        }
        return ShizukuApi24.requestPrepare(context, listener);
    }
}
