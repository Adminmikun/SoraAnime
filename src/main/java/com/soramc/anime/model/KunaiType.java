package com.soramc.anime.model;

public enum KunaiType {
    THUONG("kunai_thuong", "&f&lKunai Thường", 78211, 14.0, 6, 12000.0, "Phóng nhanh liên tục, hồi chiêu cực ngắn"),
    BUA_NO("kunai_bua_no", "&c&lKunai Bùa Nổ", 78212, 16.0, 20, 45000.0, "Găm vào mục tiêu, nháy đỏ 1s rồi nổ dây chuyền"),
    PHI_LOI_THAN("kunai_phi_loi_than", "&e&lKunai Phi Lôi Thần", 78213, 20.0, 24, 60000.0, "Phóng tới đâu dịch chuyển tức thời kèm sét vàng"),
    KHOI_MU("kunai_khoi_mu", "&5&lKunai Khói Mù", 78214, 10.0, 24, 28000.0, "Bung màn khói dày che mắt địch + tàng hình ngắn"),
    LOI_DON("kunai_loi_don", "&b&lKunai Lôi Độn", 78215, 22.0, 22, 52000.0, "Giật sét gấp khúc xuyên 3 mục tiêu đứng gần"),
    BANG_TUYET("kunai_bang_tuyet", "&3&lKunai Băng Giá", 78216, 18.0, 22, 40000.0, "Tạo tinh thể băng đóng cứng & làm chậm nặng"),
    HOA_DON("kunai_hoa_don", "&6&lKunai Hỏa Độn", 78217, 20.0, 22, 44000.0, "Bung vòng lửa tròn đồng tâm thiêu đốt diện rộng"),
    DOC_TO("kunai_doc_to", "&a&lKunai Độc Dược", 78218, 14.0, 20, 38000.0, "Vỡ lọ khí độc xanh lục gây Độc & Héo Mòn"),
    HUYET_NGUYET("kunai_huyet_nguyet", "&4&lKunai Huyết Nguyệt", 78219, 24.0, 24, 65000.0, "Trảm xuyên giáp đỏ rực & hút máu cho người ném"),
    LUONG_TU("kunai_luong_tu", "&d&lKunai Trọng Lực", 78220, 18.0, 26, 58000.0, "Xoáy tím kéo toàn bộ kẻ địch tụ vào giữa");

    private final String id;
    private final String displayName;
    private final int customModelData;
    private final double damage;
    private final int cooldownTicks;
    private final double defaultVaultPrice;
    private final String description;

    KunaiType(String id, String displayName, int customModelData, double damage, int cooldownTicks,
              double defaultVaultPrice, String description) {
        this.id = id;
        this.displayName = displayName;
        this.customModelData = customModelData;
        this.damage = damage;
        this.cooldownTicks = cooldownTicks;
        this.defaultVaultPrice = defaultVaultPrice;
        this.description = description;
    }

    public String getId() { return id; }
    public String getDisplayName() { return displayName; }
    public int getCustomModelData() { return customModelData; }
    public double getDamage() { return damage; }
    public int getCooldownTicks() { return cooldownTicks; }
    public double getDefaultVaultPrice() { return defaultVaultPrice; }
    public String getDescription() { return description; }

    public static KunaiType fromId(String id) {
        if (id == null) return null;
        for (KunaiType t : values()) {
            if (t.id.equalsIgnoreCase(id)) return t;
        }
        return null;
    }
}
