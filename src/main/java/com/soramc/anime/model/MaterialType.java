package com.soramc.anime.model;

import org.bukkit.Material;

public enum MaterialType {

    SHARD(
            "shard",
            "&b&lMảnh Linh Lực",
            Material.AMETHYST_SHARD,
            78101,
            "Rơi từ quái thường trong thời gian sự kiện",
            "Dùng đổi giáp hóa trang hoặc ghép Tinh Thạch tại /soraanime"
    ),
    CRYSTAL(
            "crystal",
            "&d&lTinh Thạch Chú Thuật",
            Material.ECHO_SHARD,
            78102,
            "Rơi từ Trùm sự kiện hoặc ghép từ 16 Mảnh Linh Lực",
            "Dùng đổi các mảnh giáp hiếm tại /soraanime"
    ),
    EMBLEM(
            "emblem",
            "&6&lLệnh Bài Diệt Quỷ",
            Material.NETHER_STAR,
            78103,
            "Phần thưởng hạng đầu sát thương & kết liễu Trùm sự kiện",
            "Dùng đổi Áo, Quần và mở khóa 16 Danh Hiệu tại /soraanime"
    );

    private final String id;
    private final String displayName;
    private final Material material;
    private final int customModelData;
    private final String sourceLine;
    private final String usageLine;

    MaterialType(String id, String displayName, Material material, int customModelData, String sourceLine, String usageLine) {
        this.id = id;
        this.displayName = displayName;
        this.material = material;
        this.customModelData = customModelData;
        this.sourceLine = sourceLine;
        this.usageLine = usageLine;
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public Material getMaterial() {
        return material;
    }

    public int getCustomModelData() {
        return customModelData;
    }

    public String getSourceLine() {
        return sourceLine;
    }

    public String getUsageLine() {
        return usageLine;
    }

    public static MaterialType fromId(String id) {
        if (id == null) {
            return null;
        }
        for (MaterialType type : values()) {
            if (type.id.equalsIgnoreCase(id)) {
                return type;
            }
        }
        return null;
    }
}
