package com.soramc.anime.model;

import org.bukkit.Material;

public enum MaterialType {
    SHARD("shard", Material.AMETHYST_SHARD, 78301, "&d&lMảnh Linh Lực", "Rơi khi tiêu diệt quái vật thường", "Dùng ghép & đổi đồ tại NPC Dân Làng"),
    CRYSTAL("crystal", Material.ECHO_SHARD, 78302, "&b&lTinh Thạch Chú Thuật", "Ghép từ 16 Mảnh Linh Lực hoặc săn Boss", "Đổi giáp cày chay, Kunai & vật phẩm"),
    EMBLEM("emblem", Material.NETHER_STAR, 78303, "&6&lHuy Hiệu Anime", "Rơi khi tham gia hạ 7 Raid Boss", "Đổi giáp hiếm & vũ khí đặc biệt");

    private final String id;
    private final Material material;
    private final int customModelData;
    private final String displayName;
    private final String sourceLine;
    private final String usageLine;

    MaterialType(String id, Material material, int customModelData, String displayName, String sourceLine, String usageLine) {
        this.id = id;
        this.material = material;
        this.customModelData = customModelData;
        this.displayName = displayName;
        this.sourceLine = sourceLine;
        this.usageLine = usageLine;
    }

    public String getId() { return id; }
    public Material getMaterial() { return material; }
    public int getCustomModelData() { return customModelData; }
    public String getDisplayName() { return displayName; }
    public String getSourceLine() { return sourceLine; }
    public String getUsageLine() { return usageLine; }

    public static MaterialType fromId(String id) {
        if (id == null) return null;
        for (MaterialType t : values()) {
            if (t.id.equalsIgnoreCase(id)) return t;
        }
        return null;
    }
}
