package com.theo.yiliaoafu;

import org.json.JSONObject;

public class ChatMessage {
    public String memberId;
    public boolean fromUser;
    public String text;
    public long time;

    public JSONObject toJson() {
        JSONObject o = new JSONObject();
        try {
            o.put("memberId", memberId);
            o.put("fromUser", fromUser);
            o.put("text", text);
            o.put("time", time);
        } catch (Exception ignore) {}
        return o;
    }

    public static ChatMessage fromJson(JSONObject o) {
        ChatMessage m = new ChatMessage();
        m.memberId = o.optString("memberId");
        m.fromUser = o.optBoolean("fromUser");
        m.text = o.optString("text");
        m.time = o.optLong("time");
        return m;
    }
}
