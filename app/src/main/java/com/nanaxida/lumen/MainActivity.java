package com.nanaxida.lumen;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Display;
import android.view.View;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.widget.Toast;

import org.json.JSONObject;

public class MainActivity extends Activity {

    private WebView web;
    private final Handler ui = new Handler(Looper.getMainLooper());

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Prefs.init(this);

        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().setNavigationBarColor(Color.TRANSPARENT);
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);

        web = new WebView(this);
        web.setBackgroundColor(Color.TRANSPARENT);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        web.addJavascriptInterface(new Bridge(), "Lumen");
        setContentView(web);
        web.loadUrl("file:///android_asset/index.html");
    }

    @Override
    protected void onDestroy() {
        if (web != null) web.destroy();
        super.onDestroy();
    }

    public final class Bridge {
        @JavascriptInterface
        public String load() { return Prefs.read(MainActivity.this); }

        @JavascriptInterface
        public void save(String json) { Prefs.write(MainActivity.this, json); }

        @JavascriptInterface
        public String device() {
            try {
                JSONObject o = new JSONObject();
                o.put("model", Build.MODEL);
                o.put("brand", Build.BRAND);
                o.put("hardware", Build.HARDWARE);
                o.put("android", Build.VERSION.RELEASE);
                o.put("soc", Build.SOC_MODEL);
                o.put("socManufacturer", Build.SOC_MANUFACTURER);
                o.put("connected", Prefs.connected());
                o.put("gameInstalled", installed("com.epicgames.fortnite"));
                o.put("screenNative", getNativeResolution());
                return o.toString();
            } catch (Throwable t) {
                return "{}";
            }
        }

        @JavascriptInterface
        public void toast(String msg) {
            ui.post(() -> Toast.makeText(MainActivity.this, msg, Toast.LENGTH_SHORT).show());
        }

        private boolean installed(String pkg) {
            try { getPackageManager().getPackageInfo(pkg, 0); return true; }
            catch (Throwable t) { return false; }
        }

        private String getNativeResolution() {
            try {
                Display d = (Display) Class.forName("android.view.WindowManager")
                        .getMethod("getDefaultDisplay").invoke(null);
                if (Build.VERSION.SDK_INT >= 30) {
                    android.view.WindowMetrics m = d.getMaximumWindowMetrics();
检查完了，**你仓库里的文件还是老版本**，没有我给你的新代码。

| 文件 | 现状 | 缺少 |
|------|------|------|
| `Config.java` | ❌ 旧版本 | `lockSurface`、`resolutionMode`、`syncDisplayMetrics`、`scaleTouchCoords`、`copyFrom()` 方法 |
| `MainModule.java` | ❌ 旧版本 | 整个分辨率锁定模块（`hookSurfaceView`、`calcTarget`、`getPhysicalSize` 等）、`hookDisplayMetrics`、`hookMotionEventTransform` |
| `MainActivity.java` | ⚠️ 缺少 | `getNativeResolution()` 方法来显示真实分辨率 |
| `index.html` | ❌ 旧版本 | 完全是老界面，没有「分辨率档位」4 个按钮、3 个新开关 |

---

## 现在你需要做什么

**按这个顺序，在 GitHub 网页上编辑这 4 个文件**：

### 步骤 1：编辑 Config.java
1. 打开 GitHub → `nanaxida100270-cyber/lumen` → 点 `app/src/main/java/com/nanaxida/lumen/Config.java`
2. 点右上角 ✏️ **编辑**
3. **全选所有内容**（Ctrl+A）→ 删除
4. 粘贴下面这段（我已经给过了，就在前面那条消息里的 🔹1）：

```java
package com.nanaxida.lumen;

import android.os.Build;

public class Config {
    static final String GROUP = "config";
    static final String KEY = "json";

    public boolean enabled;
    public String target;
    public String hardware;
    public String socModel;
    public String socManufacturer;
    public String board;
    public boolean spoofBuild;
    public boolean spoofProps;
    public boolean spoofMap;
    public boolean boostRefresh;
    public boolean boostMemory;
    public float refreshRate;
    public int totalMemGb;
    public boolean lockSurface;
    public int resolutionMode;
    public boolean syncDisplayMetrics;
    public boolean scaleTouchCoords;

    public static Config from(String json) {
        try {
            if (json == null) return new Config();
            Config c = new Config();
            org.json.JSONObject o = new org.json.JSONObject(json);
            c.enabled = o.optBoolean("enabled", true);
            c.target = o.optString("target", "SM8750");
            c.hardware = o.optString("hardware", "qcom");
            c.socModel = o.optString("socModel", "SM8750");
            c.socManufacturer = o.optString("socManufacturer", "Qualcomm");
            c.board = o.optString("board", "qcom");
            c.spoofBuild = o.optBoolean("spoofBuild", true);
            c.spoofProps = o.optBoolean("spoofProps", true);
            c.spoofMap = o.optBoolean("spoofMap", true);
            c.boostRefresh = o.optBoolean("boostRefresh", true);
            c.boostMemory = o.optBoolean("boostMemory", false);
            c.refreshRate = (float) o.optDouble("refreshRate", 120.0);
            c.totalMemGb = o.optInt("totalMemGb", 16);
            c.lockSurface = o.optBoolean("lockSurface", false);
            c.resolutionMode = o.optInt("resolutionMode", 0);
            c.syncDisplayMetrics = o.optBoolean("syncDisplayMetrics", false);
            c.scaleTouchCoords = o.optBoolean("scaleTouchCoords", false);
            return c;
        } catch (Throwable t) {
            return new Config();
        }
    }

    public String toJson() {
        org.json.JSONObject o = new org.json.JSONObject();
        try {
            o.put("enabled", enabled);
            o.put("target", target);
            o.put("hardware", hardware);
            o.put("socModel", socModel);
            o.put("socManufacturer", socManufacturer);
            o.put("board", board);
            o.put("spoofBuild", spoofBuild);
            o.put("spoofProps", spoofProps);
            o.put("spoofMap", spoofMap);
            o.put("boostRefresh", boostRefresh);
            o.put("boostMemory", boostMemory);
            o.put("refreshRate", refreshRate);
            o.put("totalMemGb", totalMemGb);
            o.put("lockSurface", lockSurface);
            o.put("resolutionMode", resolutionMode);
            o.put("syncDisplayMetrics", syncDisplayMetrics);
            o.put("scaleTouchCoords", scaleTouchCoords);
            return o.toString();
        } catch (Throwable t) {
            return "";
        }
    }

    public Config() {
        enabled = true;
        target = "SM8750";
        hardware = "qcom";
        socModel = "SM8750";
        socManufacturer = "Qualcomm";
        board = "qcom";
        spoofBuild = true;
        spoofProps = true;
        spoofMap = true;
        boostRefresh = true;
        boostMemory = false;
        refreshRate = 120f;
        totalMemGb = 16;
        lockSurface = false;
        resolutionMode = 0;
        syncDisplayMetrics = false;
        scaleTouchCoords = false;
    }

    public void copyFrom(Config src) {
        if (src == null) return;
        enabled = src.enabled;
        target = src.target;
        hardware = src.hardware;
        socModel = src.socModel;
        socManufacturer = src.socManufacturer;
        board = src.board;
        spoofBuild = src.spoofBuild;
        spoofProps = src.spoofProps;
        spoofMap = src.spoofMap;
        boostRefresh = src.boostRefresh;
        boostMemory = src.boostMemory;
        refreshRate = src.refreshRate;
        totalMemGb = src.totalMemGb;
        lockSurface = src.lockSurface;
        resolutionMode = src.resolutionMode;
        syncDisplayMetrics = src.syncDisplayMetrics;
        scaleTouchCoords = src.scaleTouchCoords;
    }
}
