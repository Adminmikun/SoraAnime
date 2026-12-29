package com.soramc.anime.model;

import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.potion.PotionEffectType;

import java.util.List;

/**
 * 16 Anime armor sets (11 with user-supplied 3D .bbmodel + 5 awaiting user .bbmodel).
 * Stores pure Minecraft registry keys for potion effects so this enum can be loaded safely
 * in headless unit tests without triggering Paper RegistryAccess initialization.
 */
public enum AnimeSetType {
    // ===== 11 BỘ ĐÃ CÓ MODEL 3D GỐC (.bbmodel) TỪ NGƯỜI DÙNG =====
    GOJO("anime_gojo", "Gojo Satoru", "&b&l", "soramc:anime_gojo", 1580596,
            true, true, 78011, 78012, 78013, 78014, "gojo_luc_nhan",
            "speed", 1, "slow_falling", 0),
    GOJO_SHINJUKU("anime_gojo_shinjuku", "Gojo Shinjuku", "&d&l", "soramc:anime_gojo_shinjuku", 15134199,
            true, true, 78021, 78022, 78023, 78024, "gojo_luc_nhan",
            "speed", 1, "resistance", 0),
    BLUELOCK_U20("anime_bluelock_u20", "Isagi #11 (U20)", "&9&l", "soramc:anime_bluelock", 932514,
            false, true, 0, 78032, 78033, 78034, "isagi_ball",
            "speed", 1, "haste", 0),
    BLUELOCK_BM("anime_bluelock_bm", "Bastard München", "&c&l", "soramc:anime_bluelock_bm", 1316384,
            false, true, 0, 78042, 78043, 78044, "isagi_ball",
            "speed", 1, "haste", 1),
    BLUELOCK_TEAM_Z("anime_bluelock_team_z", "Isagi Team Z", "&3&l", "soramc:anime_bluelock", 1456789,
            false, true, 0, 78142, 78143, 78144, "isagi_ball",
            "speed", 1, "jump_boost", 0),
    SAITAMA("anime_saitama", "Saitama Classic", "&e&l", "soramc:anime_saitama", 16173077,
            false, true, 0, 78052, 78053, 78054, "saitama_glove",
            "strength", 1, "resistance", 1),
    SAITAMA_SERIOUS("anime_saitama_serious", "Saitama Serious", "&6&l", "soramc:anime_saitama", 16755200,
            false, true, 0, 78152, 78153, 78154, "saitama_glove",
            "strength", 2, "resistance", 1),
    MAID_NU("anime_maid_nu", "Hầu Gái Nữ", "&d&l", "soramc:anime_maid_nu", 1842987,
            true, true, 78061, 78062, 78063, 78064, "maid_tray",
            "regeneration", 0, "speed", 0),
    MAID_NU_SAKURA("anime_maid_nu_sakura", "Hầu Gái Sakura", "&d&l", "soramc:anime_maid_nu", 15504568,
            true, true, 78091, 78092, 78093, 78094, "maid_tray",
            "regeneration", 1, "speed", 0),
    MAID_NAM("anime_maid_nam", "Hầu Gái Nam", "&c&l", "soramc:anime_maid_nam", 1842987,
            true, true, 78071, 78072, 78073, 78074, "maid_tray",
            "regeneration", 0, "speed", 1),
    BUTLER_NAM("anime_butler_nam", "Quản Gia Hoàng Gia", "&6&l", "soramc:anime_butler_nam", 1448486,
            true, true, 78081, 78082, 78083, 78084, "butler_watch",
            "speed", 1, "night_vision", 0),

    // ===== 5 BỘ CHỜ BẠN GỬI MODEL .bbmodel (bật custom-models.unprovided-armor-sets sau khi làm) =====
    BLUELOCK_NAGI("anime_bluelock_nagi", "Blue Lock Nagi #7", "&f&l", "soramc:anime_bluelock_nagi", 15528447,
            true, false, 78161, 78162, 78163, 78164, "nagi_ball",
            "speed", 1, "jump_boost", 1),
    AOT_SCOUT("anime_aot_scout", "AoT Trinh Sát (ODM)", "&2&l", "soramc:anime_aot_scout", 1988660,
            true, false, 78171, 78172, 78173, 78174, "odm_dual_blades",
            "speed", 1, "jump_boost", 1),
    CUSTOM_TITAN("anime_custom_titan", "Custom Titan (2.8x)", "&4&l", "soramc:anime_custom_titan", 11675170,
            true, false, 78181, 78182, 78183, 78184, "titan_gauntlet",
            "strength", 1, "resistance", 1),
    NARUTO_KURAMA("anime_naruto_kurama", "Naruto Cửu Vĩ", "&6&l", "soramc:anime_naruto_kurama", 16747520,
            true, false, 78111, 78112, 78113, 78114, "naruto_chakra",
            "speed", 2, "fire_resistance", 0),
    AKATSUKI("anime_akatsuki", "Áo Choàng Akatsuki", "&4&l", "soramc:anime_akatsuki", 1579038,
            true, false, 78121, 78122, 78123, 78124, "akatsuki_ring",
            "strength", 1, "slow_falling", 0);

