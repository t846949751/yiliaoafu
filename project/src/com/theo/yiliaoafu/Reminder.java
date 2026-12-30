package com.theo.yiliaoafu;

import org.json.JSONObject;

public class Reminder {
    public String id;
    public String title = "";
    public String type = "吃药";
    public long time; // 毫秒时间戳
    public String note = "";
    public boolean enabled = true;

    public JSONObject toJson() {
        JSONObject o = new JSONObject();
        try {
            o.put("id", id);
            o.put("title", title);
            o.put("type", type);
            o.put("time", time);
            o.put("note", note);
            o.put("enabled", enabled);
        } catch (Exception ignore) {}
        return o;
    }

    public static Reminder fromJson(JSONObject o) {
        Reminder r = new Reminder();
        r.id = o.optString("id");
        r.title = o.optString("title");
        r.type = o.optString("type", "吃药");
        r.time = o.optLong("time");
        r.note = o.optString("note");
        r.enabled = o.optBoolean("enabled", true);
        return r;
    }
}
