package com.soramc.anime.item;

import com.soramc.anime.SoraAnimePlugin;
import com.soramc.anime.model.AnimeSetType;
import com.soramc.anime.model.KunaiType;
import com.soramc.anime.model.MaterialType;
import com.soramc.anime.model.SkillItemType;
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
            "Sét Vàng", "Hỏa Thần", "Thủy Trảm", "Vô Hạn Thành"
    };

    private final SoraAnimePlugin plugin;
    private final NamespacedKey keyKind;
    private final NamespacedKey keySetId;
    private final NamespacedKey keyTier;
    private final NamespacedKey keyMaterialId;
    private final NamespacedKey keyKunaiId;
    private final NamespacedKey keySkillId;
    private final NamespacedKey keySwordMode;

    public AnimeItemFactory(SoraAnimePlugin plugin) {
        this.plugin = plugin;
        this.keyKind = new NamespacedKey(plugin, "item_kind");
        this.keySetId = new NamespacedKey(plugin, "set_id");
        this.keyTier = new NamespacedKey(plugin, "tier");
        this.keyMaterialId = new NamespacedKey(plugin, "material_id");
        this.keyKunaiId = new NamespacedKey(plugin, "kunai_id");
        this.keySkillId = new NamespacedKey(plugin, "skill_id");
        this.keySwordMode = new NamespacedKey(plugin, "sword_mode");
    }

    public ItemStack createArmorPiece(AnimeSetType set, EquipmentSlot slot, boolean premium) {
        if (slot == EquipmentSlot.HEAD && !set.hasHelmet()) {
            return null;
        }
        ItemStack stack = new ItemStack(set.getBaseMaterial(slot));
        ItemMeta raw = stack.getItemMeta();
        if (!(raw instanceof LeatherArmorMeta meta)) {
            return stack;
        }

        meta.setColor(set.getLeatherColor());
        meta.addItemFlags(ItemFlag.HIDE_DYE);

        boolean useModel = set.hasUserModel() || plugin.getConfig().getBoolean("custom-models.unprovided-armor-sets", false);
        if (useModel) {
            // Base 26.2 equippable layer (arms/legs/torso texture)
            EquippableComponent eq = meta.getEquippable();
            eq.setSlot(slot);
            NamespacedKey assetKey = NamespacedKey.fromString(set.getEquipmentAssetId());
            if (assetKey != null) {
                eq.setModel(assetKey);
            }
            meta.setEquippable(eq);

            // Real 100% 3D Blockbench item icon / HEAD 3D model for user-provided sets
            if (set.hasUserModel()) {
                String slotName = slotKey(slot);
                String modelKey = slot == EquipmentSlot.HEAD
                        ? "soramc:armor_" + set.getId() + "_head"
                        : "soramc:soraanime_" + mapLegacyIconId(set) + "_" + slotName;
                NamespacedKey itemModel = NamespacedKey.fromString(modelKey);
                if (itemModel != null) {
                    meta.setItemModel(itemModel);
                }
            }
        }

        // Geyser / Bedrock custom_model_data
        int cmd = set.getCustomModelData(slot);
        if (cmd > 0) {
            CustomModelDataComponent c = meta.getCustomModelDataComponent();
            c.setFloats(List.of((float) cmd));
            meta.setCustomModelDataComponent(c);
        }

        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        pdc.set(keyKind, PersistentDataType.STRING, "armor");
        pdc.set(keySetId, PersistentDataType.STRING, set.getId());
        pdc.set(keyTier, PersistentDataType.STRING, premium ? "PREMIUM" : "FREE");

        FileConfiguration cfg = plugin.getConfig();
        EquipmentSlotGroup group = toSlotGroup(slot);

        if (premium) {
            meta.setUnbreakable(true);
            int prot = Math.max(1, cfg.getInt("premium-armor-stats.protection-level", 7));
            meta.addEnchant(Enchantment.PROTECTION, prot, true);
            meta.addEnchant(Enchantment.THORNS, 3, true);
            if (slot == EquipmentSlot.HEAD) {
                meta.addEnchant(Enchantment.RESPIRATION, 5, true);
                meta.addEnchant(Enchantment.AQUA_AFFINITY, 1, true);
            } else if (slot == EquipmentSlot.LEGS) {
                meta.addEnchant(Enchantment.SWIFT_SNEAK, 3, true);
            } else if (slot == EquipmentSlot.FEET) {
                meta.addEnchant(Enchantment.FEATHER_FALLING, 6, true);
                meta.addEnchant(Enchantment.DEPTH_STRIDER, 3, true);
            }

            double totArmor = cfg.getDouble("premium-armor-stats.total-armor", 32.0);
            double totTough = cfg.getDouble("premium-armor-stats.total-toughness", 20.0);
            double totHp = cfg.getDouble("premium-armor-stats.total-bonus-health", 20.0);
            double totKb = cfg.getDouble("premium-armor-stats.total-knockback-resistance", 0.30);
            double totSpd = cfg.getDouble("premium-armor-stats.total-speed-bonus", 0.18);

            addAttr(meta, Attribute.ARMOR, "a_" + slot.name().toLowerCase(),
                    distributeInt(totArmor, slot, set.hasHelmet(), 6, 11, 9, 6, 14, 10, 8), AttributeModifier.Operation.ADD_NUMBER, group);
            addAttr(meta, Attribute.ARMOR_TOUGHNESS, "t_" + slot.name().toLowerCase(),
                    distributeInt(totTough, slot, set.hasHelmet(), 4, 7, 5, 4, 8, 7, 5), AttributeModifier.Operation.ADD_NUMBER, group);
            addAttr(meta, Attribute.MAX_HEALTH, "h_" + slot.name().toLowerCase(),
                    distributeInt(totHp, slot, set.hasHelmet(), 4, 7, 5, 4, 8, 7, 5), AttributeModifier.Operation.ADD_NUMBER, group);
            addAttr(meta, Attribute.KNOCKBACK_RESISTANCE, "k_" + slot.name().toLowerCase(),
                    distributeKb(totKb, slot, set.hasHelmet()), AttributeModifier.Operation.ADD_NUMBER, group);
            if (slot == EquipmentSlot.LEGS || slot == EquipmentSlot.FEET) {
                addAttr(meta, Attribute.MOVEMENT_SPEED, "s_" + slot.name().toLowerCase(),
                        round3(totSpd / 2.0), AttributeModifier.Operation.MULTIPLY_SCALAR_1, group);
            }

            meta.displayName(TextUtil.color(set.getColorPrefix() + set.getPieceName(slot) + " &e✦"));
            List<Component> lore = new ArrayList<>();
            lore.add(TextUtil.color("&8&oGiáp Anime 3D Bản Mua • Đủ bộ kích hoạt Effect"));
            lore.add(TextUtil.color(""));
            lore.add(TextUtil.color("&6✦ &fTrọn bộ: &e" + (int) totArmor + " Giáp &8· &e" + (int) totTough + " Cứng &8· &c+" + (int) totHp + " Máu"));
            lore.add(TextUtil.color("&d✦ &fKỹ năng chủ động nằm trên &eItem Kỹ Năng riêng"));
            if (set == AnimeSetType.CUSTOM_TITAN) {
                lore.add(TextUtil.color("&4✦ &cMặc đủ bộ tự hóa khổng lồ Titan 2.8x!"));
            }
            if (!set.hasUserModel()) {
                lore.add(TextUtil.color("&7▪ Chờ gắn model 3D riêng (hiện dùng giáp nhuộm)"));
            }
            meta.lore(lore);
        } else {
            double totArmor = cfg.getDouble("free-armor-stats.total-armor", 15.0);
            addAttr(meta, Attribute.ARMOR, "fa_" + slot.name().toLowerCase(),
                    distributeInt(totArmor, slot, set.hasHelmet(), 3, 5, 4, 3, 6, 5, 4), AttributeModifier.Operation.ADD_NUMBER, group);
            if (meta instanceof Damageable dmg) {
                dmg.setMaxDamage(ironDurability(slot));
            }
            meta.displayName(TextUtil.color("&f" + set.getPieceName(slot)));
            List<Component> lore = new ArrayList<>();
            lore.add(TextUtil.color("&7▪ Giáp Cày Chay &8· &fNgang giáp Sắt (" + (int) totArmor + " Giáp)"));
            lore.add(TextUtil.color("&7▪ Đổi miễn phí tại NPC Dân Làng"));
            meta.lore(lore);
        }

        stack.setItemMeta(meta);
        return stack;
    }

    public ItemStack createSkillItem(SkillItemType type) {
        ItemStack stack = new ItemStack(type.getMaterial());
        ItemMeta meta = stack.getItemMeta();
        if (meta == null) return stack;
        meta.setUnbreakable(true);
        if (type.getBonusAttackDamage() > 0) {
            meta.addEnchant(Enchantment.SHARPNESS, 14, true);
            meta.addEnchant(Enchantment.SMITE, 8, true);
            meta.addEnchant(Enchantment.LOOTING, 6, true);
            meta.addEnchant(Enchantment.SWEEPING_EDGE, 6, true);
            addAttr(meta, Attribute.ATTACK_DAMAGE, "sk_dmg_" + type.getId(),
                    type.getBonusAttackDamage(), AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.MAINHAND);
        }
        if (plugin.getConfig().getBoolean("custom-models.unprovided-skill-items", false)) {
            NamespacedKey mk = NamespacedKey.fromString("soramc:" + type.getId());
            if (mk != null) meta.setItemModel(mk);
        }
        CustomModelDataComponent c = meta.getCustomModelDataComponent();
        c.setFloats(List.of((float) type.getCustomModelData()));
        meta.setCustomModelDataComponent(c);

        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        pdc.set(keyKind, PersistentDataType.STRING, "skill_item");
        pdc.set(keySkillId, PersistentDataType.STRING, type.getId());
        if (type == SkillItemType.NHAT_LUAN_DAO) {
            pdc.set(keySwordMode, PersistentDataType.INTEGER, 0);
        }

        meta.displayName(TextUtil.color(type.getDisplayName()));
        List<Component> lore = new ArrayList<>();
        lore.add(TextUtil.color("&8&o" + type.getTagline()));
        lore.add(TextUtil.color(""));
        lore.add(TextUtil.color(type.getControlLine()));
        lore.add(TextUtil.color("&7▸ &aTự chặn leo đầu người chơi/mob khi bấm chiêu"));
        meta.lore(lore);

        stack.setItemMeta(meta);
        return stack;
    }

    public ItemStack createKunai(KunaiType type, int amount) {
        int clamped = Math.max(1, Math.min(16, amount));
        ItemStack stack = new ItemStack(Material.TRIDENT, clamped);
        ItemMeta meta = stack.getItemMeta();
        if (meta == null) return stack;
        meta.setUnbreakable(true);
        meta.setMaxStackSize(16);
        meta.addEnchant(Enchantment.SHARPNESS, 6, true);
        if (plugin.getConfig().getBoolean("custom-models.unprovided-weapons-and-kunai", false)) {
            NamespacedKey mk = NamespacedKey.fromString("soramc:" + type.getId());
            if (mk != null) meta.setItemModel(mk);
        }
        CustomModelDataComponent c = meta.getCustomModelDataComponent();
        c.setFloats(List.of((float) type.getCustomModelData()));
        meta.setCustomModelDataComponent(c);

        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        pdc.set(keyKind, PersistentDataType.STRING, "kunai");
        pdc.set(keyKunaiId, PersistentDataType.STRING, type.getId());

        meta.displayName(TextUtil.color(type.getDisplayName()));
        List<Component> lore = new ArrayList<>();
        lore.add(TextUtil.color("&7▪ " + type.getDescription()));
        lore.add(TextUtil.color("&7▪ Sát thương: &c" + (int) type.getDamage() + " &8· &fChạm phải để phóng"));
        lore.add(TextUtil.color("&e▪ Kunai tiêu hao khi ném trúng mục tiêu/đất"));
        meta.lore(lore);

        stack.setItemMeta(meta);
        return stack;
    }

    public ItemStack createMaterial(MaterialType type, int amount) {
        ItemStack stack = new ItemStack(type.getMaterial(), Math.max(1, amount));
        ItemMeta meta = stack.getItemMeta();
        if (meta == null) return stack;
        CustomModelDataComponent c = meta.getCustomModelDataComponent();
        c.setFloats(List.of((float) type.getCustomModelData()));
        meta.setCustomModelDataComponent(c);

        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        pdc.set(keyKind, PersistentDataType.STRING, "material");
        pdc.set(keyMaterialId, PersistentDataType.STRING, type.getId());

        meta.displayName(TextUtil.color(type.getDisplayName()));
        meta.lore(List.of(
                TextUtil.color("&7" + type.getSourceLine()),
                TextUtil.color("&f" + type.getUsageLine()),
                TextUtil.color("&aNguyên liệu sự kiện • Giao dịch tự do")
        ));
        stack.setItemMeta(meta);
        return stack;
    }

    public boolean isAnimeItem(ItemStack s) {
        return s != null && s.getType() != Material.AIR && s.hasItemMeta()
                && s.getItemMeta().getPersistentDataContainer().has(keyKind, PersistentDataType.STRING);
    }

    public AnimeSetType getArmorSet(ItemStack s) {
        if (!isAnimeItem(s)) return null;
        PersistentDataContainer pdc = s.getItemMeta().getPersistentDataContainer();
        if (!"armor".equals(pdc.get(keyKind, PersistentDataType.STRING))) return null;
        return AnimeSetType.fromId(pdc.get(keySetId, PersistentDataType.STRING));
    }

    public boolean isPremiumArmor(ItemStack s) {
        if (!isAnimeItem(s)) return false;
        return "PREMIUM".equals(s.getItemMeta().getPersistentDataContainer().get(keyTier, PersistentDataType.STRING));
    }

    public SkillItemType getSkillItem(ItemStack s) {
        if (!isAnimeItem(s)) return null;
        PersistentDataContainer pdc = s.getItemMeta().getPersistentDataContainer();
        if (!"skill_item".equals(pdc.get(keyKind, PersistentDataType.STRING))) return null;
        return SkillItemType.fromId(pdc.get(keySkillId, PersistentDataType.STRING));
    }

    public KunaiType getKunai(ItemStack s) {
        if (!isAnimeItem(s)) return null;
        PersistentDataContainer pdc = s.getItemMeta().getPersistentDataContainer();
        if (!"kunai".equals(pdc.get(keyKind, PersistentDataType.STRING))) return null;
        return KunaiType.fromId(pdc.get(keyKunaiId, PersistentDataType.STRING));
    }

    public MaterialType getMaterial(ItemStack s) {
        if (!isAnimeItem(s)) return null;
        PersistentDataContainer pdc = s.getItemMeta().getPersistentDataContainer();
        if (!"material".equals(pdc.get(keyKind, PersistentDataType.STRING))) return null;
        return MaterialType.fromId(pdc.get(keyMaterialId, PersistentDataType.STRING));
    }

    public int getSwordMode(ItemStack s) {
        if (getSkillItem(s) != SkillItemType.NHAT_LUAN_DAO) return 0;
        Integer m = s.getItemMeta().getPersistentDataContainer().get(keySwordMode, PersistentDataType.INTEGER);
        return (m == null || m < 0 || m >= SWORD_MODES.length) ? 0 : m;
    }

    public int cycleSwordMode(ItemStack s) {
        if (getSkillItem(s) != SkillItemType.NHAT_LUAN_DAO) return 0;
        int next = (getSwordMode(s) + 1) % SWORD_MODES.length;
        ItemMeta meta = s.getItemMeta();
        meta.getPersistentDataContainer().set(keySwordMode, PersistentDataType.INTEGER, next);
        s.setItemMeta(meta);
        return next;
    }

    public AnimeSetType getFullEquippedSet(Player p, boolean requirePremium) {
        if (p == null) return null;
        ItemStack chest = p.getInventory().getChestplate();
        AnimeSetType set = getArmorSet(chest);
        if (set == null) return null;
        if (requirePremium && !isPremiumArmor(chest)) return null;
        for (EquipmentSlot slot : set.getSlots()) {
            ItemStack piece = switch (slot) {
                case HEAD -> p.getInventory().getHelmet();
                case CHEST -> p.getInventory().getChestplate();
                case LEGS -> p.getInventory().getLeggings();
                case FEET -> p.getInventory().getBoots();
                default -> null;
            };
            if (getArmorSet(piece) != set) return null;
            if (requirePremium && !isPremiumArmor(piece)) return null;
        }
        return set;
    }

    private static String mapLegacyIconId(AnimeSetType set) {
        return switch (set) {
            case BLUELOCK_U20, BLUELOCK_TEAM_Z -> "anime_bluelock";
            case SAITAMA_SERIOUS -> "anime_saitama";
            default -> set.getId();
        };
    }

    private static String slotKey(EquipmentSlot slot) {
        return switch (slot) {
            case HEAD -> "helmet";
            case CHEST -> "chestplate";
            case LEGS -> "leggings";
            case FEET -> "boots";
            default -> "chestplate";
        };
    }

    private void addAttr(ItemMeta meta, Attribute attr, String key, double amount, AttributeModifier.Operation op, EquipmentSlotGroup group) {
        if (amount <= 0) return;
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

    public static double distributeInt(double total, EquipmentSlot slot, boolean hasHelmet,
                                       int d4H, int d4C, int d4L, int d4B, int d3C, int d3L, int d3B) {
        int defSum = hasHelmet ? (d4H + d4C + d4L + d4B) : (d3C + d3L + d3B);
        if (Math.abs(total - defSum) < 0.001) {
            return hasHelmet
                    ? switch (slot) { case HEAD -> d4H; case CHEST -> d4C; case LEGS -> d4L; case FEET -> d4B; default -> 0.0; }
                    : switch (slot) { case CHEST -> d3C; case LEGS -> d3L; case FEET -> d3B; default -> 0.0; };
        }
        double w = hasHelmet
                ? switch (slot) { case HEAD -> (double) d4H / defSum; case CHEST -> (double) d4C / defSum; case LEGS -> (double) d4L / defSum; case FEET -> (double) d4B / defSum; default -> 0.0; }
                : switch (slot) { case CHEST -> (double) d3C / defSum; case LEGS -> (double) d3L / defSum; case FEET -> (double) d3B / defSum; default -> 0.0; };
        return Math.round(total * w * 10.0) / 10.0;
    }

    public static double distributeKb(double totalKb, EquipmentSlot slot, boolean hasHelmet) {
        if (Math.abs(totalKb - 0.30) < 0.0001) {
            return hasHelmet
                    ? switch (slot) { case HEAD -> 0.06; case CHEST -> 0.10; case LEGS -> 0.08; case FEET -> 0.06; default -> 0.0; }
                    : switch (slot) { case CHEST -> 0.12; case LEGS -> 0.10; case FEET -> 0.08; default -> 0.0; };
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


    public static void giveOrDrop(Player p, ItemStack item) {
        if (p == null || item == null || item.getType() == Material.AIR) return;
        var leftover = p.getInventory().addItem(item);
        for (ItemStack rem : leftover.values()) {
            p.getWorld().dropItemNaturally(p.getLocation(), rem);
        }
    }

    private static double round3(double v) {
        return Math.round(v * 1000.0) / 1000.0;
    }
}
