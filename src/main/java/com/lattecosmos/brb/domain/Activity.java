package com.lattecosmos.brb.domain;

/** What I can manually say I'm doing. Chinese label for my control page, English for his page. */
public enum Activity {
    CODING("写代码", "Coding", "💻"),
    LEETCODE("刷 LeetCode", "Doing LeetCode", "🧩"),
    STUDY("学习", "Studying", "📚"),
    WORK("上班", "At work", "🛍️"),
    EATING("吃饭", "Eating", "🍜"),
    SLEEP("睡觉", "Sleeping", "😴");

    private final String zhLabel;
    private final String enLabel;
    private final String emoji;

    Activity(String zhLabel, String enLabel, String emoji) {
        this.zhLabel = zhLabel;
        this.enLabel = enLabel;
        this.emoji = emoji;
    }

    public String zhLabel() {
        return zhLabel;
    }

    public String enLabel() {
        return enLabel;
    }

    public String emoji() {
        return emoji;
    }
}
