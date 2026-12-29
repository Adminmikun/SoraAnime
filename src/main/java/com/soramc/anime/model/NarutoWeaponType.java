package com.soramc.anime.model;

import org.bukkit.Color;
import org.bukkit.Material;

/**
 * 6 signature Naruto weapons with reserved CustomModelData (78201-78206),
 * pure-Vietnamese luxury lore, elemental draw/hold/hit VFX, and dual 3D active skills.
 */
public enum NarutoWeaponType {

    KUNAI_PHI_LOI_THAN(
            "kunai_phi_loi_than",
            "&e&lKunai &f&lPhi Lôi Thần &6✦",
            "Kunai Phi Lôi Thần",
            Material.TRIDENT,
            78201,
            50000,
            0.0,
            "Thần khí khắc ấn không gian của Tia Chớp Vàng",
            "&e▪ &fNém Kunai Sét Vàng &8— &7Giữ chạm phải để ném (nổ sét rồi biến mất)",
            "&6▪ &fPhi Lôi Dịch Chuyển &8— &7Ngồi + Ném để dịch chuyển tới điểm rơi",
            Color.fromRGB(255, 225, 55),
            Color.fromRGB(255, 252, 220)
    ),
    KIEM_KUSANAGI(
            "kiem_kusanagi",
            "&b&lKiếm &f&lKusanagi Lôi Độn &b✦",
            "Kiếm Kusanagi Lôi Độn",
            Material.DIAMOND_SWORD,
            78202,
            89,
            0.0,
            "Thần kiếm sắc bén truyền dẫn lôi điện ngàn chim",
            "&b▪ &fThiên Điểu Trảm &8— &7Chạm phải (Thương sét xuyên 12 ô)",
            "&9▪ &fKỳ Lân Giáng Thế &8— &7Ngồi + Chạm phải (Cột lôi từ trời)",
            Color.fromRGB(0, 225, 255),
            Color.fromRGB(215, 248, 255)
    ),
    DAI_DAO_SAMEHADA(
            "dai_dao_samehada",
            "&9&lĐại Đao &3&lSamehada &b✦",
            "Đại Đao Samehada",
            Material.NETHERITE_SWORD,
            78203,
            95,
            0.0,
            "Ma đao vảy cá mập thôn phệ linh lực đối thủ",
            "&3▪ &fThủy Long Hút Linh &8— &7Chạm phải (Xoáy nước & hồi 3 tim)",
            "&9▪ &fThủy Ngục Trói Buộc &8— &7Ngồi + Chạm phải (Giam cầm diện rộng)",
            Color.fromRGB(25, 118, 210),
            Color.fromRGB(100, 220, 255)
    ),
    QUAT_GUNBAI(
            "quat_gunbai",
            "&c&lQuạt Chiến &f&lGunbai &6✦",
            "Quạt Chiến Gunbai",
            Material.NETHERITE_AXE,
            78204,
            89,
            0.0,
            "Bảo quạt truyền thuyết phản chấn cuồng phong hỏa diễm",
            "&f▪ &fPhản Chấn Phong Bạo &8— &7Chạm phải (Quạt gió hất tung)",
            "&c▪ &fHỏa Long Diệt Thế &8— &7Ngồi + Chạm phải (Biển lửa hình nón)",
            Color.fromRGB(235, 65, 45),
            Color.fromRGB(245, 245, 250)
    ),
    LUOI_HAI_HIDAN(
            "luoi_hai_hidan",
            "&4&lLưỡi Hái &c&lTam Nhận &4✦",
            "Lưỡi Hái Tam Nhận",
            Material.NETHERITE_HOE,
            78205,
            85,
            15.0,
            "Hung khí ba lưỡi nhuốm sắc đỏ của tà thần huyết ấn",
            "&4▪ &fHuyết Trảm Xích Sắt &8— &7Chạm phải (Chém vòng cung kéo địch)",
            "&c▪ &fHuyết Ấn Tà Thần &8— &7Ngồi + Chạm phải (Vòng nguyền hút máu)",
            Color.fromRGB(195, 15, 30),
            Color.fromRGB(255, 110, 120)
    ),
    GAY_LUC_DAO(
            "gay_luc_dao",
            "&6&lGậy Lục Đạo &8&lCầu Đạo Ngọc &e✦",
            "Gậy Lục Đạo Cầu Đạo Ngọc",
            Material.BLAZE_ROD,
            78206,
            109,
            16.0,
            "Quyền trượng tối thượng hội tụ sức mạnh Lục Đạo",
            "&8▪ &fCầu Đạo Ngọc Xuyên Phá &8— &7Chạm phải (Cầu hắc kim phát nổ)",
            "&6▪ &fVòng Đạo Ngọc Hộ Thân &8— &7Ngồi + Chạm phải (6 cầu xoay bảo vệ)",
            Color.fromRGB(25, 25, 32),
            Color.fromRGB(255, 210, 65)
    );

    private final String id;
    private final String coloredName;
    private final String plainName;
    private final Material material;
    private final int customModelData;
    private final int defaultCoinPrice;
    private final double customBaseAttackDamage;
    private final String tagline;
    private final String skillLine1;
    private final String skillLine2;
    private final Color primaryColor;
    private final Color secondaryColor;

    NarutoWeaponType(
            String id,
            String coloredName,
            String plainName,
            Material material,
            int customModelData,
            int defaultCoinPrice,
            double customBaseAttackDamage,
            String tagline,
            String skillLine1,
            String skillLine2,
            Color primaryColor,
            Color secondaryColor
    ) {
        this.id = id;
        this.coloredName = coloredName;
        this.plainName = plainName;
        this.material = material;
        this.customModelData = customModelData;
        this.defaultCoinPrice = defaultCoinPrice;
        this.customBaseAttackDamage = customBaseAttackDamage;
        this.tagline = tagline;
        this.skillLine1 = skillLine1;
        this.skillLine2 = skillLine2;
        this.primaryColor = primaryColor;
        this.secondaryColor = secondaryColor;
    }

    public String getId() {
        return id;
    }

    public String getColoredName() {
        return coloredName;
    }

    public String getPlainName() {
        return plainName;
    }

    public Material getMaterial() {
        return material;
    }

    public int getCustomModelData() {
        return customModelData;
    }

    public int getDefaultCoinPrice() {
        return defaultCoinPrice;
    }

    public boolean isVaultMoney() {
        return this == KUNAI_PHI_LOI_THAN;
    }

    public double getCustomBaseAttackDamage() {
        return customBaseAttackDamage;
    }

    public String getTagline() {
        return tagline;
    }

    public String getSkillLine1() {
        return skillLine1;
    }

    public String getSkillLine2() {
        return skillLine2;
    }

    public Color getPrimaryColor() {
        return primaryColor;
    }

    public Color getSecondaryColor() {
        return secondaryColor;
    }

    public static NarutoWeaponType fromId(String id) {
        if (id == null) {
            return null;
        }
        for (NarutoWeaponType type : values()) {
            if (type.id.equalsIgnoreCase(id)) {
                return type;
            }
        }
        return null;
    }
}
