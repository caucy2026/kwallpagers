package com.kemi.dualwallpaper;

/** Shared, stable theme IDs for the UI and the separately packaged renderer. */
public final class ThemeCatalog {
    private ThemeCatalog() {}
    public static final int DEFAULT_THEME = 3;
    public static final int VIDEO_THEME = 31;
    public static boolean isVideo(int theme) { return theme == 31 || theme == 32 || theme == 33; }
    public static final String[] TITLES = {
        "芯片地平线", "神经流动", "两种智慧", "NPU 地球", "云山金阙",
        "城市晨光", "量子脉冲", "黑金星河", "机械核心", "留白秩序", "深海生境",
        "海贼王 · 逐梦航路", "火影忍者 · 羁绊", "鬼灭之刃 · 花与水",
        "黑神话 · 云起齐天", "魔兽世界 · 双阵营", "英雄联盟 · 风与火",
        "我的世界 · 方块奇境", "原神 · 雷与风",
        "轩辕剑 · 天之痕", "仙剑奇侠传 · 初缘",
        "南宫婉", "紫灵、文思月、范静梅、卓如婷",
        "仙逆·李慕婉", "斗破苍穹·美杜莎与萧薰儿", "牧神记·灵毓秀", "斩神·红缨", "沧元图·柳七月", "吞噬星空·徐欣", "南宫婉、紫灵、元瑶、妍丽", "暖光人像 · 动态壁纸", "银饰人像 · 动态壁纸", "海蓝人像 · 动态壁纸"
    };
    public static final String[] STORIES = {
        "从硅基秩序，走向智能远方", "让人与 AI 的灵感彼此抵达",
        "理性与创造，共享同一个世界", "本地智能，连接全球视野",
        "东方意境，在双屏之间舒展", "把城市的光，带进每一次开启",
        "速度、能量与未来感同时发生", "克制的黑，点亮从容的金",
        "精密结构，回应工匠精神", "少即是多，让内容成为主角",
        "科技与自然，在深海重新相遇",
        "路飞与索隆，奔赴各自的远方", "鸣人与佐助，日光与月色相望",
        "炭治郎与祢豆子，水光映紫藤", "齐天踏云，神龙听松",
        "联盟与部落，共望艾泽拉斯", "亚索御风，金克丝点亮霓虹",
        "地表晨光，地下水晶星河", "稻妻雷光，蒙德长风",
        "天之痕三人行，水墨与上古神器", "余杭少年行，仙灵岛春日初逢",
        "南宫婉独映晴阶，窗前一缕暖光", "紫灵、文思月、范静梅、卓如婷，星海相逢",
        "李慕婉，药圃晨光与案前丹书", "美杜莎与萧薰儿，蛇族王庭与学院", "灵毓秀，工坊与延康街巷", "红缨，城市日常与守夜人风景", "柳七月，学院练习与人间烟火", "徐欣，平海公司与星际旅途", "上屏南宫婉与紫灵，下屏元瑶与妍丽", "暖光中的人像，无声循环", "银饰与柔光，双屏无声循环", "暖棕室内人像，双屏无声循环"
    };
    public static final int THEME_COUNT = TITLES.length;

    public static int normalize(int theme) {
        return theme >= 1 && theme <= THEME_COUNT ? theme : DEFAULT_THEME;
    }
}
