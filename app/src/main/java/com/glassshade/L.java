package com.glassshade;

import android.util.Log;

import de.robv.android.xposed.XposedBridge;

/** Логирование: журнал LSPosed и обычный logcat. */
final class L {
    private static final String TAG = "GlassShade";
    private L() {}
    static void i(String m) {
        try { Log.i(TAG, m); } catch (Throwable ignored) {}
        try { XposedBridge.log("[" + TAG + "] " + m); } catch (Throwable ignored) {}
    }
    static void w(String m) { i("WARN " + m); }
    static void e(Throwable t) {
        try { Log.e(TAG, "ERROR", t); } catch (Throwable ignored) {}
        try { XposedBridge.log("[" + TAG + "] ERROR"); XposedBridge.log(t); } catch (Throwable ignored) {}
    }
}
