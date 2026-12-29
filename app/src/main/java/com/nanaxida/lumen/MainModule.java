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
                    return m.getBounds().width() + "×" + m.getBounds().height();
                } else {
                    android.util.DisplayMetrics dm = new android.util.DisplayMetrics();
                    d.getRealMetrics(dm);
                    return dm.widthPixels + "×" + dm.heightPixels;
                }
            } catch (Throwable t) {
                return "未知";
            }
        }
    }
}