    private final String id;
    private final String displayName;
    private final String colorPrefix;
    private final String equipmentAssetId;
    private final int rgbColor;
    private final boolean hasHelmet;
    private final boolean hasUserModel;
    private final int helmetCmd, chestCmd, legsCmd, bootsCmd;
    private final String pairedSkillItemId;
    private final String effect1Key;
    private final int amp1;
    private final String effect2Key;
    private final int amp2;

    AnimeSetType(String id, String displayName, String colorPrefix, String equipmentAssetId, int rgbColor,
                 boolean hasHelmet, boolean hasUserModel, int helmetCmd, int chestCmd, int legsCmd, int bootsCmd,
                 String pairedSkillItemId, String effect1Key, int amp1, String effect2Key, int amp2) {
        this.id = id;
        this.displayName = displayName;
        this.colorPrefix = colorPrefix;
        this.equipmentAssetId = equipmentAssetId;
        this.rgbColor = rgbColor;
        this.hasHelmet = hasHelmet;
        this.hasUserModel = hasUserModel;
        this.helmetCmd = helmetCmd;
        this.chestCmd = chestCmd;
        this.legsCmd = legsCmd;
        this.bootsCmd = bootsCmd;
        this.pairedSkillItemId = pairedSkillItemId;
        this.effect1Key = effect1Key;
        this.amp1 = amp1;
        this.effect2Key = effect2Key;
        this.amp2 = amp2;
    }

    public String getId() { return id; }
    public String getDisplayName() { return displayName; }
    public String getColorPrefix() { return colorPrefix; }
    public String getEquipmentAssetId() { return equipmentAssetId; }
    public Color getLeatherColor() { return Color.fromRGB(rgbColor); }
    public boolean hasHelmet() { return hasHelmet; }
    public boolean hasUserModel() { return hasUserModel; }
    public String getPairedSkillItemId() { return pairedSkillItemId; }
    public String getEffect1Key() { return effect1Key; }
    public String getEffect2Key() { return effect2Key; }
    public int getAmp1() { return amp1; }
    public int getAmp2() { return amp2; }
    public int getPieceCount() { return hasHelmet ? 4 : 3; }

    public PotionEffectType getEffect1() {
        return resolveEffect(effect1Key);
    }

    public PotionEffectType getEffect2() {
        return resolveEffect(effect2Key);
    }

    private static PotionEffectType resolveEffect(String key) {
        if (key == null || key.isEmpty()) return null;
        return RegistryAccess.registryAccess().getRegistry(RegistryKey.MOB_EFFECT).get(NamespacedKey.minecraft(key));
    }

    public List<EquipmentSlot> getSlots() {
        return hasHelmet
                ? List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET)
                : List.of(EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);
    }

    public int getCustomModelData(EquipmentSlot slot) {
        return switch (slot) {
            case HEAD -> helmetCmd;
            case CHEST -> chestCmd;
            case LEGS -> legsCmd;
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

    public String getPieceName(EquipmentSlot slot) {
        String p = switch (slot) {
            case HEAD -> "Mũ";
            case CHEST -> "Áo";
            case LEGS -> "Quần";
            case FEET -> "Giày";
            default -> "Giáp";
        };
        return p + " " + displayName;
    }

    public boolean isMaidSet() {
        return this == MAID_NU || this == MAID_NU_SAKURA || this == MAID_NAM;
    }

    public static AnimeSetType fromId(String id) {
        if (id == null) return null;
        for (AnimeSetType t : values()) {
            if (t.id.equalsIgnoreCase(id)) return t;
        }
        return null;
    }
}
