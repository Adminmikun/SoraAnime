package com.soramc.anime.item;

import com.soramc.anime.SoraAnimePlugin;
import com.soramc.anime.model.AnimeSetType;
import com.soramc.anime.model.ArmorTier;
import com.soramc.anime.model.MaterialType;
import com.soramc.anime.model.NarutoWeaponType;
import com.soramc.anime.util.TextUtil;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.inventory.meta.components.CustomModelDataComponent;
import org.bukkit.inventory.meta.components.EquippableComponent;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;

public final class AnimeItemFactory {

    public static final String[] SWORD_MODES = {
            "Sét Vàng",
            "Hỏa Thần",
            "Thủy Trảm",
            "Vô Hạn Thành"
    };

    private final SoraAnimePlugin plugin;
    private final NamespacedKey keyItemKind;
    private final NamespacedKey keySetId;
    private final NamespacedKey keyTier;
    private final NamespacedKey keyMaterialId;
    private final NamespacedKey keySwordMode;
    private final NamespacedKey keyWeaponId;

    public AnimeItemFactory(SoraAnimePlugin plugin) {
        this.plugin = plugin;
        this.keyItemKind = new NamespacedKey(plugin, "item_kind");
        this.keySetId = new NamespacedKey(plugin, "set_id");
        this.keyTier = new NamespacedKey(plugin, "tier");
        this.keyMaterialId = new NamespacedKey(plugin, "material_id");
        this.keySwordMode = new NamespacedKey(plugin, "sword_mode");
        this.keyWeaponId = new NamespacedKey(plugin, "weapon_id");
    }

