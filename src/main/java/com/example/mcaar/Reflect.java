package com.example.mcaar;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import com.mojang.logging.LogUtils;
import org.slf4j.Logger;

/** เรียกเมธอด/อ่านฟิลด์ของมอดอื่นด้วยชื่อ จะได้ build โดยไม่ต้องมี jar ของมอดนั้น (ค้น [mcaar] ใน latest.log ถ้าพลาด) */
public final class Reflect {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Map<String, Method> METHODS = new ConcurrentHashMap<>();
    private static final Map<String, Field> FIELDS = new ConcurrentHashMap<>();
    private static final Set<String> LOGGED = ConcurrentHashMap.newKeySet();

    private Reflect() {}

    public static Object call(Object target, String name, Object... args) {
        if (target == null) return null;
        String key = target.getClass().getName() + "#" + name + "/" + args.length;
        try {
            Method m = METHODS.get(key);
            if (m == null) {
                m = findMethod(target.getClass(), name, args.length);
                if (m == null) {
                    log(key + " (method not found)", null);
                    return null;
                }
                METHODS.put(key, m);
            }
            return m.invoke(target, args);
        } catch (InvocationTargetException e) {
            log(key, e.getCause() != null ? e.getCause() : e);
            return null;
        } catch (Throwable t) {
            log(key, t);
            return null;
        }
    }

    public static Object field(Object target, String name) {
        if (target == null) return null;
        String key = target.getClass().getName() + "." + name;
        try {
            Field f = FIELDS.get(key);
            if (f == null) {
                for (Class<?> k = target.getClass(); k != null && f == null; k = k.getSuperclass()) {
                    try {
                        f = k.getDeclaredField(name);
                    } catch (NoSuchFieldException ignored) {
                        // ลองคลาสแม่ต่อ
                    }
                }
                if (f == null) {
                    log(key + " (field not found)", null);
                    return null;
                }
                f.setAccessible(true);
                FIELDS.put(key, f);
            }
            return f.get(target);
        } catch (Throwable t) {
            log(key, t);
            return null;
        }
    }

    public static boolean isInstance(Object o, String className) {
        if (o == null) return false;
        for (Class<?> c = o.getClass(); c != null; c = c.getSuperclass()) {
            if (c.getName().equals(className)) return true;
        }
        return false;
    }

    private static void log(String what, Throwable t) {
        if (LOGGED.add(what)) {
            if (t != null) LOGGER.warn("[mcaar] {} failed", what, t);
            else LOGGER.warn("[mcaar] {}", what);
        }
    }

    private static Method findMethod(Class<?> c, String name, int argCount) {
        for (Method m : c.getMethods()) {
            if (m.getName().equals(name) && m.getParameterCount() == argCount
                    && !m.isBridge() && !m.isSynthetic()) {
                return m;
            }
        }
        for (Class<?> k = c; k != null; k = k.getSuperclass()) {
            for (Method m : k.getDeclaredMethods()) {
                if (m.getName().equals(name) && m.getParameterCount() == argCount
                        && !m.isBridge() && !m.isSynthetic()) {
                    try {
                        m.setAccessible(true);
                    } catch (Throwable t) {
                        return null;
                    }
                    return m;
                }
            }
        }
        return null;
    }
}
