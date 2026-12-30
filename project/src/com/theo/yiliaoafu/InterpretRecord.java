package com.theo.yiliaoafu;

import org.json.JSONObject;

/** 图片解读记录。图片保存在应用私有文件目录，JSON 里存路径。 */
public class InterpretRecord {
    public String id;
    public String memberId;
    public String type = "";
    public String imagePath = "";
    public String result = "";
    public long time;
    public String modelUsed = "";

    public JSONObject toJson() {
        JSONObject o = new JSONObject();
        try {
            o.put("id", id);
            o.put("memberId", memberId);
            o.put("type", type);
            o.put("imagePath", imagePath);
            o.put("result", result);
            o.put("time", time);
            o.put("modelUsed", modelUsed);
        } catch (Exception ignore) {}
        return o;
    }

    public static InterpretRecord fromJson(JSONObject o) {
        InterpretRecord r = new InterpretRecord();
        r.id = o.optString("id");
        r.memberId = o.optString("memberId");
        r.type = o.optString("type");
        r.imagePath = o.optString("imagePath");
        r.result = o.optString("result");
        r.time = o.optLong("time");
        r.modelUsed = o.optString("modelUsed");
        return r;
    }
}