    public ItemStack createArmorPiece(AnimeSetType set, EquipmentSlot slot, ArmorTier tier) {
        if (slot == EquipmentSlot.HEAD && !set.hasHelmet()) {
            return null;
        }
        ItemStack stack = new ItemStack(set.getBaseMaterial(slot));
        ItemMeta rawMeta = stack.getItemMeta();
        if (!(rawMeta instanceof LeatherArmorMeta meta)) {
            return stack;
        }

        meta.setColor(set.getLeatherColor());
        meta.addItemFlags(ItemFlag.HIDE_DYE);

        // Java Leaf 26.2 equippable component (Naruto sets wait for naruto-pack.enabled=true so dyed armor stays clean)
        if (!set.isNarutoSet() || plugin.getConfig().getBoolean("naruto-pack.enabled", false)) {
            EquippableComponent eq = meta.getEquippable();
            eq.setSlot(slot);
            NamespacedKey assetKey = NamespacedKey.fromString(set.getEquipmentAssetId());
            if (assetKey != null) {
                eq.setModel(assetKey);
            }
            meta.setEquippable(eq);
        }

        // Bedrock Geyser custom_model_data mapping
        int cmd = set.getCustomModelData(slot);
        if (cmd > 0) {
            CustomModelDataComponent cmdComp = meta.getCustomModelDataComponent();
            cmdComp.setFloats(List.of((float) cmd));
            meta.setCustomModelDataComponent(cmdComp);
        }

        // Persistent metadata
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        pdc.set(keyItemKind, PersistentDataType.STRING, "armor");
        pdc.set(keySetId, PersistentDataType.STRING, set.getId());
        pdc.set(keyTier, PersistentDataType.STRING, tier.name());

        EquipmentSlotGroup slotGroup = toSlotGroup(slot);
        FileConfiguration cfg = plugin.getConfig();

        if (tier == ArmorTier.PREMIUM) {
            meta.setUnbreakable(true);
            int protLevel = Math.max(1, cfg.getInt("premium-armor-stats.protection-level", 7));
            meta.addEnchant(Enchantment.PROTECTION, protLevel, true);
            meta.addEnchant(Enchantment.THORNS, 3, true);
            if (slot == EquipmentSlot.HEAD) {
                meta.addEnchant(Enchantment.RESPIRATION, 5, true);
                meta.addEnchant(Enchantment.AQUA_AFFINITY, 1, true);
            } else if (slot == EquipmentSlot.LEGS) {
                meta.addEnchant(Enchantment.SWIFT_SNEAK, 3, true);
            } else if (slot == EquipmentSlot.FEET) {
                meta.addEnchant(Enchantment.FEATHER_FALLING, 6, true);
                meta.addEnchant(Enchantment.DEPTH_STRIDER, 3, true);
                meta.addEnchant(Enchantment.SOUL_SPEED, 3, true);
            }

            double totalArmor = cfg.getDouble("premium-armor-stats.total-armor", 32.0);
            double totalTough = cfg.getDouble("premium-armor-stats.total-toughness", 20.0);
            double totalHp = cfg.getDouble("premium-armor-stats.total-bonus-health", 20.0);
            double totalKb = cfg.getDouble("premium-armor-stats.total-knockback-resistance", 0.30);
            double totalSpeed = cfg.getDouble("premium-armor-stats.total-speed-bonus", 0.20);

            double armorVal = distributeInt(totalArmor, slot, set.hasHelmet(), 6, 11, 9, 6, 14, 10, 8);
            double toughVal = distributeInt(totalTough, slot, set.hasHelmet(), 4, 7, 5, 4, 8, 7, 5);
            double hpVal = distributeInt(totalHp, slot, set.hasHelmet(), 4, 7, 5, 4, 8, 7, 5);
            double kbVal = distributeKb(totalKb, slot, set.hasHelmet());

            addAttr(meta, Attribute.ARMOR, "armor_" + slot.name().toLowerCase(), armorVal, AttributeModifier.Operation.ADD_NUMBER, slotGroup);
            addAttr(meta, Attribute.ARMOR_TOUGHNESS, "tough_" + slot.name().toLowerCase(), toughVal, AttributeModifier.Operation.ADD_NUMBER, slotGroup);
            addAttr(meta, Attribute.MAX_HEALTH, "hp_" + slot.name().toLowerCase(), hpVal, AttributeModifier.Operation.ADD_NUMBER, slotGroup);
            addAttr(meta, Attribute.KNOCKBACK_RESISTANCE, "kb_" + slot.name().toLowerCase(), kbVal, AttributeModifier.Operation.ADD_NUMBER, slotGroup);
            if (slot == EquipmentSlot.LEGS || slot == EquipmentSlot.FEET) {
                addAttr(meta, Attribute.MOVEMENT_SPEED, "spd_" + slot.name().toLowerCase(), round3(totalSpeed / 2.0), AttributeModifier.Operation.MULTIPLY_SCALAR_1, slotGroup);
            }

            meta.displayName(TextUtil.color(set.getColorPrefix() + set.getPieceDisplayName(slot) + " &e✦"));
            List<Component> lore = new ArrayList<>();
            lore.add(TextUtil.color("&8&o" + set.getPremiumTagline()));
            lore.add(TextUtil.color(""));
            lore.add(TextUtil.color("&6✦ &eChỉ Số Trọn Bộ &7(" + set.getPieceCount() + " món):"));
            lore.add(TextUtil.color("  &f" + (int) totalArmor + " Giáp &8· &f" + (int) totalTough + " Độ cứng &8· &c+" + (int) totalHp + " Máu"));
            lore.add(TextUtil.color("  &f+" + (int) Math.round(totalKb * 100) + "% Kháng đẩy lùi &8· &f+" + (int) Math.round(totalSpeed * 100) + "% Tốc độ"));
            lore.add(TextUtil.color(""));
            lore.add(TextUtil.color("&d✦ &fKỹ Năng Độc Quyền &7(Đủ " + set.getPieceCount() + "/" + set.getPieceCount() + " món):"));
            lore.add(TextUtil.color("  " + set.getSkillLine1()));
            lore.add(TextUtil.color("  " + set.getSkillLine2()));
            lore.add(TextUtil.color("  &b▪ &7Hào quang 3D & thông báo hạ gục riêng"));
            meta.lore(lore);
        } else {
            // Free tier: exact Iron armor defense (15 total) AND exact Iron armor durability (165/240/225/195)
            double totalArmor = cfg.getDouble("free-armor-stats.total-armor", 15.0);
            double armorVal = distributeInt(totalArmor, slot, set.hasHelmet(), 3, 5, 4, 3, 6, 5, 4);
            addAttr(meta, Attribute.ARMOR, "free_armor_" + slot.name().toLowerCase(), armorVal, AttributeModifier.Operation.ADD_NUMBER, slotGroup);
            if (meta instanceof Damageable dmg) {
                dmg.setMaxDamage(ironDurability(slot));
            }

            meta.displayName(TextUtil.color("&f" + set.getPieceDisplayName(slot)));
            List<Component> lore = new ArrayList<>();
            lore.add(TextUtil.color("&8&o" + set.getFreeTagline()));
            lore.add(TextUtil.color(""));
            lore.add(TextUtil.color("&7▪ Giáp Cày Chay &8· &fNgang giáp Sắt (" + (int) totalArmor + " Giáp)"));
            lore.add(TextUtil.color("&7▪ Ngoại hình 3D &8· &7Không có kỹ năng"));
            meta.lore(lore);
        }

        stack.setItemMeta(meta);
        return stack;
    }

