package com.glassshade;

import android.animation.ValueAnimator;
import android.view.animation.PathInterpolator;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;

/** Хуки на контроллер размытия шторки Samsung. */
final class BlurHooks {
    private static final String CLS = "com.android.systemui.blur.SecQpBlurController";
    private BlurHooks() {}

    static void install(ClassLoader cl) {
        Class<?> c = XposedHelpers.findClassIfExists(CLS, cl);
        if (c == null) {
            L.w("class not found: " + CLS);
            return;
        }

        if (Config.BLUR_ANIMATOR_INTERPOLATOR) {
            int n = XposedBridge.hookAllMethods(c, "makeAnimationAndRun", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    try {
                        Object a = XposedHelpers.getObjectField(param.thisObject, "blurAnimator");
                        if (a instanceof ValueAnimator) {
                            // ease-out, близко к кривой iOS
                            ((ValueAnimator) a).setInterpolator(new PathInterpolator(0.22f, 1f, 0.36f, 1f));
                        }
                    } catch (Throwable t) {
                        L.e(t);
                    }
                }
            }).size();
            L.i("makeAnimationAndRun hooked: " + n);
        }

        if (Config.BLUR_EASE_DOBLUR) {
            int n = XposedBridge.hookAllMethods(c, "doBlur", new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    if (param.args != null && param.args.length > 0 && param.args[0] instanceof Float) {
                        float f = (Float) param.args[0];
                        if (f > 0f && f < 1f) {
                            float r = 1f - f;
                            param.args[0] = 1f - r * r * r;
                        }
                    }
                }
            }).size();
            L.i("doBlur hooked: " + n);
        }
    }
}
