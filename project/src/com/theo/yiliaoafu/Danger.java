package com.theo.yiliaoafu;

/** 危险症状关键词识别：命中时提示立即就医或拨打 120。 */
public final class Danger {
    private Danger() {}

    private static final String[] KEYWORDS = {
            "胸痛", "胸口剧痛", "胸闷气短", "呼吸困难", "喘不上气", "窒息",
            "昏迷", "晕厥", "意识不清", "叫不醒", "抽搐", "惊厥",
            "大出血", "吐血", "咯血", "便血不止", "血尿",
            "剧烈头痛", "爆炸样头痛", "口角歪斜", "口眼歪斜", "半身不遂", "偏瘫", "言语不清", "说话不清", "中风",
            "抽搐不止", "高烧不退", "持续高热", "40度", "40℃",
            "误服", "中毒", "自杀", "轻生", "不想活", "农药",
            "心悸晕倒", "血压极高", "过敏性休克", "喉头水肿", "严重过敏",
            "腹痛剧烈", "腹部剧痛", "车祸", "大出血"
    };

    public static boolean isDangerous(String text) {
        if (text == null) return false;
        for (String k : KEYWORDS) {
            if (text.contains(k)) return true;
        }
        return false;
    }

    public static String warningText() {
        return "⚠ 您描述的情况可能属于危急症状，请立即前往最近医院急诊或拨打 120 急救电话，不要等待线上回复。";
    }
}
