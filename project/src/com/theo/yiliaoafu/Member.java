package com.theo.yiliaoafu;

import org.json.JSONObject;

public class Member {
    public String id;
    public String name = "";
    public String relation = "";
    public String birthYear = "";
    public String bloodType = "";
    public String allergy = "";
    public String chronic = "";
    public String meds = "";
    public String note = "";

    public JSONObject toJson() {
        JSONObject o = new JSONObject();
        try {
            o.put("id", id);
            o.put("name", name);
            o.put("relation", relation);
            o.put("birthYear", birthYear);
            o.put("bloodType", bloodType);
            o.put("allergy", allergy);
            o.put("chronic", chronic);
            o.put("meds", meds);
            o.put("note", note);
        } catch (Exception ignore) {}
        return o;
    }

    public static Member fromJson(JSONObject o) {
        Member m = new Member();
        m.id = o.optString("id");
        m.name = o.optString("name");
        m.relation = o.optString("relation");
        m.birthYear = o.optString("birthYear");
        m.bloodType = o.optString("bloodType");
        m.allergy = o.optString("allergy");
        m.chronic = o.optString("chronic");
        m.meds = o.optString("meds");
        m.note = o.optString("note");
        return m;
    }

    public String summary() {
        StringBuilder sb = new StringBuilder();
        sb.append("姓名：").append(name.isEmpty() ? "未填" : name);
        if (!relation.isEmpty()) sb.append("；关系：").append(relation);
        if (!birthYear.isEmpty()) sb.append("；出生年：").append(birthYear);
        if (!bloodType.isEmpty()) sb.append("；血型：").append(bloodType);
        if (!allergy.isEmpty()) sb.append("；过敏史：").append(allergy);
        if (!chronic.isEmpty()) sb.append("；慢性病：").append(chronic);
        if (!meds.isEmpty()) sb.append("；长期用药：").append(meds);
        if (!note.isEmpty()) sb.append("；备注：").append(note);
        return sb.toString();
    }

    public String displayName() {
        if (name.isEmpty()) return "未命名成员";
        if (relation.isEmpty() || relation.equals("本人")) return name;
        return name + "（" + relation + "）";
    }
}
