package com.minhphuc.weapons.content.zeno;

import net.minecraft.world.BossEvent;

/**
 * Trạng thái Tâm Trạng của Song Vương Zeno, chi phối màu BossBar, hào quang và hành vi thế giới.
 */
public enum ZenoMood {
    HAPPY("Vui Vẻ", "§a", BossEvent.BossBarColor.GREEN, 0xFF38BDF8, 120, 245, 255),
    NEUTRAL("Bình Thường", "§e", BossEvent.BossBarColor.YELLOW, 0xFFFACC15, 255, 225, 110),
    BORED("Chán Nản", "§5", BossEvent.BossBarColor.PURPLE, 0xFFA855F7, 175, 95, 255),
    ANGRY("Nổi Giận", "§c", BossEvent.BossBarColor.RED, 0xFFEF4444, 255, 55, 75);

    public final String label;
    public final String chatColor;
    public final BossEvent.BossBarColor barColor;
    public final int hexColor;
    public final int r;
    public final int g;
    public final int b;

    ZenoMood(String label, String chatColor, BossEvent.BossBarColor barColor, int hexColor, int r, int g, int b) {
        this.label = label;
        this.chatColor = chatColor;
        this.barColor = barColor;
        this.hexColor = hexColor;
        this.r = r;
        this.g = g;
        this.b = b;
    }

    public static ZenoMood fromScore(int score) {
        if (score >= 65) return HAPPY;
        if (score >= 35) return NEUTRAL;
        if (score >= 15) return BORED;
        return ANGRY;
    }
}
