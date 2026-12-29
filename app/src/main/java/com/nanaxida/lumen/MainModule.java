package com.nanaxida.lumen;

import android.app.ActivityManager;
import android.content.SharedPreferences;
import android.os.Build;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;

import io.github.libxposed.api.XposedModule;
import io.github.libxposed.api.XposedModuleInterface;

public class MainModule extends XposedModule {

    private static final String PKG = "com.epicgames.fortnite";
    private Config cfg = new Config();

    @Override
    public void onPackageLoaded(XposedModuleInterface.PackageLoadedParam param) {
        if (!PKG.equals(param.getPackageName())) return;
        cfg = loadConfig();
        if (!cfg.enabled) return;

        ClassLoader cl = param.getDefaultClassLoader();
        if (cfg.spoofBuild)   try { spoofBuildFields(); } catch (Throwable ignored) {}
        if (cfg.spoofProps)   try { hookSystemProperties(); } catch (Throwable ignored) {}
        if (cfg.spoofMap)     try { hookHashMapPut(cl); } catch (Throwable ignored) {}
        if (cfg.boostRefresh) try { hookRefreshRate(cl); } catch (Throwable ignored) {}
        if (cfg.boostMemory)  try { hookMemory(cl); } catch (Throwable ignored) {}
    }

    private Config loadConfig() {
        try {
            Method m = XposedModule.class.getMethod("getRemotePreferences", String.class);
            SharedPreferences p = (SharedPreferences) m.invoke(this, Config.GROUP);
            p.registerOnSharedPreferenceChangeListener((sp, key) -> {
                if (Config.KEY.equals(key)) cfg = Config.parse(sp.getString(Config.KEY, null));
            });
            return Config.from(p);
        } catch (Throwable t) {
            return new Config();
        }
    }

    private void spoofBuildFields() throws Throwable {
        Class<?> uc = Class.forName("sun.misc.Unsafe");
        Field uf = uc.getDeclaredField("theUnsafe");
        uf.setAccessible(true);
        Object unsafe = uf.get(null);
        Method offset = uc.getMethod("staticFieldOffset", Field.class);
        Method base = uc.getMethod("staticFieldBase", Field.class);
        Method put = uc.getMethod("putObject", Object.class, long.class, Object.class);

        set(unsafe, offset, base, put, "HARDWARE", cfg.hardware);
        set(unsafe, offset, base, put, "SOC_MODEL", cfg.socModel);
        set(unsafe, offset, base, put, "SOC_MANUFACTURER", cfg.socManufacturer);
        set(unsafe, offset, base, put, "BOARD", cfg.board);
    }

    private static void set(Object unsafe, Method offset, Method base, Method put,
                            String name, String value) {
        try {
            Field f = Build.class.getDeclaredField(name);
            f.setAccessible(true);
            long o = (long) offset.invoke(unsafe, f);
            Object b = base.invoke(unsafe, f);
            put.invoke(unsafe, b, o, value);
        } catch (Throwable ignored) {}
    }

    private void hookSystemProperties() throws Throwable {
        Class<?> sp = Class.forName("android.os.SystemProperties");
        Method get = sp.getDeclaredMethod("get", String.class, String.class);
        final Map<String, String> map = new HashMap<>();
        map.put("ro.soc.model", cfg.socModel);
        map.put("ro.soc.manufacturer", cfg.socManufacturer);
        map.put("ro.board.platform", cfg.board);
        map.put("ro.hardware", cfg.hardware);

        hook(get).intercept(chain -> {
            Object k = chain.getArg(0);
            if (k instanceof String) {
                String v = map.get(k);
                if (v != null) return v;
            }
            return chain.proceed();
        });
    }

    private void hookHashMapPut(ClassLoader cl) throws Throwable {
        Class<?> hm = cl.loadClass("java.util.HashMap");
        Method put = hm.getMethod("put", Object.class, Object.class);
        final Map<String, String> spoof = new HashMap<>();
        spoof.put("hardware", cfg.hardware);
        spoof.put("processor", "Qualcomm Technologies, Inc " + cfg.socModel);
        spoof.put("board", cfg.board);
        spoof.put("soc_model", cfg.socModel);
        spoof.put("soc_manufacturer", cfg.socManufacturer);

        hook(put).intercept(chain -> {
            Object k = chain.getArg(0);
            if (k instanceof String) {
                String v = spoof.get(k);
                if (v != null) return chain.proceed(new Object[]{k, v});
            }
            return chain.proceed();
        });
    }

    private void hookRefreshRate(ClassLoader cl) throws Throwable {
        Class<?> display = cl.loadClass("android.view.Display");
        Method m = display.getMethod("getRefreshRate");
        hook(m).intercept(chain -> {
            float r = (float) chain.proceed();
            return Math.max(r, cfg.refreshRate);
        });
    }

    private void hookMemory(ClassLoader cl) throws Throwable {
        Class<?> am = cl.loadClass("android.app.ActivityManager");
        Method m = am.getMethod("getMemoryInfo", ActivityManager.MemoryInfo.class);
        final long bytes = cfg.totalMemGb * 1024L * 1024L * 1024L;

        hook(m).intercept(chain -> {
            Object r = chain.proceed();
            ActivityManager.MemoryInfo info = (ActivityManager.MemoryInfo) chain.getArg(0);
            if (info != null && info.totalMem < bytes) {
                info.totalMem = bytes;
                info.availMem = Math.max(info.availMem, bytes / 2);
                info.lowMemory = false;
            }
            return r;
        });
    }
}
