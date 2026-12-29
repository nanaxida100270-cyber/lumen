package com.nanaxida.lumen;

import android.app.ActivityManager;
import android.content.SharedPreferences;
import android.graphics.Matrix;
import android.os.Build;
import android.util.Log;
import android.view.Display;
import android.view.SurfaceView;
import android.view.SurfaceHolder;
import android.view.View;
import android.view.WindowMetrics;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

import io.github.libxposed.api.XposedModule;
import io.github.libxposed.api.XposedModuleInterface;

public class MainModule extends XposedModule {

    private static final String PKG = "com.epicgames.fortnite";
    private static final String TAG = "Lumen";
    private final Config cfg = new Config();
    private final Map<SurfaceHolder, Boolean> trackedHolders = new WeakHashMap<>();
    private final ThreadLocal<AtomicBoolean> IN_SELF = ThreadLocal.withInitial(() -> new AtomicBoolean(false));
    private int[] physicalSize = null;
    private SharedPreferences remotePrefs = null;

    @Override
    public void onPackageLoaded(XposedModuleInterface.PackageLoadedParam param) {
        if (!PKG.equals(param.getPackageName())) return;
        
        Log.d(TAG, "Fortnite 进程加载，初始化 Lumen 模块");
        
        cfg.copyFrom(loadConfig());
        if (!cfg.enabled) {
            Log.d(TAG, "模块被禁用，跳过所有 Hook");
            return;
        }

        ClassLoader cl = param.getDefaultClassLoader();

        if (cfg.lockSurface) {
            try { 
                hookSurfaceView(cl);
                Log.d(TAG, "分辨率锁定 Hook 已安装");
            } catch (Throwable e) {
                Log.e(TAG, "分辨率锁定 Hook 安装失败", e);
            }
        }
        if (cfg.spoofBuild)   try { spoofBuildFields(); Log.d(TAG, "Build 伪造已安装"); } catch (Throwable e) { Log.e(TAG, "Build 伪造失败", e); }
        if (cfg.spoofProps)   try { hookSystemProperties(); Log.d(TAG, "系统属性 Hook 已安装"); } catch (Throwable e) { Log.e(TAG, "系统属性 Hook 失败", e); }
        if (cfg.spoofMap)     try { hookHashMapPut(cl); Log.d(TAG, "HashMap Hook 已安装"); } catch (Throwable e) { Log.e(TAG, "HashMap Hook 失败", e); }
        if (cfg.boostRefresh) try { hookRefreshRate(cl); Log.d(TAG, "刷新率 Hook 已安装"); } catch (Throwable e) { Log.e(TAG, "刷新率 Hook 失败", e); }
        if (cfg.boostMemory)  try { hookMemory(cl); Log.d(TAG, "内存 Hook 已安装"); } catch (Throwable e) { Log.e(TAG, "内存 Hook 失败", e); }
        if (cfg.syncDisplayMetrics) try { hookDisplayMetrics(cl); Log.d(TAG, "显示参数 Hook 已安装"); } catch (Throwable e) { Log.e(TAG, "显示参数 Hook 失败", e); }
        if (cfg.scaleTouchCoords) try { hookMotionEventTransform(cl); Log.d(TAG, "触控坐标 Hook 已安装"); } catch (Throwable e) { Log.e(TAG, "触控坐标 Hook 失败", e); }
    }