    public ItemStack createInfinitySword() {
        ItemStack stack = new ItemStack(Material.GOLDEN_SWORD);
        ItemMeta meta = stack.getItemMeta();
        if (meta == null) {
            return stack;
        }
        meta.setUnbreakable(true);
        meta.addEnchant(Enchantment.SHARPNESS, 15, true);
        meta.addEnchant(Enchantment.SMITE, 10, true);
        meta.addEnchant(Enchantment.BANE_OF_ARTHROPODS, 10, true);
        meta.addEnchant(Enchantment.LOOTING, 7, true);
        meta.addEnchant(Enchantment.SWEEPING_EDGE, 7, true);
        meta.addEnchant(Enchantment.FIRE_ASPECT, 5, true);
        meta.addEnchant(Enchantment.KNOCKBACK, 2, true);

        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        pdc.set(keyItemKind, PersistentDataType.STRING, "infinity_sword");
        pdc.set(keySwordMode, PersistentDataType.INTEGER, 0);

        meta.displayName(TextUtil.color("&c&lNhật Luân &e&lVô Hạn Đao &6✦"));
        List<Component> lore = new ArrayList<>();
        lore.add(TextUtil.color("&8&oThần đao hội tụ tứ thức diệt quỷ vô song"));
        lore.add(TextUtil.color(""));
        lore.add(TextUtil.color("&6✦ &eTứ Thức Diệt Quỷ:"));
        lore.add(TextUtil.color("  &e▪ &fSét Vàng &8— &7Lướt tia sét xuyên phá"));
        lore.add(TextUtil.color("  &c▪ &fHỏa Thần &8— &7Xoay bánh xe lửa thiêu đốt"));
        lore.add(TextUtil.color("  &b▪ &fThủy Trảm &8— &7Sóng rồng cuốn bay & hồi máu"));
        lore.add(TextUtil.color("  &4▪ &fVô Hạn Thành &8— &7Hút kẻ địch & trảm không gian"));
        lore.add(TextUtil.color(""));
        lore.add(TextUtil.color("&7▸ &fChạm phải: &eTung chiêu &8| &fNgồi + Chạm phải: &eĐổi thức"));
        lore.add(TextUtil.color("&7▸ &dThông báo hạ gục Vô Hạn Thành độc quyền"));
        meta.lore(lore);

        stack.setItemMeta(meta);
        return stack;
    }

    public ItemStack createNarutoWeapon(NarutoWeaponType type) {
        return createNarutoWeapon(type, 1);
    }

