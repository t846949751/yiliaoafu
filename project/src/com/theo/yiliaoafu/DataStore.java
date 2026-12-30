package com.theo.yiliaoafu;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** 本地存储：全部数据放 SharedPreferences（JSON 字符串），不联网。 */
public final class DataStore {
    private static final String SP = "yiliaoafu_data";
    private static final String K_MEMBERS = "members";
    private static final String K_CURRENT = "current_member";
    private static final String K_RECORDS = "interpret_records";
    private static final String K_CHATS = "chat_messages";
    private static final String K_HEALTH = "health_records";
    private static final String K_REMINDERS = "reminders";
    private static final String K_CHECKLIST = "checklist";
    private static final String K_API_KEY = "gemini_api_key";
    private static final String K_MODEL = "gemini_model";

    private static DataStore inst;
    private final SharedPreferences sp;

    private DataStore(Context c) {
        sp = c.getApplicationContext().getSharedPreferences(SP, Context.MODE_PRIVATE);
    }

    public static synchronized DataStore get(Context c) {
        if (inst == null) inst = new DataStore(c);
        return inst;
    }

    public static String newId() {
        return UUID.randomUUID().toString();
    }

    // ---------- 成员 ----------
    public List<Member> members() {
        List<Member> list = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(sp.getString(K_MEMBERS, "[]"));
            for (int i = 0; i < arr.length(); i++) list.add(Member.fromJson(arr.getJSONObject(i)));
        } catch (Exception ignore) {}
        if (list.isEmpty()) {
            Member me = new Member();
            me.id = newId();
            me.name = "我";
            me.relation = "本人";
            list.add(me);
            saveMembers(list);
            sp.edit().putString(K_CURRENT, me.id).apply();
        }
        return list;
    }

    public void saveMembers(List<Member> list) {
        JSONArray arr = new JSONArray();
        for (Member m : list) arr.put(m.toJson());
        sp.edit().putString(K_MEMBERS, arr.toString()).apply();
    }

    public String currentMemberId() {
        List<Member> list = members();
        String id = sp.getString(K_CURRENT, "");
        for (Member m : list) if (m.id.equals(id)) return id;
        String first = list.get(0).id;
        sp.edit().putString(K_CURRENT, first).apply();
        return first;
    }

    public Member currentMember() {
        String id = currentMemberId();
        for (Member m : members()) if (m.id.equals(id)) return m;
        return members().get(0);
    }

    public void setCurrentMember(String id) {
        sp.edit().putString(K_CURRENT, id).apply();
    }

    public Member findMember(String id) {
        for (Member m : members()) if (m.id.equals(id)) return m;
        return null;
    }

    public void addMember(Member m) {
        List<Member> list = members();
        if (m.id == null) m.id = newId();
        list.add(m);
        saveMembers(list);
    }

    public void updateMember(Member m) {
        List<Member> list = members();
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).id.equals(m.id)) { list.set(i, m); break; }
        }
        saveMembers(list);
    }

    public void deleteMember(String id) {
        List<Member> list = members();
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).id.equals(id)) { list.remove(i); break; }
        }
        if (list.isEmpty()) {
            Member me = new Member();
            me.id = newId();
            me.name = "我";
            me.relation = "本人";
            list.add(me);
            sp.edit().putString(K_CURRENT, me.id).apply();
        }
        saveMembers(list);
        // 清理该成员关联数据
        List<InterpretRecord> rs = records();
        for (int i = rs.size() - 1; i >= 0; i--) if (id.equals(rs.get(i).memberId)) rs.remove(i);
        saveRecords(rs);
        List<ChatMessage> cs = chats();
        for (int i = cs.size() - 1; i >= 0; i--) if (id.equals(cs.get(i).memberId)) cs.remove(i);
        saveChats(cs);
        List<HealthRecord> hs = health();
        for (int i = hs.size() - 1; i >= 0; i--) if (id.equals(hs.get(i).memberId)) hs.remove(i);
        saveHealth(hs);
        if (id.equals(sp.getString(K_CURRENT, ""))) sp.edit().putString(K_CURRENT, list.get(0).id).apply();
    }

    // ---------- 图片解读记录 ----------
    public List<InterpretRecord> records() {
        List<InterpretRecord> list = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(sp.getString(K_RECORDS, "[]"));
            for (int i = 0; i < arr.length(); i++) list.add(InterpretRecord.fromJson(arr.getJSONObject(i)));
        } catch (Exception ignore) {}
        return list;
    }

    public void saveRecords(List<InterpretRecord> list) {
        JSONArray arr = new JSONArray();
        for (InterpretRecord r : list) arr.put(r.toJson());
        sp.edit().putString(K_RECORDS, arr.toString()).apply();
    }

    public List<InterpretRecord> recordsFor(String memberId) {
        List<InterpretRecord> out = new ArrayList<>();
        for (InterpretRecord r : records()) if (memberId.equals(r.memberId)) out.add(r);
        return out;
    }

    public void addRecord(InterpretRecord r) {
        List<InterpretRecord> list = records();
        list.add(0, r);
        saveRecords(list);
    }

    public void deleteRecord(String id) {
        List<InterpretRecord> list = records();
        for (int i = list.size() - 1; i >= 0; i--) if (id.equals(list.get(i).id)) list.remove(i);
        saveRecords(list);
    }

    // ---------- 聊天 ----------
    public List<ChatMessage> chats() {
        List<ChatMessage> list = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(sp.getString(K_CHATS, "[]"));
            for (int i = 0; i < arr.length(); i++) list.add(ChatMessage.fromJson(arr.getJSONObject(i)));
        } catch (Exception ignore) {}
        return list;
    }

    public void saveChats(List<ChatMessage> list) {
        JSONArray arr = new JSONArray();
        for (ChatMessage m : list) arr.put(m.toJson());
        sp.edit().putString(K_CHATS, arr.toString()).apply();
    }

    public List<ChatMessage> chatsFor(String memberId) {
        List<ChatMessage> out = new ArrayList<>();
        for (ChatMessage m : chats()) if (memberId.equals(m.memberId)) out.add(m);
        return out;
    }

    public void addChat(ChatMessage m) {
        List<ChatMessage> list = chats();
        list.add(m);
        saveChats(list);
    }

    public void clearChats(String memberId) {
        List<ChatMessage> cs = chats();
        for (int i = cs.size() - 1; i >= 0; i--) if (memberId.equals(cs.get(i).memberId)) cs.remove(i);
        saveChats(cs);
    }

    // ---------- 健康数据 ----------
    public List<HealthRecord> health() {
        List<HealthRecord> list = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(sp.getString(K_HEALTH, "[]"));
            for (int i = 0; i < arr.length(); i++) list.add(HealthRecord.fromJson(arr.getJSONObject(i)));
        } catch (Exception ignore) {}
        return list;
    }

    public void saveHealth(List<HealthRecord> list) {
        JSONArray arr = new JSONArray();
        for (HealthRecord r : list) arr.put(r.toJson());
        sp.edit().putString(K_HEALTH, arr.toString()).apply();
    }

    public List<HealthRecord> healthFor(String memberId, String kind) {
        List<HealthRecord> out = new ArrayList<>();
        for (HealthRecord r : health()) {
            if (memberId.equals(r.memberId) && (kind == null || kind.equals(r.kind))) out.add(r);
        }
        out.sort((a, b) -> Long.compare(b.time, a.time));
        return out;
    }

    public void addHealth(HealthRecord r) {
        List<HealthRecord> list = health();
        list.add(r);
        saveHealth(list);
    }

    public void deleteHealth(String id) {
        List<HealthRecord> list = health();
        for (int i = list.size() - 1; i >= 0; i--) if (id.equals(list.get(i).id)) list.remove(i);
        saveHealth(list);
    }

    // ---------- 提醒 ----------
    public List<Reminder> reminders() {
        List<Reminder> list = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(sp.getString(K_REMINDERS, "[]"));
            for (int i = 0; i < arr.length(); i++) list.add(Reminder.fromJson(arr.getJSONObject(i)));
        } catch (Exception ignore) {}
        list.sort((a, b) -> Long.compare(a.time, b.time));
        return list;
    }

    public void saveReminders(List<Reminder> list) {
        JSONArray arr = new JSONArray();
        for (Reminder r : list) arr.put(r.toJson());
        sp.edit().putString(K_REMINDERS, arr.toString()).apply();
    }

    public void addReminder(Reminder r) {
        List<Reminder> list = reminders();
        list.add(r);
        saveReminders(list);
    }

    public void deleteReminder(String id) {
        List<Reminder> list = reminders();
        for (int i = list.size() - 1; i >= 0; i--) if (id.equals(list.get(i).id)) list.remove(i);
        saveReminders(list);
    }

    public Reminder findReminder(String id) {
        for (Reminder r : reminders()) if (id.equals(r.id)) return r;
        return null;
    }

    // ---------- 陪诊清单 ----------
    public List<ChecklistItem> checklist() {
        List<ChecklistItem> list = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(sp.getString(K_CHECKLIST, "[]"));
            for (int i = 0; i < arr.length(); i++) list.add(ChecklistItem.fromJson(arr.getJSONObject(i)));
        } catch (Exception ignore) {}
        if (list.isEmpty() && !sp.getBoolean("checklist_inited", false)) {
            String[] defaults = {"身份证 / 医保卡", "既往病历与检查报告", "正在服用的药物清单", "空腹项目请勿进食", "预约挂号信息截图", "家人联系方式"};
            for (String s : defaults) {
                ChecklistItem it = new ChecklistItem();
                it.id = newId();
                it.text = s;
                it.done = false;
                list.add(it);
            }
            saveChecklist(list);
            sp.edit().putBoolean("checklist_inited", true).apply();
        }
        return list;
    }

    public void saveChecklist(List<ChecklistItem> list) {
        JSONArray arr = new JSONArray();
        for (ChecklistItem c : list) arr.put(c.toJson());
        sp.edit().putString(K_CHECKLIST, arr.toString()).apply();
    }

    // ---------- API Key / 模型 ----------
    public String apiKey() {
        return sp.getString(K_API_KEY, "");
    }

    public void setApiKey(String key) {
        sp.edit().putString(K_API_KEY, key == null ? "" : key.trim()).apply();
    }

    public String model() {
        return sp.getString(K_MODEL, AiClient.MODEL_PRIMARY);
    }

    public void setModel(String model) {
        sp.edit().putString(K_MODEL, model).apply();
    }
}
