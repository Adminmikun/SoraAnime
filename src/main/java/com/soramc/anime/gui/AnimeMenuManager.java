package com.soramc.anime.gui;

import com.soramc.anime.SoraAnimePlugin;
import com.soramc.anime.item.AnimeItemFactory;
import com.soramc.anime.model.AnimeSetType;
import com.soramc.anime.model.AnimeTag;
import com.soramc.anime.model.ArmorTier;
import com.soramc.anime.model.MaterialType;
import com.soramc.anime.model.NarutoWeaponType;
import com.soramc.anime.util.TextUtil;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Clean Java & Bedrock cross-play GUI (zero glass-pane clutter) for /soraanime.
 */
public final class AnimeMenuManager implements Listener {

    private enum MenuType {
        HUB,
        PREMIUM_SHOP,
        WEAPON_SHOP,
        FREE_SETS,
        FREE_PIECES,
        TAGS,
        BOSS_CRAFT
    }

    private static final class MenuHolder implements InventoryHolder {
        final MenuType type;
        final AnimeSetType selectedSet;
        Inventory inventory;

        MenuHolder(MenuType type, AnimeSetType selectedSet) {
            this.type = type;
            this.selectedSet = selectedSet;
        }

        @Override
        public Inventory getInventory() {
            return inventory;
        }
    }

    private final SoraAnimePlugin plugin;
    private final AnimeItemFactory factory;
    private final Map<UUID, Long> clickCooldown = new ConcurrentHashMap<>();
    private final Set<String> pendingTagPurchases = ConcurrentHashMap.newKeySet();

    public AnimeMenuManager(SoraAnimePlugin plugin, AnimeItemFactory factory) {
        this.plugin = plugin;
        this.factory = factory;
    }

    public void openHub(Player player) {
        MenuHolder holder = new MenuHolder(MenuType.HUB, null);
        Inventory inv = Bukkit.createInventory(holder, 27, TextUtil.color("&5&lSoraAnime • Trung Tâm Sự Kiện"));
        holder.inventory = inv;

        int coins = plugin.getHookManager().getCoins(player.getUniqueId());
        inv.setItem(10, makeIcon(Material.NETHER_STAR, "&e&lCửa Hàng Giáp Cao Cấp",
                "&7Mua trọn bộ 11 bộ giáp Anime & Naruto",
                "&7kèm kỹ năng và hào quang 3D độc quyền.",
                "",
                "&eSố dư hiện tại: &f" + coins + " Coin",
                "&aNhấn để mở"));

        inv.setItem(12, makeIcon(Material.GOLDEN_SWORD, "&c&lKho Vũ Khí Tuyệt Kỹ",
                "&7Nhật Luân Vô Hạn Đao & 6 Vũ Khí Naruto",
                "&7với hiệu ứng rút, cầm, chém & kỹ năng 3D.",
                "",
                "&eSố dư hiện tại: &f" + coins + " Coin",
                "&aNhấn để mở"));

        inv.setItem(14, makeIcon(Material.AMETHYST_SHARD, "&b&lĐổi Đồ Cày Chay",
                "&7Đổi từng mảnh giáp bản Sắt bằng",
                "&7Mảnh Linh Lực, Tinh Thạch và Lệnh Bài.",
                "",
                "&aNhấn để mở"));

        inv.setItem(16, makeIcon(Material.NAME_TAG, "&d&lDanh Hiệu Sự Kiện",
                "&7Mở khóa 16 Danh Hiệu độc quyền",
                "&7bằng Lệnh Bài Diệt Quỷ hoặc tiền Vault.",
                "",
                "&aNhấn để mở"));

        inv.setItem(22, makeIcon(Material.DRAGON_HEAD, "&c&lTrùm Sự Kiện & Ghép Đồ",
                "&7Trùm hiện tại: &f" + plugin.getBossManager().getActiveBossName(),
                "&7Ghép 16 Mảnh Linh Lực thành 1 Tinh Thạch.",
                "",
                "&aNhấn để mở"));

        player.openInventory(inv);
    }

