package com.soramc.anime.model;

import org.bukkit.Material;

public enum SkillItemType {
    // Vũ khí chính & kiếm NPC cầm
    NHAT_LUAN_DAO("nhat_luan_dao", Material.GOLDEN_SWORD, 78201, "&c&lNhật Luân &e&lVô Hạn Đao",
            "4 thức Diệt Quỷ • Thức 4 mở Cửa Shoji kéo địch rơi thật vào Vô Hạn Thành",
            "&eChạm phải: &fTung thức kiếm &8| &eNgồi+Chạm phải: &fĐổi thức", 16.0, 6),
    ODM_DUAL_BLADES("odm_dual_blades", Material.IRON_SWORD, 78231, "&2&lSong Kiếm &f&lCơ Động 3D",
            "Móc cáp kéo bay tốc độ cao & Xoáy Chém Levi 360° (x1.8 dmg sau gáy Titan)",
            "&eChạm phải: &fBắn dây móc ODM &8| &eNgồi+Chạm phải: &fXoáy Chém Levi", 14.0, 6),

    // Item kỹ năng riêng cho từng bộ (0 skill tay không -> không bao giờ leo đầu nhầm!)
    GOJO_LUC_NHAN("gojo_luc_nhan", Material.NETHER_STAR, 78232, "&b&lẤn Chú Lục Nhãn",
            "Hư Thức: Tử cầu Fibonacci 3D & Vô Lượng Không Xứ",
            "&eChạm phải: &fHư Thức: Tử &8| &eNgồi+Chạm phải: &fVô Lượng Không Xứ", 0.0, 12),
    ISAGI_BALL("isagi_ball", Material.HEART_OF_THE_SEA, 78233, "&9&lBóng Egoist (Isagi)",
            "Cú Sút Trực Diện năng lượng xanh & Nhãn Quan Metavision",
            "&eChạm phải: &fSút Trực Diện &8| &eNgồi+Chạm phải: &fMetavision", 0.0, 9),
    NAGI_BALL("nagi_ball", Material.ENDER_EYE, 78234, "&d&lBóng Hố Đen (Nagi)",
            "Hãm Bóng Hố Đen kéo địch & Vô-Lê Xoay Hai Nhịp",
            "&eChạm phải: &fHãm Bóng Hố Đen &8| &eNgồi+Chạm phải: &fVô-Lê Xoay", 0.0, 10),
    SAITAMA_GLOVE("saitama_glove", Material.BLAZE_POWDER, 78235, "&c&lGăng Tay Saitama",
            "Liên Hoàn Đấm Thường & Đấm Nghiêm Túc nón sóng Mach Cone",
            "&eChạm phải: &fĐấm Nghiêm Túc &8| &eNgồi+Chạm phải: &fLiên Hoàn Đấm", 0.0, 11),
    TITAN_GAUNTLET("titan_gauntlet", Material.MAGMA_CREAM, 78236, "&4&lGăng Hóa Titan",
            "Đập Đất Địa Chấn 3 vòng sóng & Tiếng Gầm Bùng Nổ Hơi Nước",
            "&eChạm phải: &fĐập Đất Chấn Động &8| &eNgồi+Chạm phải: &fGầm Hơi Nước", 0.0, 12),
    MAID_TRAY("maid_tray", Material.PINK_PETALS, 78237, "&d&lKhay Trà Hầu Gái",
            "Vòng cánh hoa hồi máu đồng đội & Sóng Dọn Dẹp đẩy lùi",
            "&eChạm phải: &fHồi Máu Cánh Hoa &8| &eNgồi+Chạm phải: &fSóng Dọn Dẹp", 0.0, 10),
    BUTLER_WATCH("butler_watch", Material.CLOCK, 78238, "&6&lĐồng Hồ & Dao Bạc",
            "Phóng quạt 5 Dao Bạc 3D & Ngưng Đọng Mặt Đồng Hồ La Mã",
            "&eChạm phải: &fPhóng 5 Dao Bạc &8| &eNgồi+Chạm phải: &fNgưng Đọng Thời Gian", 0.0, 10),
    NARUTO_CHAKRA("naruto_chakra", Material.FIRE_CHARGE, 78239, "&6&lNgọc Loa Toàn Hoàn",
            "Loa Toàn Hoàn 3D xoay lốc & Bộc Phát Cửu Vĩ",
            "&eChạm phải: &fLoa Toàn Hoàn &8| &eNgồi+Chạm phải: &fBộc Phát Cửu Vĩ", 0.0, 11),
    AKATSUKI_RING("akatsuki_ring", Material.AMETHYST_CLUSTER, 78240, "&4&lNhẫn Luân Hồi",
            "Thần La Thiên Chinh đẩy văng & Lửa Đen Thiên Chiếu",
            "&eChạm phải: &fThần La Thiên Chinh &8| &eNgồi+Chạm phải: &fThiên Chiếu", 0.0, 12),

