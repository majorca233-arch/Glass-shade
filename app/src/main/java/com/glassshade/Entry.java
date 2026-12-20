package com.glassshade;

import android.app.Application;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public class Entry implements IXposedHookLoadPackage {
    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lp) {
        if (!"com.android.systemui".equals(lp.packageName)) return;
        L.i("loaded into SystemUI, process=" + lp.processName + ", version=" + Config.VERSION_CODE);

        try {
            XposedHelpers.findAndHookMethod(Application.class, "onCreate", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    final Context ctx = (Context) param.thisObject;
                    new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
                        @Override
                        public void run() {
                            try {
                                Toast.makeText(ctx, "Glass Shade 0.3: загружен. Свайп вниз справа вверху", Toast.LENGTH_LONG).show();
                            } catch (Throwable t) {
                                L.e(t);
                            }
                            if (Config.ENABLE_CONTROL_CENTER) ControlCenter.init(ctx);
                        }
                    }, 6000);
                }
            });
        } catch (Throwable t) {
            L.e(t);
        }

        try {
            BlurHooks.install(lp.classLoader);
        } catch (Throwable t) {
            L.e(t);
        }
        if (Config.PROBE) {
            try {
                ProbeHooks.install(lp.classLoader);
            } catch (Throwable t) {
                L.e(t);
            }
        }
    }
}