    public void openPremiumShop(Player player) {
        MenuHolder holder = new MenuHolder(MenuType.PREMIUM_SHOP, null);
        Inventory inv = Bukkit.createInventory(holder, 36, TextUtil.color("&e&lSoraAnime • Cửa Hàng Cao Cấp"));
        holder.inventory = inv;

        AnimeSetType[] sets = AnimeSetType.values();
        int[] slots = {10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22};
        for (int i = 0; i < sets.length && i < slots.length; i++) {
            AnimeSetType set = sets[i];
            int price = Math.max(1, plugin.getConfig().getInt("prices-coin." + set.getId(), 99));
            ItemStack preview = factory.createArmorPiece(set, EquipmentSlot.CHEST, ArmorTier.PREMIUM);
            ItemMeta meta = preview.getItemMeta();
            meta.displayName(TextUtil.color(set.getColorPrefix() + "Bộ " + set.getDisplayName() + " &e✦"));
            List<Component> lore = meta.lore() != null ? new ArrayList<>(meta.lore()) : new ArrayList<>();
            lore.add(TextUtil.color(""));
            lore.add(TextUtil.color("&6▪ Mua trọn bộ (" + set.getPieceCount() + " món): &e&l" + price + " Coin"));
            lore.add(TextUtil.color("&aNhấn để mua ngay"));
            meta.lore(lore);
            preview.setItemMeta(meta);
            inv.setItem(slots[i], preview);
        }

        inv.setItem(25, makeIcon(Material.GOLDEN_SWORD, "&c&lSang Kho Vũ Khí",
                "&7Xem Nhật Luân Vô Hạn Đao & 6 Vũ Khí Naruto", "&aNhấn để mở"));
        inv.setItem(31, makeIcon(Material.ARROW, "&eQuay lại", "&7Về trung tâm SoraAnime"));
        player.openInventory(inv);
    }

    public void openWeaponShop(Player player) {
        MenuHolder holder = new MenuHolder(MenuType.WEAPON_SHOP, null);
        Inventory inv = Bukkit.createInventory(holder, 27, TextUtil.color("&c&lSoraAnime • Kho Vũ Khí Tuyệt Kỹ"));
        holder.inventory = inv;

        // Slot 10: Nhật Luân Vô Hạn Đao
        int swordPrice = Math.max(1, plugin.getConfig().getInt("prices-coin.infinity_sword", 99));
        ItemStack sword = factory.createInfinitySword();
        ItemMeta sm = sword.getItemMeta();
        List<Component> sLore = sm.lore() != null ? new ArrayList<>(sm.lore()) : new ArrayList<>();
        sLore.add(TextUtil.color(""));
        sLore.add(TextUtil.color("&6▪ Giá bán: &e&l" + swordPrice + " Coin"));
        sLore.add(TextUtil.color("&aNhấn để mua ngay"));
        sm.lore(sLore);
        sword.setItemMeta(sm);
        inv.setItem(10, sword);

        // Slots 11..16: 6 Naruto Weapons
        NarutoWeaponType[] weapons = NarutoWeaponType.values();
        int[] wSlots = {11, 12, 13, 14, 15, 16};
        for (int i = 0; i < weapons.length && i < wSlots.length; i++) {
            NarutoWeaponType w = weapons[i];
            ItemStack item = factory.createNarutoWeapon(w);
            ItemMeta wm = item.getItemMeta();
            List<Component> wLore = wm.lore() != null ? new ArrayList<>(wm.lore()) : new ArrayList<>();
            wLore.add(TextUtil.color(""));
            if (w.isVaultMoney()) {
                double moneyPrice = Math.max(1.0, plugin.getConfig().getDouble("prices-vault." + w.getId(), 50000.0));
                int packAmt = Math.max(1, Math.min(16, plugin.getConfig().getInt("prices-vault.kunai-pack-amount", 16)));
                item.setAmount(packAmt);
                wLore.add(TextUtil.color("&a▪ Giá bán (" + packAmt + " cây): &e&l" + String.format("%,.0f$", moneyPrice) + " &7(Tiền tệ)"));
            } else {
                int price = Math.max(1, plugin.getConfig().getInt("prices-coin." + w.getId(), w.getDefaultCoinPrice()));
                wLore.add(TextUtil.color("&6▪ Giá bán: &e&l" + price + " Coin"));
            }
            wLore.add(TextUtil.color("&aNhấn để mua ngay"));
            wm.lore(wLore);
            item.setItemMeta(wm);
            inv.setItem(wSlots[i], item);
        }

        inv.setItem(22, makeIcon(Material.ARROW, "&eQuay lại", "&7Về trung tâm SoraAnime"));
        player.openInventory(inv);
    }