    public ItemStack createNarutoWeapon(NarutoWeaponType type, int amount) {
        int clamped = type.isVaultMoney() ? Math.max(1, Math.min(16, amount)) : 1;
        ItemStack stack = new ItemStack(type.getMaterial(), clamped);
        ItemMeta meta = stack.getItemMeta();
        if (meta == null) {
            return stack;
        }
        meta.setUnbreakable(true);
        switch (type) {
            case KUNAI_PHI_LOI_THAN -> {
                // 50,000$ Vault money throwable Kunai (Trident): stacks up to 16, vanishes on impact
                meta.setMaxStackSize(16);
                meta.addEnchant(Enchantment.SHARPNESS, 7, true);
                meta.addEnchant(Enchantment.IMPALING, 5, true);
            }
            case KIEM_KUSANAGI -> {
                meta.addEnchant(Enchantment.SHARPNESS, 14, true);
                meta.addEnchant(Enchantment.SMITE, 8, true);
                meta.addEnchant(Enchantment.LOOTING, 6, true);
                meta.addEnchant(Enchantment.SWEEPING_EDGE, 6, true);
                meta.addEnchant(Enchantment.KNOCKBACK, 2, true);
            }
            case DAI_DAO_SAMEHADA -> {
                meta.addEnchant(Enchantment.SHARPNESS, 15, true);
                meta.addEnchant(Enchantment.SMITE, 8, true);
                meta.addEnchant(Enchantment.LOOTING, 6, true);
                meta.addEnchant(Enchantment.SWEEPING_EDGE, 6, true);
                meta.addEnchant(Enchantment.FIRE_ASPECT, 3, true);
                meta.addEnchant(Enchantment.KNOCKBACK, 2, true);
            }
            case QUAT_GUNBAI -> {
                meta.addEnchant(Enchantment.SHARPNESS, 14, true);
                meta.addEnchant(Enchantment.SMITE, 8, true);
                meta.addEnchant(Enchantment.EFFICIENCY, 7, true);
                meta.addEnchant(Enchantment.FIRE_ASPECT, 5, true);
                meta.addEnchant(Enchantment.KNOCKBACK, 3, true);
                meta.addEnchant(Enchantment.LOOTING, 5, true);
            }
            case LUOI_HAI_HIDAN -> {
                meta.addEnchant(Enchantment.SHARPNESS, 14, true);
                meta.addEnchant(Enchantment.SMITE, 8, true);
                meta.addEnchant(Enchantment.LOOTING, 7, true);
                meta.addEnchant(Enchantment.SWEEPING_EDGE, 6, true);
                meta.addEnchant(Enchantment.FIRE_ASPECT, 4, true);
            }
            case GAY_LUC_DAO -> {
                meta.addEnchant(Enchantment.SHARPNESS, 15, true);
                meta.addEnchant(Enchantment.SMITE, 10, true);
                meta.addEnchant(Enchantment.FIRE_ASPECT, 5, true);
                meta.addEnchant(Enchantment.KNOCKBACK, 3, true);
                meta.addEnchant(Enchantment.LOOTING, 7, true);
            }
        }

        if (type.getCustomBaseAttackDamage() > 0.0) {
            addAttr(meta, Attribute.ATTACK_DAMAGE, "nw_dmg_" + type.getId(),
                    type.getCustomBaseAttackDamage(), AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.MAINHAND);
        }

        CustomModelDataComponent cmdComp = meta.getCustomModelDataComponent();
        cmdComp.setFloats(List.of((float) type.getCustomModelData()));
        meta.setCustomModelDataComponent(cmdComp);

        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        pdc.set(keyItemKind, PersistentDataType.STRING, "naruto_weapon");
        pdc.set(keyWeaponId, PersistentDataType.STRING, type.getId());

        meta.displayName(TextUtil.color(type.getColoredName()));
        List<Component> lore = new ArrayList<>();
        lore.add(TextUtil.color("&8&o" + type.getTagline()));
        lore.add(TextUtil.color(""));
        lore.add(TextUtil.color("&6✦ &eNhẫn Thuật Độc Quyền:"));
        lore.add(TextUtil.color("  " + type.getSkillLine1()));
        lore.add(TextUtil.color("  " + type.getSkillLine2()));
        lore.add(TextUtil.color(""));
        lore.add(TextUtil.color("&7▸ &dKèm hiệu ứng rút, cầm, chém & thông báo hạ gục riêng"));
        meta.lore(lore);

        stack.setItemMeta(meta);
        return stack;
    }

