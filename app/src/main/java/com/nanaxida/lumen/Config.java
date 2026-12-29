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
            
            // 值范围验证
            c.refreshRate = Math.max(60f, Math.min(240f, c.refreshRate));
            c.totalMemGb = Math.max(2, Math.min(24, c.totalMemGb));
            if (c.resolutionMode < 0 || c.resolutionMode > 3) c.resolutionMode = 0;
            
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