    public void openFreeSets(Player player) {
        MenuHolder holder = new MenuHolder(MenuType.FREE_SETS, null);
        Inventory inv = Bukkit.createInventory(holder, 36, TextUtil.color("&b&lSoraAnime • Chọn Bộ Đổi Cày Chay"));
        holder.inventory = inv;

        AnimeSetType[] sets = AnimeSetType.values();
        int[] slots = {10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22};
        for (int i = 0; i < sets.length && i < slots.length; i++) {
            AnimeSetType set = sets[i];
            ItemStack preview = factory.createArmorPiece(set, EquipmentSlot.CHEST, ArmorTier.FREE);
            ItemMeta meta = preview.getItemMeta();
            meta.displayName(TextUtil.color(set.getColorPrefix() + "Bộ " + set.getDisplayName() + " &7(Cày Chay)"));
            List<Component> lore = new ArrayList<>();
            lore.add(TextUtil.color("&7Số mảnh: &f" + set.getPieceCount() + " món &7• Ngang giáp Sắt"));
            lore.add(TextUtil.color("&7Chỉ hiển thị ngoại hình 3D, không có kỹ năng"));
            lore.add(TextUtil.color(""));
            lore.add(TextUtil.color("&aNhấn để chọn từng mảnh cần đổi"));
            meta.lore(lore);
            preview.setItemMeta(meta);
            inv.setItem(slots[i], preview);
        }

        inv.setItem(31, makeIcon(Material.ARROW, "&eQuay lại", "&7Về trung tâm SoraAnime"));
        player.openInventory(inv);
    }

    public void openFreePieces(Player player, AnimeSetType set) {
        MenuHolder holder = new MenuHolder(MenuType.FREE_PIECES, set);
        Inventory inv = Bukkit.createInventory(holder, 27, TextUtil.color("&b&lĐổi Mảnh • " + set.getDisplayName()));
        holder.inventory = inv;

        List<EquipmentSlot> setSlots = set.getSlots();
        int[] guiSlots = set.hasHelmet() ? new int[]{10, 12, 14, 16} : new int[]{11, 13, 15};
        for (int i = 0; i < setSlots.size(); i++) {
            EquipmentSlot eqSlot = setSlots.get(i);
            String key = set.getSlotConfigKey(eqSlot);
            int shards = Math.max(0, plugin.getConfig().getInt("trade-costs." + key + ".shard", 96));
            int crystals = Math.max(0, plugin.getConfig().getInt("trade-costs." + key + ".crystal", 3));
            int emblems = Math.max(0, plugin.getConfig().getInt("trade-costs." + key + ".emblem", 0));
            if (shards + crystals + emblems <= 0) {
                shards = 96;
            }

            ItemStack piece = factory.createArmorPiece(set, eqSlot, ArmorTier.FREE);
            ItemMeta meta = piece.getItemMeta();
            List<Component> lore = meta.lore() != null ? new ArrayList<>(meta.lore()) : new ArrayList<>();
            lore.add(TextUtil.color(""));
            lore.add(TextUtil.color("&6▪ Nguyên liệu cần:"));
            if (shards > 0) lore.add(TextUtil.color("  &b• " + shards + " Mảnh Linh Lực"));
            if (crystals > 0) lore.add(TextUtil.color("  &d• " + crystals + " Tinh Thạch Chú Thuật"));
            if (emblems > 0) lore.add(TextUtil.color("  &6• " + emblems + " Lệnh Bài Diệt Quỷ"));
            lore.add(TextUtil.color("&aNhấn để đổi mảnh này"));
            meta.lore(lore);
            piece.setItemMeta(meta);
            inv.setItem(guiSlots[i], piece);
        }

        inv.setItem(22, makeIcon(Material.ARROW, "&eQuay lại", "&7Về danh sách bộ giáp"));
        player.openInventory(inv);
    }

