package com.theo.yiliaoafu;

import org.json.JSONObject;

public class ChecklistItem {
    public String id;
    public String text = "";
    public boolean done;

    public JSONObject toJson() {
        JSONObject o = new JSONObject();
        try {
            o.put("id", id);
            o.put("text", text);
            o.put("done", done);
        } catch (Exception ignore) {}
        return o;
    }

    public static ChecklistItem fromJson(JSONObject o) {
        ChecklistItem c = new ChecklistItem();
        c.id = o.optString("id");
        c.text = o.optString("text");
        c.done = o.optBoolean("done");
        return c;
    }
}
