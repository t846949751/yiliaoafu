package com.theo.yiliaoafu;

import org.json.JSONObject;

/** 健康数据：血压(SYS/DIA)、血糖(GLU)、体重(WGT)、心率(HRT)。value 存主数值，value2 用于血压舒张压。 */
public class HealthRecord {
    public String id;
    public String memberId;
    public String kind;
    public double value;
    public double value2;
    public long time;
    public String note = "";

    public JSONObject toJson() {
        JSONObject o = new JSONObject();
        try {
            o.put("id", id);
            o.put("memberId", memberId);
            o.put("kind", kind);
            o.put("value", value);
            o.put("value2", value2);
            o.put("time", time);
            o.put("note", note);
        } catch (Exception ignore) {}
        return o;
    }

    public static HealthRecord fromJson(JSONObject o) {
        HealthRecord r = new HealthRecord();
        r.id = o.optString("id");
        r.memberId = o.optString("memberId");
        r.kind = o.optString("kind");
        r.value = o.optDouble("value", 0);
        r.value2 = o.optDouble("value2", 0);
        r.time = o.optLong("time");
        r.note = o.optString("note");
        return r;
    }
}