    public void openTags(Player player) {
        MenuHolder holder = new MenuHolder(MenuType.TAGS, null);
        Inventory inv = Bukkit.createInventory(holder, 36, TextUtil.color("&d&lSoraAnime • 16 Danh Hiệu"));
        holder.inventory = inv;

        int normalEmb = Math.max(1, plugin.getConfig().getInt("tags.normal-emblem-cost", 4));
        double normalVault = Math.max(1.0, plugin.getConfig().getDouble("tags.normal-vault-cost", 250000.0));
        int rareEmb = Math.max(1, plugin.getConfig().getInt("tags.rare-emblem-cost", 10));

        AnimeTag[] tags = AnimeTag.values();
        for (int i = 0; i < tags.length; i++) {
            AnimeTag tag = tags[i];
            boolean owned = player.hasPermission(tag.getPermission());
            Material mat = owned ? Material.LIME_DYE : (tag.isRare() ? Material.NETHER_STAR : Material.NAME_TAG);
            List<String> lines = new ArrayList<>();
            lines.add("&7Vị trí danh hiệu: &f#" + tag.getSlotOrder());
            if (owned) {
                lines.add("&a✔ Đã sở hữu • Dùng /tags để đeo");
            } else if (tag.isRare()) {
                lines.add("&dPhân loại: &5Danh Hiệu Hiếm");
                lines.add("&6▪ Đổi bằng: &e" + rareEmb + " Lệnh Bài Diệt Quỷ");
                lines.add("&aNhấn để mở khóa");
            } else {
                lines.add("&7Phân loại: &fDanh Hiệu Sự Kiện");
                lines.add("&6▪ Chuột trái: &e" + normalEmb + " Lệnh Bài Diệt Quỷ");
                lines.add("&6▪ Chuột phải: &a" + (long) normalVault + "$ Vault");
            }
            inv.setItem(i + 9, makeIcon(mat, tag.getColor() + tag.getLabel(), lines.toArray(new String[0])));
        }

        inv.setItem(31, makeIcon(Material.ARROW, "&eQuay lại", "&7Về trung tâm SoraAnime"));
        player.openInventory(inv);
    }

    public void openBossCraft(Player player) {
        MenuHolder holder = new MenuHolder(MenuType.BOSS_CRAFT, null);
        Inventory inv = Bukkit.createInventory(holder, 27, TextUtil.color("&c&lSoraAnime • Trùm & Ghép Nguyên Liệu"));
        holder.inventory = inv;

        int ratio = Math.max(1, plugin.getConfig().getInt("trade-costs.craft-crystal-shards", 16));
        inv.setItem(11, makeIcon(Material.ECHO_SHARD, "&d&lGhép Tinh Thạch Chú Thuật",
                "&7Quy đổi: &b" + ratio + " Mảnh Linh Lực &7→ &d1 Tinh Thạch",
                "&7Đang có: &b" + countMaterial(player, MaterialType.SHARD) + " Mảnh Linh Lực",
                "",
                "&aNhấn để ghép ngay"));

        inv.setItem(15, makeIcon(Material.WITHER_SKELETON_SKULL, "&c&lThông Tin Trùm Sự Kiện",
                "&7Trạng thái: &f" + plugin.getBossManager().getActiveBossName(),
                "&7Máu hiện tại: &c" + plugin.getBossManager().getActiveBossHpInt() + " HP",
                "&7Lịch tự mở: &e" + formatBossSchedule(),
                "&7Thưởng: &bMảnh • &dTinh Thạch • &6Lệnh Bài & Danh Hiệu"));

        inv.setItem(22, makeIcon(Material.ARROW, "&eQuay lại", "&7Về trung tâm SoraAnime"));
        player.openInventory(inv);
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (event.getInventory().getHolder() instanceof MenuHolder) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        clickCooldown.remove(id);
        pendingTagPurchases.removeIf(k -> k.startsWith(id + ":"));
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        if (!(event.getInventory().getHolder() instanceof MenuHolder holder)) {
            return;
        }
        event.setCancelled(true);
        if (event.getRawSlot() < 0 || event.getRawSlot() >= event.getInventory().getSize()) {
            return;
        }
        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || clicked.getType() == Material.AIR) {
            return;
        }

