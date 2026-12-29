package com.soramc.anime.model;

import org.bukkit.boss.BarColor;

public enum BossType {
    BLUELOCK_EGOIST("bluelock_egoist", "&b&lVua Sân Cỏ Egoist", 5000.0, 38.0, 8.0, 1.85, AnimeSetType.BLUELOCK_BM, BarColor.BLUE),
    BUTLER_SHADOW("butler_shadow", "&6&lQuản Gia Bóng Đêm", 5500.0, 40.0, 9.0, 1.85, AnimeSetType.BUTLER_NAM, BarColor.YELLOW),
    CURSED_LORD("cursed_lord", "&5&lChúa Tể Chú Nguyền", 6500.0, 44.0, 11.0, 1.90, AnimeSetType.GOJO, BarColor.PURPLE),
    INFINITY_DEMON("infinity_demon", "&c&lÁc Ma Vô Hạn Thành", 7000.0, 46.0, 12.0, 1.95, AnimeSetType.GOJO_SHINJUKU, BarColor.RED),
    SHINOBI_LORD("shinobi_lord", "&4&lChúa Tể Nhẫn Giả", 7500.0, 48.0, 12.0, 1.95, AnimeSetType.AKATSUKI, BarColor.RED),
    METEOR_TITAN("meteor_titan", "&e&lQuái Vật Thiên Thạch", 8500.0, 54.0, 14.0, 2.00, AnimeSetType.SAITAMA_SERIOUS, BarColor.YELLOW),
    COLOSSAL_TITAN("colossal_titan", "&4&lTitan Tiến Công Khổng Lồ", 10000.0, 60.0, 16.0, 3.50, AnimeSetType.CUSTOM_TITAN, BarColor.RED);

    private final String id;
    private final String displayName;
    private final double defaultBaseHp;
    private final double defaultAttack;
    private final double defaultTrueDmg;
    private final double defaultScale;
    private final AnimeSetType armorSet;
    private final BarColor barColor;

    BossType(String id, String displayName, double defaultBaseHp, double defaultAttack,
             double defaultTrueDmg, double defaultScale, AnimeSetType armorSet, BarColor barColor) {
        this.id = id;
        this.displayName = displayName;
        this.defaultBaseHp = defaultBaseHp;
        this.defaultAttack = defaultAttack;
        this.defaultTrueDmg = defaultTrueDmg;
        this.defaultScale = defaultScale;
        this.armorSet = armorSet;
        this.barColor = barColor;
    }

    public String getId() { return id; }
    public String getDisplayName() { return displayName; }
    public double getDefaultBaseHp() { return defaultBaseHp; }
    public double getDefaultAttack() { return defaultAttack; }
    public double getDefaultTrueDmg() { return defaultTrueDmg; }
    public double getDefaultScale() { return defaultScale; }
    public AnimeSetType getArmorSet() { return armorSet; }
    public BarColor getBarColor() { return barColor; }

    public static BossType fromId(String id) {
        if (id == null) return null;
        for (BossType b : values()) {
            if (b.id.equalsIgnoreCase(id)) return b;
        }
        return null;
    }
}