    private Config loadConfig() {
        try {
            Method m = XposedModule.class.getMethod("getRemotePreferences", String.class);
            SharedPreferences p = (SharedPreferences) m.invoke(this, Config.GROUP);
            remotePrefs = p;
            
            // 添加配置变化监听，实时更新 cfg 对象
            p.registerOnSharedPreferenceChangeListener((sp, key) -> {
                if (Config.KEY.equals(key)) {
                    Config newCfg = Config.from(sp.getString(Config.KEY, null));
                    cfg.copyFrom(newCfg);
                    Log.d(TAG, "配置已更新：resolutionMode=" + cfg.resolutionMode + 
                           ", lockSurface=" + cfg.lockSurface + 
                           ", syncDisplayMetrics=" + cfg.syncDisplayMetrics);
                }
            });
            
            Config c = Config.from(p);
            Log.d(TAG, "配置读取成功：resolutionMode=" + c.resolutionMode);
            return c;
        } catch (Throwable t) {
            Log.e(TAG, "配置读取失败，使用默认值", t);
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
        Map<String, String> map = new HashMap<>();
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
        Map<String, String> spoof = new HashMap<>();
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
        long bytes = cfg.totalMemGb * 1024L * 1024L * 1024L;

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

    private void hookSurfaceView(ClassLoader cl) throws Throwable {
        Class<?> sv = cl.loadClass("android.view.SurfaceView");
        Method onAttached = sv.getDeclaredMethod("onAttachedToWindow");
        Method onLayout = sv.getDeclaredMethod("layout", int.class, int.class, int.class, int.class);

        hook(onAttached).intercept(chain -> {
            chain.proceed();
            try {
                View self = (View) chain.getThisObject();
                SurfaceHolder holder = self.getHolder();
                if (holder != null && !trackedHolders.containsKey(holder)) {
                    trackedHolders.put(holder, true);
                    hookSurfaceHolder(holder);
                    Log.d(TAG, "SurfaceHolder 已跟踪，注册 Hook");
                }
            } catch (Throwable ignored) {}
            return null;
        });

        hook(onLayout).intercept(chain -> {
            chain.proceed();
            try {
                View self = (View) chain.getThisObject();
                SurfaceHolder holder = self.getHolder();
                if (holder != null && trackedHolders.containsKey(holder)) {
                    int w = (int) chain.getArg(2) - (int) chain.getArg(0);
                    int h = (int) chain.getArg(3) - (int) chain.getArg(1);
                    applySurfaceSize(holder, w, h);
                }
            } catch (Throwable ignored) {}
            return null;
        });
    }

    private void hookSurfaceHolder(SurfaceHolder holder) {
        try {
            Class<?> c = holder.getClass();
            while (c != Object.class) {
                try {
                    Method setFixed = c.getDeclaredMethod("setFixedSize", int.class, int.class);
                    setFixed.setAccessible(true);
                    hook(setFixed).intercept(chain -> {
                        if (IN_SELF.get().getAndSet(true)) return chain.proceed();
                        try {
                            int w = (int) chain.getArg(0);
                            int h = (int) chain.getArg(1);
                            if (w > 0 && h > 0) {
                                int[] target = calcTarget(w, h);
                                if (target != null && (target[0] != w || target[1] != h)) {
                                    Log.d(TAG, "分辨率修改: (" + w + "x" + h + ") → (" + target[0] + "x" + target[1] + ")");
                                    chain.proceed(new Object[]{target[0], target[1]});
                                    return null;
                                }
                            }
                        } finally {
                            IN_SELF.get().set(false);
                        }
                        return chain.proceed();
                    });
                    return;
                } catch (NoSuchMethodException ignored) {
                    c = c.getSuperclass();
                }
            }
        } catch (Throwable ignored) {}
    }

    private void hookDisplayMetrics(ClassLoader cl) throws Throwable {
        try {
            Class<?> d = cl.loadClass("android.view.Display");
            Method getRealMetrics = d.getMethod("getRealMetrics", android.util.DisplayMetrics.class);
            hook(getRealMetrics).intercept(chain -> {
                if (IN_SELF.get().getAndSet(true)) return chain.proceed();
                try {
                    android.util.DisplayMetrics dm = (android.util.DisplayMetrics) chain.getArg(0);
                    if (dm != null) {
                        int[] size = getPhysicalSize();
                        if (size != null) {
                            float factor = calcScale(size[0], size[1]);
                            if (factor > 0f && factor != 1f) {
                                dm.widthPixels = (int) (size[0] * factor);
                                dm.heightPixels = (int) (size[1] * factor);
                                dm.densityDpi = (int) (dm.densityDpi * factor);
                                dm.scaledDensity = dm.densityDpi / 160f;
                                Log.d(TAG, "显示参数已同步缩放: factor=" + factor);
                            }
                        }
                    }
                } finally {
                    IN_SELF.get().set(false);
                }
                return chain.proceed();
            });
        } catch (Throwable ignored) {}
    }

    private void hookMotionEventTransform(ClassLoader cl) throws Throwable {
        try {
            Class<?> me = cl.loadClass("android.view.MotionEvent");
            Method transform = me.getMethod("transform", Matrix.class);
            hook(transform).intercept(chain -> {
                Matrix m = (Matrix) chain.getArg(0);
                if (m != null) {
                    int[] size = getPhysicalSize();
                    if (size != null) {
                        float factor = calcScale(size[0], size[1]);
                        if (factor > 0f && factor != 1f) {
                            Matrix copy = new Matrix(m);
                            copy.postScale(factor, factor);
                            chain.proceed(new Object[]{copy});
                            return null;
                        }
                    }
                }
                return chain.proceed();
            });
        } catch (Throwable ignored) {}
    }

    private void applySurfaceSize(SurfaceHolder holder, int w, int h) {
        int[] target = calcTarget(w, h);
        if (target != null && (target[0] != w || target[1] != h)) {
            try {
                Method m = holder.getClass().getMethod("setFixedSize", int.class, int.class);
                if (!IN_SELF.get().getAndSet(true)) {
                    m.invoke(holder, target[0], target[1]);
                    Log.d(TAG, "SurfaceSize 已应用: (" + target[0] + "x" + target[1] + ")");
                }
                IN_SELF.get().set(false);
            } catch (Throwable ignored) {}
        }
    }

    private int[] calcTarget(int w, int h) {
        int[] nativeSize = getPhysicalSize();
        if (nativeSize == null) {
            Log.w(TAG, "无法获取物理屏幕尺寸");
            return null;
        }
        float aspect = (float) w / h;
        float nativeAspect = (float) nativeSize[0] / nativeSize[1];

        if (Math.abs(aspect - nativeAspect) > 0.05f) {
            if (Math.abs(1f / aspect - nativeAspect) > 0.05f) {
                return null;
            }
            int t = nativeSize[0];
            nativeSize[0] = nativeSize[1];
            nativeSize[1] = t;
        }

        float factor;
        switch (cfg.resolutionMode) {
            case 1: factor = 0.5f; break;
            case 2: factor = 0.75f; break;
            case 3: factor = 1.0f; break;
            default: return null;
        }

        int shortEdge = (int) (Math.min(nativeSize[0], nativeSize[1]) * factor);
        int longEdge = (int) (shortEdge * aspect);
        shortEdge = even(shortEdge);
        longEdge = even(longEdge);
        
        Log.d(TAG, "calcTarget: mode=" + cfg.resolutionMode + ", factor=" + factor + 
               ", result=(" + shortEdge + "x" + longEdge + ")");
        
        return new int[]{shortEdge, longEdge};
    }

    private int even(int n) {
        return (n + 1) & ~1;
    }

    private int[] getPhysicalSize() {
        if (physicalSize != null) return physicalSize;
        try {
            Display d = (Display) Class.forName("android.view.WindowManager")
                    .getMethod("getDefaultDisplay").invoke(null);
            if (Build.VERSION.SDK_INT >= 30) {
                WindowMetrics m = d.getMaximumWindowMetrics();
                physicalSize = new int[]{m.getBounds().width(), m.getBounds().height()};
            } else {
                android.util.DisplayMetrics dm = new android.util.DisplayMetrics();
                d.getRealMetrics(dm);
                physicalSize = new int[]{dm.widthPixels, dm.heightPixels};
            }
            Log.d(TAG, "物理屏幕尺寸: " + physicalSize[0] + "x" + physicalSize[1]);
            return physicalSize;
        } catch (Throwable t) {
            Log.e(TAG, "获取物理屏幕尺寸失败", t);
            return null;
        }
    }

    private float calcScale(int w, int h) {
        int[] nativeSize = getPhysicalSize();
        if (nativeSize == null) return 1f;
        int nativeShort = Math.min(nativeSize[0], nativeSize[1]);
        int targetShort = (int) (nativeShort * getCurrentFactor());
        if (targetShort <= 0) return 1f;
        return (float) targetShort / nativeShort;
    }

    private float getCurrentFactor() {
        switch (cfg.resolutionMode) {
            case 1: return 0.5f;
            case 2: return 0.75f;
            case 3: return 1.0f;
            default: return 1.0f;
        }
    }
}
