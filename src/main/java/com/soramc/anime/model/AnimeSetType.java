package com.soramc.anime.model;

import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.inventory.EquipmentSlot;

import java.util.List;

public enum AnimeSetType {

    GOJO(
            "anime_gojo",
            "Gojo Satoru",
            "&b&l",
            "soramc:anime_gojo",
            1580596,
            true,
            true,
            78011, 78012, 78013, 78014,
            "Giáp Lục Nhãn không thể phá hủy",
            "&e▪ &fHư Thức: Tử &8— &7Tay không + Chạm phải",
            "&d▪ &fVô Lượng Không Xứ &8— &7Tay không + Ngồi + Chạm phải",
            "Trang phục chú thuật sư sưu tập"
    ),
    GOJO_SHINJUKU(
            "anime_gojo_shinjuku",
            "Gojo Shinjuku",
            "&d&l",
            "soramc:anime_gojo_shinjuku",
            15134199,
            true,
            true,
            78021, 78022, 78023, 78024,
            "Chiến bào Shinjuku mang sức mạnh Lục Nhãn",
            "&e▪ &fHư Thức: Tử &8— &7Tay không + Chạm phải",
            "&d▪ &fVô Lượng Không Xứ &8— &7Tay không + Ngồi + Chạm phải",
            "Trang phục Shinjuku sưu tập"
    ),
    BLUELOCK(
            "anime_bluelock",
            "Blue Lock XI",
            "&9&l",
            "soramc:anime_bluelock",
            932514,
            false,
            false,
            0, 78032, 78033, 78034,
            "Chiến bào tiền đạo bản ngã số 11",
            "&b▪ &fCú Sút Trực Diện &8— &7Chạm phải",
            "&9▪ &fNhãn Quan Toàn Cảnh &8— &7Ngồi + Chạm phải",
            "Đồng phục tiền đạo sưu tập"
    ),
    BLUELOCK_BM(
            "anime_bluelock_bm",
            "Bastard München",
            "&c&l",
            "soramc:anime_bluelock_bm",
            1316384,
            false,
            false,
            0, 78042, 78043, 78044,
            "Chiến bào câu lạc bộ đỉnh cao mang hào quang bản ngã",
            "&b▪ &fCú Sút Trực Diện &8— &7Chạm phải",
            "&9▪ &fNhãn Quan Toàn Cảnh &8— &7Ngồi + Chạm phải",
            "Đồng phục câu lạc bộ sưu tập"
    ),
    SAITAMA(
            "anime_saitama",
            "Saitama",
            "&e&l",
            "soramc:anime_saitama",
            16173077,
            false,
            true,
            0, 78052, 78053, 78054,
            "Sức mạnh vượt giới hạn của anh hùng áo choàng",
            "&c▪ &fĐấm Nghiêm Túc &8— &7Tay không + Chạm phải",
            "&e▪ &fLiên Hoàn Đấm Thường &8— &7Tay không + Ngồi + Chạm phải",
            "Trang phục anh hùng sưu tập"
    ),
    MAID_NU(
            "anime_maid_nu",
            "Hầu Gái Nữ",
            "&d&l",
            "soramc:anime_maid_nu",
            1842987,
            true,
            false,
            78061, 78062, 78063, 78064,
            "Lễ phục hầu cận tỏa ánh sáng hồi sinh dịu nhẹ",
            "&a▪ &fHồi Máu Đồng Đội &8— &7Tự động hồi quanh 6 ô",
            "&d▪ &fHào Quang Cánh Hoa &8— &7Tỏa sáng liên tục",
            "Lễ phục hầu gái sưu tập"
    ),
    MAID_NU_SAKURA(
            "anime_maid_nu_sakura",
            "Hầu Gái Nữ Hồng",
            "&d&l",
            "soramc:anime_maid_nu",
            15504568,
            true,
            false,
            78091, 78092, 78093, 78094,
            "Lễ phục sắc hồng hoa anh đào mang phép lành hồi sinh",
            "&a▪ &fHồi Máu Đồng Đội &8— &7Tự động hồi quanh 6 ô",
            "&d▪ &fBão Hoa Anh Đào &8— &7Tỏa sắc hồng rực rỡ",
            "Lễ phục hầu gái hồng sưu tập"
    ),
    MAID_NAM(
            "anime_maid_nam",
            "Hầu Gái Nam",
            "&c&l",
            "soramc:anime_maid_nam",
            1842987,
            true,
            false,
            78071, 78072, 78073, 78074,
            "Lễ phục quán trà tinh tế mang hào quang chữa lành",
            "&a▪ &fHồi Máu Đồng Đội &8— &7Tự động hồi quanh 6 ô",
            "&c▪ &fHào Quang Trái Tim &8— &7Tỏa sắc hồng ấm áp",
            "Lễ phục hầu cận nam sưu tập"
    ),
    BUTLER_NAM(
            "anime_butler_nam",
            "Quản Gia Hoàng Gia",
            "&6&l",
            "soramc:anime_butler_nam",
            1448486,
            true,
            false,
            78081, 78082, 78083, 78084,
            "Âu phục quý tộc điều khiển thời nhịp chuẩn xác",
            "&f▪ &fPhóng 3 Dao Bạc &8— &7Chạm phải",
            "&6▪ &fNgưng Đọng Thời Gian &8— &7Ngồi + Chạm phải",
            "Âu phục quản gia sưu tập"
    ),
    NARUTO_KURAMA(
            "anime_naruto_kurama",
            "Naruto Cửu Vĩ",
            "&6&l",
            "soramc:anime_naruto_kurama",
            16747520,
            true,
            true,
            78111, 78112, 78113, 78114,
            "Chiến bào Hiền Nhân bừng cháy hào quang Cửu Vĩ",
            "&b▪ &fLoa Toàn Hoàn &8— &7Tay không + Chạm phải",
            "&6▪ &fBộc Phát Cửu Vĩ &8— &7Tay không + Ngồi + Chạm phải",
            "Trang phục nhẫn giả Cửu Vĩ sưu tập"
    ),
    AKATSUKI(
            "anime_akatsuki",
            "Áo Choàng Akatsuki",
            "&4&l",
            "soramc:anime_akatsuki",
            1579038,
            true,
            true,
            78121, 78122, 78123, 78124,
            "Hắc bào mây đỏ mang sức mạnh Luân Hồi Nhãn",
            "&f▪ &fThần La Thiên Chinh &8— &7Tay không + Chạm phải",
            "&5▪ &fThiên Chiếu &8— &7Tay không + Ngồi + Chạm phải",
            "Áo choàng mây đỏ sưu tập"
    );

