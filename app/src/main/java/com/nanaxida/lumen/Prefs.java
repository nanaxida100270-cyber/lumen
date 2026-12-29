package com.nanaxida.lumen;

import android.content.Context;
import android.content.SharedPreferences;

import java.lang.reflect.Proxy;

final class Prefs {
    private static final String GROUP = "config";
    private static final String LOCAL = "lumen_ui";
    private static final String KEY = "json";
    private static volatile Object service;
    private static Context app;

    private Prefs() {}

    static void init(Context ctx) {
        app = ctx.getApplicationContext();
        try {
            Class<?> helper = Class.forName("io.github.libxposed.service.XposedServiceHelper");
            Class<?> cls = Class.forName("io.github.libxposed.service.XposedServiceHelper$OnServiceListener");
            Object listener = Proxy.newProxyInstance(cls.getClassLoader(), new Class<?>[]{cls},
                    (p, m, a) -> {
                        if ("onServiceBind".equals(m.getName()) && a != null && a.length > 0) {
                            service = a[0];
                            sync();
                        } else if ("onServiceDied".equals(m.getName())) {
                            service = null;
                        }
                        return null;
                    });
            helper.getMethod("registerListener", cls).invoke(null, listener);
        } catch (Throwable ignored) {
        }
    }

    static boolean connected() { return service != null; }

    static String read(Context ctx) {
        SharedPreferences r = remote();
        if (r != null) {
            String v = r.getString(KEY, null);
            if (v != null) return v;
        }
        return local(ctx).getString(KEY, null);
    }

    static void write(Context ctx, String json) {
        local(ctx).edit().putString(KEY, json).apply();
        SharedPreferences r = remote();
        if (r != null) r.edit().putString(KEY, json).apply();
    }

    private static void sync() {
        try {
            if (app == null) return;
            String v = local(app).getString(KEY, null);
            SharedPreferences r = remote();
            if (v != null && r != null) r.edit().putString(KEY, v).apply();
        } catch (Throwable ignored) {}
    }

    private static SharedPreferences local(Context ctx) {
        return ctx.getSharedPreferences(LOCAL, Context.MODE_PRIVATE);
    }

    private static SharedPreferences remote() {
        Object s = service;
        if (s == null) return null;
        try {
            return (SharedPreferences) s.getClass()
                    .getMethod("getRemotePreferences", String.class).invoke(s, GROUP);
        } catch (Throwable t) {
            return null;
        }
    }
}