    public NarutoWeaponType getNarutoWeapon(ItemStack stack) {
        if (stack == null || stack.getType() == Material.AIR || !stack.hasItemMeta()) {
            return null;
        }
        PersistentDataContainer pdc = stack.getItemMeta().getPersistentDataContainer();
        if (!"naruto_weapon".equals(pdc.get(keyItemKind, PersistentDataType.STRING))) {
            return null;
        }
        return NarutoWeaponType.fromId(pdc.get(keyWeaponId, PersistentDataType.STRING));
    }

    public ItemStack createMaterial(MaterialType type, int amount) {
        ItemStack stack = new ItemStack(type.getMaterial(), Math.max(1, amount));
        ItemMeta meta = stack.getItemMeta();
        if (meta == null) {
            return stack;
        }
        CustomModelDataComponent cmdComp = meta.getCustomModelDataComponent();
        cmdComp.setFloats(List.of((float) type.getCustomModelData()));
        meta.setCustomModelDataComponent(cmdComp);

        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        pdc.set(keyItemKind, PersistentDataType.STRING, "material");
        pdc.set(keyMaterialId, PersistentDataType.STRING, type.getId());

        meta.displayName(TextUtil.color(type.getDisplayName()));
        List<Component> lore = new ArrayList<>();
        lore.add(TextUtil.color("&7" + type.getSourceLine()));
        lore.add(TextUtil.color("&f" + type.getUsageLine()));
        lore.add(TextUtil.color(""));
        lore.add(TextUtil.color("&aNguyên liệu sự kiện • Giao dịch tự do"));
        meta.lore(lore);

        stack.setItemMeta(meta);
        return stack;
    }

    public boolean isAnimeItem(ItemStack stack) {
        if (stack == null || stack.getType() == Material.AIR || !stack.hasItemMeta()) {
            return false;
        }
        return stack.getItemMeta().getPersistentDataContainer().has(keyItemKind, PersistentDataType.STRING);
    }

    public AnimeSetType getArmorSetType(ItemStack stack) {
        if (!isAnimeItem(stack)) {
            return null;
        }
        PersistentDataContainer pdc = stack.getItemMeta().getPersistentDataContainer();
        if (!"armor".equals(pdc.get(keyItemKind, PersistentDataType.STRING))) {
            return null;
        }
        return AnimeSetType.fromId(pdc.get(keySetId, PersistentDataType.STRING));
    }

    public ArmorTier getArmorTier(ItemStack stack) {
        if (!isAnimeItem(stack)) {
            return null;
        }
        PersistentDataContainer pdc = stack.getItemMeta().getPersistentDataContainer();
        return ArmorTier.fromString(pdc.get(keyTier, PersistentDataType.STRING));
    }

    public boolean isInfinitySword(ItemStack stack) {
        if (!isAnimeItem(stack)) {
            return false;
        }
        String kind = stack.getItemMeta().getPersistentDataContainer().get(keyItemKind, PersistentDataType.STRING);
        return "infinity_sword".equals(kind);
    }

    public int getSwordMode(ItemStack stack) {
        if (!isInfinitySword(stack)) {
            return 0;
        }
        Integer mode = stack.getItemMeta().getPersistentDataContainer().get(keySwordMode, PersistentDataType.INTEGER);
        if (mode == null || mode < 0 || mode >= SWORD_MODES.length) {
            return 0;
        }
        return mode;
    }

    public int cycleSwordMode(ItemStack stack) {
        if (!isInfinitySword(stack)) {
            return 0;
        }
        int next = (getSwordMode(stack) + 1) % SWORD_MODES.length;
        ItemMeta meta = stack.getItemMeta();
        meta.getPersistentDataContainer().set(keySwordMode, PersistentDataType.INTEGER, next);
        stack.setItemMeta(meta);
        return next;
    }

    public MaterialType getMaterialType(ItemStack stack) {
        if (!isAnimeItem(stack)) {
            return null;
        }
        PersistentDataContainer pdc = stack.getItemMeta().getPersistentDataContainer();
        if (!"material".equals(pdc.get(keyItemKind, PersistentDataType.STRING))) {
            return null;
        }
        return MaterialType.fromId(pdc.get(keyMaterialId, PersistentDataType.STRING));
    }