    // 5 Vũ khí Naruto bản Coin
    KIEM_KUSANAGI("kiem_kusanagi", Material.DIAMOND_SWORD, 78202, "&b&lKiếm Kusanagi Lôi Độn",
            "Thiên Điểu xuyên phá & Lôi Kiếm Lướt Sét",
            "&eChạm phải: &fThiên Điểu &8| &eNgồi+Chạm phải: &fLôi Kiếm Lướt", 15.0, 6),
    DAI_DAO_SAMEHADA("dai_dao_samehada", Material.NETHERITE_SWORD, 78203, "&3&lĐại Đao Samehada",
            "Hút linh lực hồi máu & Sóng Cá Mập càn quét",
            "&eChạm phải: &fTrảm Hút Máu &8| &eNgồi+Chạm phải: &fSóng Cá Mập", 16.0, 7),
    QUAT_GUNBAI("quat_gunbai", Material.NETHERITE_AXE, 78204, "&c&lQuạt Chiến Gunbai",
            "Hỏa Long Phong Bão & Phản Đòn Gió",
            "&eChạm phải: &fHỏa Long Phong &8| &eNgồi+Chạm phải: &fPhản Đòn", 15.0, 7),
    LUOI_HAI_HIDAN("luoi_hai_hidan", Material.IRON_HOE, 78205, "&4&lLưỡi Hái Tam Nhận",
            "Trảm Huyết Liên Kích & Nghi Thức Hút Sinh Lực",
            "&eChạm phải: &fHuyết Trảm &8| &eNgồi+Chạm phải: &fHiến Tế", 14.0, 7),
    GAY_LUC_DAO("gay_luc_dao", Material.MACE, 78206, "&6&lGậy Lục Đạo",
            "Cầu Đạo Ngọc 3D hủy diệt & Lục Đạo Chấn Thiên",
            "&eChạm phải: &fCầu Đạo Ngọc &8| &eNgồi+Chạm phải: &fChấn Thiên", 17.0, 8);

    private final String id;
    private final Material material;
    private final int customModelData;
    private final String displayName;
    private final String tagline;
    private final String controlLine;
    private final double bonusAttackDamage;
    private final int cooldownSeconds;

    SkillItemType(String id, Material material, int customModelData, String displayName,
                  String tagline, String controlLine, double bonusAttackDamage, int cooldownSeconds) {
        this.id = id;
        this.material = material;
        this.customModelData = customModelData;
        this.displayName = displayName;
        this.tagline = tagline;
        this.controlLine = controlLine;
        this.bonusAttackDamage = bonusAttackDamage;
        this.cooldownSeconds = cooldownSeconds;
    }

    public String getId() { return id; }
    public Material getMaterial() { return material; }
    public int getCustomModelData() { return customModelData; }
    public String getDisplayName() { return displayName; }
    public String getTagline() { return tagline; }
    public String getControlLine() { return controlLine; }
    public double getBonusAttackDamage() { return bonusAttackDamage; }
    public int getCooldownSeconds() { return cooldownSeconds; }

    public static SkillItemType fromId(String id) {
        if (id == null) return null;
        for (SkillItemType t : values()) {
            if (t.id.equalsIgnoreCase(id)) return t;
        }
        return null;
    }
}
