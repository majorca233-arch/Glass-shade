package com.glassshade;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.concurrent.atomic.AtomicInteger;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;

/** Разведка: логирует первые вызовы методов выбранных классов. */
final class ProbeHooks {
    private ProbeHooks() {}

    static void install(ClassLoader cl) {
        for (String name : Config.PROBE_CLASSES) {
            Class<?> c = XposedHelpers.findClassIfExists(name, cl);
            if (c == null) {
                L.w("probe: class not found " + name);
                continue;
            }
            Method[] ms;
            try {
                ms = c.getDeclaredMethods();
            } catch (Throwable t) {
                L.e(t);
                continue;
            }
            int hooked = 0;
            for (Method m : ms) {
                int mod = m.getModifiers();
                if (Modifier.isAbstract(mod) || Modifier.isNative(mod)) continue;
                if (m.isSynthetic() || m.isBridge() || m.getName().contains("$")) continue;
                try {
                    XposedBridge.hookMethod(m, new Probe(c.getSimpleName() + "#" + m.getName()));
                    hooked++;
                } catch (Throwable ignored) {
                }
            }
            L.i("probe: " + c.getSimpleName() + " hooked " + hooked + " methods");
        }
    }

    private static final class Probe extends XC_MethodHook {
        private final String label;
        private final AtomicInteger count = new AtomicInteger();

        Probe(String label) { this.label = label; }

        @Override
        protected void beforeHookedMethod(MethodHookParam param) {
            int n = count.incrementAndGet();
            if (n > Config.PROBE_MAX_PER_METHOD) return;
            StringBuilder sb = new StringBuilder("call ").append(label).append('(');
            try {
                if (param.args != null) {
                    for (int i = 0; i < param.args.length; i++) {
                        if (i > 0) sb.append(", ");
                        sb.append(fmt(param.args[i]));
                    }
                }
            } catch (Throwable ignored) {
            }
            sb.append(")  #").append(n);
            L.i(sb.toString());
        }

        private static String fmt(Object o) {
            if (o == null) return "null";
            if (o instanceof Number || o instanceof Boolean || o instanceof Character || o instanceof Enum) {
                return String.valueOf(o);
            }
            if (o instanceof String) {
                String s = (String) o;
                return s.length() > 40 ? s.substring(0, 40) + "…" : s;
            }
            return o.getClass().getSimpleName();
        }
    }
}
