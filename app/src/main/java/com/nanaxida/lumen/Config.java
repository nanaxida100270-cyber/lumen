package com.nanaxida.lumen;

import android.content.SharedPreferences;
import org.json.JSONObject;

public final class Config {
    public static final String GROUP = "config";
    public static final String KEY = "json";

    public boolean enabled = true;
    public String hardware = "SM8750";
    public String socModel = "SM8750";
    public String socManufacturer = "Qualcomm";
    public String board = "sun";
    public boolean spoofBuild = true;
    public boolean spoofProps = true;
    public boolean spoofMap = true;
    public boolean boostRefresh = true;
    public float refreshRate = 120f;
    public boolean boostMemory = true;
    public long totalMemGb = 16;

    public static Config parse(String json) {
        Config c = new Config();
        if (json == null || json.isEmpty()) return c;
        try {
            JSONObject o = new JSONObject(json);
            c.enabled = o.optBoolean("enabled", true);
            c.hardware = o.optString("hardware", c.hardware);
            c.socModel = o.optString("socModel", c.socModel);
            c.socManufacturer = o.optString("socManufacturer", c.socManufacturer);
            c.board = o.optString("board", c.board);
            c.spoofBuild = o.optBoolean("spoofBuild", true);
            c.spoofProps = o.optBoolean("spoofProps", true);
            c.spoofMap = o.optBoolean("spoofMap", true);
            c.boostRefresh = o.optBoolean("boostRefresh", true);
            c.refreshRate = (float) o.optDouble("refreshRate", 120);
            c.boostMemory = o.optBoolean("boostMemory", true);
            c.totalMemGb = o.optLong("totalMemGb", 16);
        } catch (Throwable ignored) {}
        return c;
    }

    public static Config from(SharedPreferences p) {
        return p == null ? new Config() : parse(p.getString(KEY, null));
    }
}
