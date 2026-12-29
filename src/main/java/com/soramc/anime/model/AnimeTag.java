package com.soramc.anime.model;

public enum AnimeTag {

    LUC_NHAN("luc_nhan", "LỤC NHÃN", "&b&l", 120, false),
    VO_HA_HAN("vo_ha_han", "VÔ HẠ HẠN", "&f&l", 121, false),
    HU_THUC_TU("hu_thuc_tu", "HƯ THỨC TỬ", "&d&l", 122, false),
    CHU_THUAT_SU("chu_thuat_su", "CHÚ THUẬT SƯ", "&9&l", 123, false),
    VO_HAN_THANH("vo_han_thanh", "VÔ HẠN THÀNH", "&c&l", 124, true),
    TRU_COT("tru_cot", "TRỤ CỘT", "&6&l", 125, false),
    DIET_QUY_NHAN("diet_quy_nhan", "DIỆT QUỶ NHÂN", "&c&l", 126, false),
    HOI_THO_MAT_TROI("hoi_tho_mat_troi", "HƠI THỞ MẶT TRỜI", "&e&l", 127, true),
    MOT_DAM("mot_dam", "MỘT ĐẤM", "&e&l", 128, false),
    ANH_HUNG_CAP_S("anh_hung_cap_s", "ANH HÙNG CẤP S", "&6&l", 129, false),
    BAN_NGA_XANH("ban_nga_xanh", "BẢN NGÃ XANH", "&b&l", 130, false),
    VUA_PHA_LUOI("vua_pha_luoi", "VUA PHÁ LƯỚI", "&9&l", 131, false),
    HAU_GAI_HOANG_GIA("hau_gai_hoang_gia", "HẦU GÁI HOÀNG GIA", "&d&l", 132, false),
    QUAN_GIA_TOI_THUONG("quan_gia_toi_thuong", "QUẢN GIA TỐI THƯỢNG", "&6&l", 133, false),
    KHAC_TINH_CHU_NGUYEN("khac_tinh_chu_nguyen", "KHẮC TINH CHÚ NGUYỀN", "&5&l", 134, true),
    HUYEN_THOAI_ANIME("huyen_thoai_anime", "HUYỀN THOẠI ANIME", "&d&l", 135, true);

    private final String id;
    private final String label;
    private final String color;
    private final int slotOrder;
    private final boolean rare;

    AnimeTag(String id, String label, String color, int slotOrder, boolean rare) {
        this.id = id;
        this.label = label;
        this.color = color;
        this.slotOrder = slotOrder;
        this.rare = rare;
    }

    public String getId() {
        return id;
    }

    public String getLabel() {
        return label;
    }

    public String getColor() {
        return color;
    }

    public int getSlotOrder() {
        return slotOrder;
    }

    public boolean isRare() {
        return rare;
    }

    public String getPermission() {
        return "deluxetags.tag." + id;
    }

    public static AnimeTag fromId(String id) {
        if (id == null) {
            return null;
        }
        for (AnimeTag tag : values()) {
            if (tag.id.equalsIgnoreCase(id)) {
                return tag;
            }
        }
        return null;
    }
}