    public AnimeSetType getActivePremiumSet(Player player) {
        if (player == null) {
            return null;
        }
        ItemStack chest = player.getInventory().getChestplate();
        AnimeSetType set = getArmorSetType(chest);
        if (set == null || getArmorTier(chest) != ArmorTier.PREMIUM) {
            return null;
        }
        for (EquipmentSlot slot : set.getSlots()) {
            ItemStack piece = switch (slot) {
                case HEAD -> player.getInventory().getHelmet();
                case CHEST -> player.getInventory().getChestplate();
                case LEGS -> player.getInventory().getLeggings();
                case FEET -> player.getInventory().getBoots();
                default -> null;
            };
            if (getArmorSetType(piece) != set || getArmorTier(piece) != ArmorTier.PREMIUM) {
                return null;
            }
        }
        return set;
    }

    /**
     * Clean integer distribution when config uses default totals, or proportional split if admin customizes config.
     */
    public static double distributeInt(double total, EquipmentSlot slot, boolean hasHelmet,
                                       int d4H, int d4C, int d4L, int d4B,
                                       int d3C, int d3L, int d3B) {
        int defSum = hasHelmet ? (d4H + d4C + d4L + d4B) : (d3C + d3L + d3B);
        if (Math.abs(total - defSum) < 0.001) {
            if (hasHelmet) {
                return switch (slot) {
                    case HEAD -> d4H;
                    case CHEST -> d4C;
                    case LEGS -> d4L;
                    case FEET -> d4B;
                    default -> 0.0;
                };
            }
            return switch (slot) {
                case CHEST -> d3C;
                case LEGS -> d3L;
                case FEET -> d3B;
                default -> 0.0;
            };
        }
        double weight = hasHelmet
                ? switch (slot) { case HEAD -> (double) d4H / defSum; case CHEST -> (double) d4C / defSum; case LEGS -> (double) d4L / defSum; case FEET -> (double) d4B / defSum; default -> 0.0; }
                : switch (slot) { case CHEST -> (double) d3C / defSum; case LEGS -> (double) d3L / defSum; case FEET -> (double) d3B / defSum; default -> 0.0; };
        return Math.round(total * weight * 10.0) / 10.0;
    }

    public static double distributeKb(double totalKb, EquipmentSlot slot, boolean hasHelmet) {
        if (Math.abs(totalKb - 0.30) < 0.0001) {
            if (hasHelmet) {
                return switch (slot) {
                    case HEAD -> 0.06;
                    case CHEST -> 0.10;
                    case LEGS -> 0.08;
                    case FEET -> 0.06;
                    default -> 0.0;
                };
            }
            return switch (slot) {
                case CHEST -> 0.12;
                case LEGS -> 0.10;
                case FEET -> 0.08;
                default -> 0.0;
            };
        }
        double w = hasHelmet
                ? switch (slot) { case HEAD -> 0.20; case CHEST -> 0.3333; case LEGS -> 0.2667; case FEET -> 0.20; default -> 0.0; }
                : switch (slot) { case CHEST -> 0.40; case LEGS -> 0.3333; case FEET -> 0.2667; default -> 0.0; };
        return round3(totalKb * w);
    }

    public static int ironDurability(EquipmentSlot slot) {
        return switch (slot) {
            case HEAD -> 165;
            case CHEST -> 240;
            case LEGS -> 225;
            case FEET -> 195;
            default -> 200;
        };
    }

    private void addAttr(ItemMeta meta, Attribute attr, String key, double amount, AttributeModifier.Operation op, EquipmentSlotGroup group) {
        if (amount <= 0) {
            return;
        }
        meta.addAttributeModifier(attr, new AttributeModifier(new NamespacedKey(plugin, key), amount, op, group));
    }

    private static EquipmentSlotGroup toSlotGroup(EquipmentSlot slot) {
        return switch (slot) {
            case HEAD -> EquipmentSlotGroup.HEAD;
            case CHEST -> EquipmentSlotGroup.CHEST;
            case LEGS -> EquipmentSlotGroup.LEGS;
            case FEET -> EquipmentSlotGroup.FEET;
            default -> EquipmentSlotGroup.ANY;
        };
    }

    private static double round3(double v) {
        return Math.round(v * 1000.0) / 1000.0;
    }

}