    private final String id;
    private final String displayName;
    private final String colorPrefix;
    private final String equipmentAssetId;
    private final int rgbColor;
    private final boolean hasHelmet;
    private final boolean bareHandOnly;
    private final int helmetCmd;
    private final int chestplateCmd;
    private final int leggingsCmd;
    private final int bootsCmd;
    private final String premiumTagline;
    private final String skillLine1;
    private final String skillLine2;
    private final String freeTagline;

    AnimeSetType(
            String id,
            String displayName,
            String colorPrefix,
            String equipmentAssetId,
            int rgbColor,
            boolean hasHelmet,
            boolean bareHandOnly,
            int helmetCmd,
            int chestplateCmd,
            int leggingsCmd,
            int bootsCmd,
            String premiumTagline,
            String skillLine1,
            String skillLine2,
            String freeTagline
    ) {
        this.id = id;
        this.displayName = displayName;
        this.colorPrefix = colorPrefix;
        this.equipmentAssetId = equipmentAssetId;
        this.rgbColor = rgbColor;
        this.hasHelmet = hasHelmet;
        this.bareHandOnly = bareHandOnly;
        this.helmetCmd = helmetCmd;
        this.chestplateCmd = chestplateCmd;
        this.leggingsCmd = leggingsCmd;
        this.bootsCmd = bootsCmd;
        this.premiumTagline = premiumTagline;
        this.skillLine1 = skillLine1;
        this.skillLine2 = skillLine2;
        this.freeTagline = freeTagline;
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getColorPrefix() {
        return colorPrefix;
    }

    public String getEquipmentAssetId() {
        return equipmentAssetId;
    }

    public Color getLeatherColor() {
        return Color.fromRGB(rgbColor);
    }

    public boolean hasHelmet() {
        return hasHelmet;
    }

    public boolean isBareHandOnly() {
        return bareHandOnly;
    }

    public int getPieceCount() {
        return hasHelmet ? 4 : 3;
    }

    public List<EquipmentSlot> getSlots() {
        if (hasHelmet) {
            return List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);
        }
        return List.of(EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);
    }

    public int getCustomModelData(EquipmentSlot slot) {
        return switch (slot) {
            case HEAD -> helmetCmd;
            case CHEST -> chestplateCmd;
            case LEGS -> leggingsCmd;
            case FEET -> bootsCmd;
            default -> 0;
        };
    }

    public Material getBaseMaterial(EquipmentSlot slot) {
        return switch (slot) {
            case HEAD -> Material.LEATHER_HELMET;
            case CHEST -> Material.LEATHER_CHESTPLATE;
            case LEGS -> Material.LEATHER_LEGGINGS;
            case FEET -> Material.LEATHER_BOOTS;
            default -> Material.AIR;
        };
    }

    public String getPieceDisplayName(EquipmentSlot slot) {
        String prefix = switch (slot) {
            case HEAD -> "Mũ";
            case CHEST -> "Áo";
            case LEGS -> "Quần";
            case FEET -> "Giày";
            default -> "Giáp";
        };
        return prefix + " " + displayName;
    }

    public String getSlotConfigKey(EquipmentSlot slot) {
        return switch (slot) {
            case HEAD -> "helmet";
            case CHEST -> "chestplate";
            case LEGS -> "leggings";
            case FEET -> "boots";
            default -> "chestplate";
        };
    }

    public boolean isMaidSet() {
        return this == MAID_NU || this == MAID_NU_SAKURA || this == MAID_NAM;
    }

    public boolean isGojoSet() {
        return this == GOJO || this == GOJO_SHINJUKU;
    }

    public boolean isBlueLockSet() {
        return this == BLUELOCK || this == BLUELOCK_BM;
    }

    public boolean isNarutoSet() {
        return this == NARUTO_KURAMA || this == AKATSUKI;
    }

    public String getPremiumTagline() {
        return premiumTagline;
    }

    public String getSkillLine1() {
        return skillLine1;
    }

    public String getSkillLine2() {
        return skillLine2;
    }

    public String getFreeTagline() {
        return freeTagline;
    }

    public static AnimeSetType fromId(String id) {
        if (id == null) {
            return null;
        }
        for (AnimeSetType type : values()) {
            if (type.id.equalsIgnoreCase(id)) {
                return type;
            }
        }
        return null;
    }
}