        // 400ms anti-double-click cooldown
        long now = System.currentTimeMillis();
        if (now - clickCooldown.getOrDefault(player.getUniqueId(), 0L) < 400L) {
            return;
        }
        clickCooldown.put(player.getUniqueId(), now);

        int slot = event.getRawSlot();
        switch (holder.type) {
            case HUB -> {
                if (slot == 10) openPremiumShop(player);
                else if (slot == 12) openWeaponShop(player);
                else if (slot == 14) openFreeSets(player);
                else if (slot == 16) openTags(player);
                else if (slot == 22) openBossCraft(player);
            }
            case PREMIUM_SHOP -> {
                if (slot == 31) {
                    openHub(player);
                    return;
                }
                if (slot == 25) {
                    openWeaponShop(player);
                    return;
                }
                AnimeSetType set = factory.getArmorSetType(clicked);
                if (set != null) {
                    buyPremiumSet(player, set);
                }
            }
            case WEAPON_SHOP -> {
                if (slot == 22) {
                    openHub(player);
                    return;
                }
                if (factory.isInfinitySword(clicked)) {
                    buyInfinitySword(player);
                    return;
                }
                NarutoWeaponType nw = factory.getNarutoWeapon(clicked);
                if (nw != null) {
                    buyNarutoWeapon(player, nw);
                }
            }
            case FREE_SETS -> {
                if (slot == 31) {
                    openHub(player);
                    return;
                }
                AnimeSetType set = factory.getArmorSetType(clicked);
                if (set != null) {
                    openFreePieces(player, set);
                }
            }
            case FREE_PIECES -> {
                if (slot == 22) {
                    openFreeSets(player);
                    return;
                }
                if (holder.selectedSet != null) {
                    EquipmentSlot eqSlot = switch (clicked.getType()) {
                        case LEATHER_HELMET -> EquipmentSlot.HEAD;
                        case LEATHER_CHESTPLATE -> EquipmentSlot.CHEST;
                        case LEATHER_LEGGINGS -> EquipmentSlot.LEGS;
                        case LEATHER_BOOTS -> EquipmentSlot.FEET;
                        default -> null;
                    };
                    if (eqSlot != null) {
                        tradeFreePiece(player, holder.selectedSet, eqSlot);
                    }
                }
            }
            case TAGS -> {
                if (slot == 31) {
                    openHub(player);
                    return;
                }
                int idx = slot - 9;
                AnimeTag[] tags = AnimeTag.values();
                if (idx >= 0 && idx < tags.length) {
                    buyTag(player, tags[idx], event.isRightClick());
                }
            }
            case BOSS_CRAFT -> {
                if (slot == 22) {
                    openHub(player);
                    return;
                }
                if (slot == 11) {
                    craftCrystal(player);
                }
            }
        }
    }

    private void buyPremiumSet(Player player, AnimeSetType set) {
        int price = Math.max(1, plugin.getConfig().getInt("prices-coin." + set.getId(), 99));
        if (!plugin.getHookManager().hasCoinProvider()) {
            player.sendMessage(TextUtil.color(plugin.prefix() + "&cMáy chủ chưa kết nối SoraCoin / PlayerPoints."));
            return;
        }
        if (emptySlots(player) < set.getPieceCount()) {
            player.sendMessage(TextUtil.color(plugin.prefix() + "&cTúi đồ cần trống ít nhất &e" + set.getPieceCount() + " ô &ctrước khi mua."));
            return;
        }
        if (!plugin.getHookManager().takeCoins(player.getUniqueId(), price)) {
            player.sendMessage(TextUtil.color(plugin.prefix() + "&cBạn không đủ &e" + price + " Coin &cđể mua trọn bộ này."));
            return;
        }
        for (EquipmentSlot s : set.getSlots()) {
            ItemStack item = factory.createArmorPiece(set, s, ArmorTier.PREMIUM);
            if (item != null) {
                giveSafe(player, item);
            }
        }
        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.2f);
        player.sendMessage(TextUtil.color(plugin.prefix() + "&aĐã mua thành công trọn bộ " + set.getColorPrefix() + set.getDisplayName() + " &e(" + price + " Coin)!"));
        openPremiumShop(player);
    }

    private void buyInfinitySword(Player player) {
        int price = Math.max(1, plugin.getConfig().getInt("prices-coin.infinity_sword", 99));
        if (!plugin.getHookManager().hasCoinProvider()) {
            player.sendMessage(TextUtil.color(plugin.prefix() + "&cMáy chủ chưa kết nối SoraCoin / PlayerPoints."));
            return;
        }
        if (emptySlots(player) < 1) {
            player.sendMessage(TextUtil.color(plugin.prefix() + "&cTúi đồ đã đầy, hãy dọn trống ít nhất 1 ô."));
            return;
        }
        if (!plugin.getHookManager().takeCoins(player.getUniqueId(), price)) {
            player.sendMessage(TextUtil.color(plugin.prefix() + "&cBạn không đủ &e" + price + " Coin &cđể mua Nhật Luân Vô Hạn Đao."));
            return;
        }
        giveSafe(player, factory.createInfinitySword());
        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.2f);
        player.sendMessage(TextUtil.color(plugin.prefix() + "&aĐã mua thành công &c&lNhật Luân Vô Hạn Đao &e(" + price + " Coin)!"));
        openWeaponShop(player);
    }

    private void buyNarutoWeapon(Player player, NarutoWeaponType weapon) {
        if (emptySlots(player) < 1) {
            player.sendMessage(TextUtil.color(plugin.prefix() + "&cTúi đồ đã đầy, hãy dọn trống ít nhất 1 ô."));
            return;
        }
        if (weapon.isVaultMoney()) {
            double moneyPrice = Math.max(1.0, plugin.getConfig().getDouble("prices-vault." + weapon.getId(), 50000.0));
            if (!plugin.getHookManager().hasVault()) {
                player.sendMessage(TextUtil.color(plugin.prefix() + "&cMáy chủ chưa kết nối Vault để thanh toán tiền tệ."));
                return;
            }
            if (!plugin.getHookManager().withdrawVault(player, moneyPrice)) {
                player.sendMessage(TextUtil.color(plugin.prefix() + "&cBạn không đủ &e" + String.format("%,.0f$", moneyPrice) + " &cđể mua " + weapon.getPlainName() + "."));
                return;
            }
            int packAmt = Math.max(1, Math.min(16, plugin.getConfig().getInt("prices-vault.kunai-pack-amount", 16)));
            giveSafe(player, factory.createNarutoWeapon(weapon, packAmt));
            player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.2f);
            player.sendMessage(TextUtil.color(plugin.prefix() + "&aĐã mua thành công &f" + packAmt + "x " + weapon.getColoredName() + " &e(" + String.format("%,.0f$", moneyPrice) + ")!"));
            openWeaponShop(player);
            return;
        }
        int price = Math.max(1, plugin.getConfig().getInt("prices-coin." + weapon.getId(), weapon.getDefaultCoinPrice()));
        if (!plugin.getHookManager().hasCoinProvider()) {
            player.sendMessage(TextUtil.color(plugin.prefix() + "&cMáy chủ chưa kết nối SoraCoin / PlayerPoints."));
            return;
        }
        if (!plugin.getHookManager().takeCoins(player.getUniqueId(), price)) {
            player.sendMessage(TextUtil.color(plugin.prefix() + "&cBạn không đủ &e" + price + " Coin &cđể mua " + weapon.getPlainName() + "."));
            return;
        }
        giveSafe(player, factory.createNarutoWeapon(weapon));
        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.2f);
        player.sendMessage(TextUtil.color(plugin.prefix() + "&aĐã mua thành công " + weapon.getColoredName() + " &e(" + price + " Coin)!"));
        openWeaponShop(player);
    }

    private void tradeFreePiece(Player player, AnimeSetType set, EquipmentSlot slot) {
        String key = set.getSlotConfigKey(slot);
        int shards = Math.max(0, plugin.getConfig().getInt("trade-costs." + key + ".shard", 96));
        int crystals = Math.max(0, plugin.getConfig().getInt("trade-costs." + key + ".crystal", 3));
        int emblems = Math.max(0, plugin.getConfig().getInt("trade-costs." + key + ".emblem", 0));
        if (shards + crystals + emblems <= 0) {
            shards = 96;
        }

        if (countMaterial(player, MaterialType.SHARD) < shards
                || countMaterial(player, MaterialType.CRYSTAL) < crystals
                || countMaterial(player, MaterialType.EMBLEM) < emblems) {
            player.sendMessage(TextUtil.color(plugin.prefix() + "&cBạn chưa đủ nguyên liệu để đổi mảnh giáp này."));
            return;
        }
        if (emptySlots(player) < 1) {
            player.sendMessage(TextUtil.color(plugin.prefix() + "&cTúi đồ đã đầy, hãy chừa trống 1 ô."));
            return;
        }
        consumeMaterial(player, MaterialType.SHARD, shards);
        consumeMaterial(player, MaterialType.CRYSTAL, crystals);
        consumeMaterial(player, MaterialType.EMBLEM, emblems);

        ItemStack piece = factory.createArmorPiece(set, slot, ArmorTier.FREE);
        giveSafe(player, piece);
        player.playSound(player.getLocation(), Sound.BLOCK_ANVIL_USE, 0.8f, 1.25f);
        player.sendMessage(TextUtil.color(plugin.prefix() + "&aĐã đổi thành công &f" + set.getPieceDisplayName(slot) + " &7(Bản Cày Chay)!"));
    }

    private void buyTag(Player player, AnimeTag tag, boolean useVault) {
        if (!plugin.getHookManager().hasLuckPerms()) {
            player.sendMessage(TextUtil.color(plugin.prefix() + "&cMáy chủ chưa bật LuckPerms để mở khóa danh hiệu."));
            return;
        }
        if (player.hasPermission(tag.getPermission())) {
            player.sendMessage(TextUtil.color(plugin.prefix() + "&eBạn đã sở hữu danh hiệu này rồi, dùng &f/tags &eđể đeo."));
            return;
        }
        String lockKey = player.getUniqueId() + ":" + tag.getId();
        if (!pendingTagPurchases.add(lockKey)) {
            player.sendMessage(TextUtil.color(plugin.prefix() + "&eĐang xử lý mở khóa danh hiệu, vui lòng chờ giây lát..."));
            return;
        }

        boolean paidVault = false;
        double paidVaultAmount = 0.0;
        int paidEmblems = 0;

        if (tag.isRare()) {
            int cost = Math.max(1, plugin.getConfig().getInt("tags.rare-emblem-cost", 10));
            if (countMaterial(player, MaterialType.EMBLEM) < cost) {
                pendingTagPurchases.remove(lockKey);
                player.sendMessage(TextUtil.color(plugin.prefix() + "&cCần &6" + cost + " Lệnh Bài Diệt Quỷ &cđể mở danh hiệu hiếm này."));
                return;
            }
            consumeMaterial(player, MaterialType.EMBLEM, cost);
            paidEmblems = cost;
        } else if (useVault) {
            if (!plugin.getHookManager().hasVault()) {
                pendingTagPurchases.remove(lockKey);
                player.sendMessage(TextUtil.color(plugin.prefix() + "&cMáy chủ chưa kết nối Vault để thanh toán tiền tệ."));
                return;
            }
            double vaultCost = Math.max(1.0, plugin.getConfig().getDouble("tags.normal-vault-cost", 250000.0));
            if (!plugin.getHookManager().withdrawVault(player, vaultCost)) {
                pendingTagPurchases.remove(lockKey);
                player.sendMessage(TextUtil.color(plugin.prefix() + "&cBạn không đủ &a" + (long) vaultCost + "$ &cđể mở danh hiệu này."));
                return;
            }
            paidVault = true;
            paidVaultAmount = vaultCost;
        } else {
            int cost = Math.max(1, plugin.getConfig().getInt("tags.normal-emblem-cost", 4));
            if (countMaterial(player, MaterialType.EMBLEM) < cost) {
                pendingTagPurchases.remove(lockKey);
                player.sendMessage(TextUtil.color(plugin.prefix() + "&cCần &6" + cost + " Lệnh Bài Diệt Quỷ &choặc chuột phải mua bằng tiền Vault."));
                return;
            }
            consumeMaterial(player, MaterialType.EMBLEM, cost);
            paidEmblems = cost;
        }

        boolean granted = plugin.getHookManager().grantTagPermission(player, tag.getPermission());
        if (!granted) {
            if (paidVault && paidVaultAmount > 0) {
                plugin.getHookManager().depositVault(player, paidVaultAmount);
            } else if (paidEmblems > 0) {
                giveSafe(player, factory.createMaterial(MaterialType.EMBLEM, paidEmblems));
            }
            pendingTagPurchases.remove(lockKey);
            player.sendMessage(TextUtil.color(plugin.prefix() + "&cKhông thể cấp quyền danh hiệu qua LuckPerms. Đã hoàn lại toàn bộ chi phí cho bạn."));
            return;
        }

        Bukkit.getScheduler().runTaskLater(plugin, () -> pendingTagPurchases.remove(lockKey), 60L);
        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.35f);
        player.sendMessage(TextUtil.color(plugin.prefix() + "&aĐã mở khóa danh hiệu " + tag.getColor() + tag.getLabel() + "&a! Dùng &f/tags &ađể trang bị."));
        openTags(player);
    }

    private void craftCrystal(Player player) {
        int ratio = Math.max(1, plugin.getConfig().getInt("trade-costs.craft-crystal-shards", 16));
        if (countMaterial(player, MaterialType.SHARD) < ratio) {
            player.sendMessage(TextUtil.color(plugin.prefix() + "&cCần ít nhất &b" + ratio + " Mảnh Linh Lực &cđể ghép 1 Tinh Thạch Chú Thuật."));
            return;
        }
        if (emptySlots(player) < 1) {
            player.sendMessage(TextUtil.color(plugin.prefix() + "&cTúi đồ đã đầy."));
            return;
        }
        consumeMaterial(player, MaterialType.SHARD, ratio);
        giveSafe(player, factory.createMaterial(MaterialType.CRYSTAL, 1));
        player.playSound(player.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1.0f, 1.2f);
        player.sendMessage(TextUtil.color(plugin.prefix() + "&aĐã ghép thành công &d1 Tinh Thạch Chú Thuật&a!"));
        openBossCraft(player);
    }

    private int countMaterial(Player player, MaterialType type) {
        int total = 0;
        for (ItemStack item : player.getInventory().getStorageContents()) {
            if (factory.getMaterialType(item) == type) {
                total += item.getAmount();
            }
        }
        return total;
    }

    private void consumeMaterial(Player player, MaterialType type, int amount) {
        int remain = amount;
        ItemStack[] contents = player.getInventory().getStorageContents();
        for (int i = 0; i < contents.length && remain > 0; i++) {
            ItemStack item = contents[i];
            if (factory.getMaterialType(item) == type) {
                int take = Math.min(remain, item.getAmount());
                item.setAmount(item.getAmount() - take);
                if (item.getAmount() <= 0) {
                    contents[i] = null;
                }
                remain -= take;
            }
        }
        player.getInventory().setStorageContents(contents);
    }

    private static int emptySlots(Player player) {
        int count = 0;
        for (ItemStack item : player.getInventory().getStorageContents()) {
            if (item == null || item.getType() == Material.AIR) {
                count++;
            }
        }
        return count;
    }

    private static ItemStack makeIcon(Material material, String name, String... loreLines) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(TextUtil.color(name));
            List<Component> lore = new ArrayList<>();
            for (String line : loreLines) {
                lore.add(TextUtil.color(line));
            }
            meta.lore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    private void giveSafe(Player player, ItemStack item) {
        if (item == null) {
            return;
        }
        var overflow = player.getInventory().addItem(item);
        for (ItemStack rem : overflow.values()) {
            player.getWorld().dropItemNaturally(player.getLocation(), rem);
        }
    }

    private String formatBossSchedule() {
        List<Integer> hours = plugin.getConfig().getIntegerList("boss.auto-schedule.hours");
        int minute = plugin.getConfig().getInt("boss.auto-schedule.minute", 0);
        if (hours.isEmpty()) {
            return "12:00 • 15:00 • 19:00 • 21:00";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < hours.size(); i++) {
            if (i > 0) sb.append(" • ");
            sb.append(String.format("%02d:%02d", hours.get(i), minute));
        }
        return sb.toString();
    }
}
