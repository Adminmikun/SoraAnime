package com.soramc.anime.gui;

import com.soramc.anime.SoraAnimePlugin;
import com.soramc.anime.item.AnimeItemFactory;
import com.soramc.anime.model.AnimeSetType;
import com.soramc.anime.model.KunaiType;
import com.soramc.anime.model.SkillItemType;
import com.soramc.anime.util.TextUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Clean cross-play Chest GUI (/anime) for Coin & Vault purchases (free-grind trading is on the Villager NPC).
 * Uses typed MenuHolder (InventoryHolder) and safe giveOrDrop so items are never silently lost.
 */
public final class AnimeMenuManager implements Listener {

    private enum Page { MAIN, ARMOR, KUNAI, SKILLS }

    private static final class MenuHolder implements InventoryHolder {
        final Page page;
        final Map<Integer, Object> slotMap = new HashMap<>();
        Inventory inventory;

        MenuHolder(Page page) {
            this.page = page;
        }

        @Override
        public Inventory getInventory() {
            return inventory;
        }
    }

    private final SoraAnimePlugin plugin;

    public AnimeMenuManager(SoraAnimePlugin plugin) {
        this.plugin = plugin;
    }

    public void openMain(Player p) {
        MenuHolder holder = new MenuHolder(Page.MAIN);
        Inventory inv = Bukkit.createInventory(holder, 27, TextUtil.color("&5&lSoraAnime v2.0 &8• &eCửa Hàng"));
        holder.inventory = inv;
        fillGlass(inv);
        inv.setItem(10, icon(Material.NETHERITE_CHESTPLATE, "&6&lGiáp Anime 3D (Bản Coin)",
                "&7▪ Đủ 16 bộ (11 bộ có sẵn model 3D gốc)", "&a▪ Mua trọn bộ tặng kèm Item Kỹ Năng!"));
        inv.setItem(12, icon(Material.TRIDENT, "&c&lKho 10 Kunai 3D (Vault)",
                "&7▪ Mua 16 cây/lần bằng tiền cày chay", "&f▪ Thường, Bùa Nổ, Phi Lôi Thần, Lôi Độn..."));
        inv.setItem(14, icon(Material.GOLDEN_SWORD, "&e&lVũ Khí & Item Kỹ Năng",
                "&7▪ Nhật Luân Vô Hạn Đao (Vô Hạn Thành thật)", "&7▪ Song Kiếm ODM, 5 Vũ khí Naruto..."));
        inv.setItem(16, icon(Material.VILLAGER_SPAWN_EGG, "&a&lĐổi Đồ Cày Chay Tại NPC",
                "&7▪ Tới gặp &cThợ Rèn Diệt Quỷ &7cầm kiếm", "&7▪ Click chuột phải để giao dịch nguyên liệu!"));
        p.openInventory(inv);
    }

    public void openArmorShop(Player p) {
        MenuHolder holder = new MenuHolder(Page.ARMOR);
        Inventory inv = Bukkit.createInventory(holder, 27, TextUtil.color("&5&lGiáp Anime 3D &8• &eBản Coin"));
        holder.inventory = inv;
        fillGlass(inv);
        int slot = 0;
        for (AnimeSetType set : AnimeSetType.values()) {
            if (slot >= 18) break;
            int price = getArmorPrice(set);
            ItemStack item = plugin.getItemFactory().createArmorPiece(set, EquipmentSlot.CHEST, true);
            ItemMeta meta = item.getItemMeta();
            meta.displayName(TextUtil.color(set.getColorPrefix() + set.getDisplayName() + " &e(" + price + " Coin)"));
            meta.lore(List.of(
                    TextUtil.color("&a▪ Trọn bộ " + set.getPieceCount() + " món Bản Mua + &eItem Kỹ Năng"),
                    TextUtil.color(set.hasUserModel() ? "&b▪ Đã gắn sẵn Model 3D gốc" : "&7▪ Chờ bạn gửi model 3D riêng"),
                    TextUtil.color("&e▸ Bấm để mua (" + price + " Coin)")
            ));
            item.setItemMeta(meta);
            inv.setItem(slot, item);
            holder.slotMap.put(slot, set);
            slot++;
        }
        inv.setItem(22, icon(Material.ARROW, "&f&lQuay lại"));
        p.openInventory(inv);
    }

    public void openKunaiShop(Player p) {
        MenuHolder holder = new MenuHolder(Page.KUNAI);
        Inventory inv = Bukkit.createInventory(holder, 27, TextUtil.color("&4&lKho 10 Kunai 3D &8• &aVault"));
        holder.inventory = inv;
        fillGlass(inv);
        int packAmt = plugin.getConfig().getInt("kunai-vault-prices.pack-amount", 16);
        int slot = 1;
        for (KunaiType k : KunaiType.values()) {
            double price = plugin.getConfig().getDouble("kunai-vault-prices." + k.getId(), k.getDefaultVaultPrice());
            ItemStack item = plugin.getItemFactory().createKunai(k, packAmt);
            ItemMeta meta = item.getItemMeta();
            meta.lore(List.of(
                    TextUtil.color("&7▪ " + k.getDescription()),
                    TextUtil.color("&e▪ Giá: &a" + TextUtil.formatMoney(price) + " &7(" + packAmt + " cây)"),
                    TextUtil.color("&e▸ Bấm để mua bằng tiền Vault")
            ));
            item.setItemMeta(meta);
            inv.setItem(slot, item);
            holder.slotMap.put(slot, k);
            slot = (slot == 7) ? 10 : slot + 1;
        }
        inv.setItem(22, icon(Material.ARROW, "&f&lQuay lại"));
        p.openInventory(inv);
    }

    public void openSkillShop(Player p) {
        MenuHolder holder = new MenuHolder(Page.SKILLS);
        Inventory inv = Bukkit.createInventory(holder, 27, TextUtil.color("&b&lVũ Khí & Item Kỹ Năng"));
        holder.inventory = inv;
        fillGlass(inv);
        int slot = 0;
        for (SkillItemType sk : SkillItemType.values()) {
            if (slot >= 18) break;
            int price = plugin.getConfig().getInt("prices-coin." + sk.getId(), plugin.getConfig().getInt("prices-coin.skill_item_default", 49));
            ItemStack item = plugin.getItemFactory().createSkillItem(sk);
            ItemMeta meta = item.getItemMeta();
            meta.displayName(TextUtil.color(sk.getDisplayName() + " &e(" + price + " Coin)"));
            meta.lore(List.of(
                    TextUtil.color("&8&o" + sk.getTagline()),
                    TextUtil.color(sk.getControlLine()),
                    TextUtil.color("&e▸ Bấm để mua (" + price + " Coin)")
            ));
            item.setItemMeta(meta);
            inv.setItem(slot, item);
            holder.slotMap.put(slot, sk);
            slot++;
        }
        inv.setItem(22, icon(Material.ARROW, "&f&lQuay lại"));
        p.openInventory(inv);
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player p)) return;
        if (!(e.getInventory().getHolder() instanceof MenuHolder holder)) return;
        e.setCancelled(true);
        int slot = e.getRawSlot();
        if (slot < 0 || slot >= e.getInventory().getSize()) return;

        if (holder.page == Page.MAIN) {
            if (slot == 10) openArmorShop(p);
            else if (slot == 12) openKunaiShop(p);
            else if (slot == 14) openSkillShop(p);
            else if (slot == 16) {
                p.closeInventory();
                p.sendMessage(TextUtil.color("&5[SoraAnime] &eHãy gặp NPC &cThợ Rèn Diệt Quỷ &eđể đổi đồ cày chay bằng nguyên liệu!"));
            }
            return;
        }
        if (slot == 22) {
            openMain(p);
            return;
        }
        Object mapped = holder.slotMap.get(slot);
        if (mapped == null) return;

        if (holder.page == Page.ARMOR && mapped instanceof AnimeSetType set) {
            int price = getArmorPrice(set);
            if (!plugin.getHookManager().takeCoins(p, price)) {
                p.sendMessage(TextUtil.color("&5[SoraAnime] &cBạn không đủ &e" + price + " Coin&c!"));
                return;
            }
            for (EquipmentSlot es : set.getSlots()) {
                AnimeItemFactory.giveOrDrop(p, plugin.getItemFactory().createArmorPiece(set, es, true));
            }
            SkillItemType paired = SkillItemType.fromId(set.getPairedSkillItemId());
            if (paired != null) {
                AnimeItemFactory.giveOrDrop(p, plugin.getItemFactory().createSkillItem(paired));
            }
            p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.3f);
            p.sendMessage(TextUtil.color("&5[SoraAnime] &aĐã mua trọn bộ " + set.getColorPrefix() + set.getDisplayName() + " &a+ kèm Item Kỹ Năng!"));
        } else if (holder.page == Page.KUNAI && mapped instanceof KunaiType k) {
            double price = plugin.getConfig().getDouble("kunai-vault-prices." + k.getId(), k.getDefaultVaultPrice());
            int packAmt = Math.max(1, Math.min(16, plugin.getConfig().getInt("kunai-vault-prices.pack-amount", 16)));
            if (!plugin.getHookManager().withdrawVault(p, price)) {
                p.sendMessage(TextUtil.color("&5[SoraAnime] &cBạn không đủ &a" + TextUtil.formatMoney(price) + "&c!"));
                return;
            }
            AnimeItemFactory.giveOrDrop(p, plugin.getItemFactory().createKunai(k, packAmt));
            p.playSound(p.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f, 1.3f);
            p.sendMessage(TextUtil.color("&5[SoraAnime] &aĐã mua &e" + packAmt + "x " + k.getDisplayName() + "&a!"));
        } else if (holder.page == Page.SKILLS && mapped instanceof SkillItemType sk) {
            int price = plugin.getConfig().getInt("prices-coin." + sk.getId(), plugin.getConfig().getInt("prices-coin.skill_item_default", 49));
            if (!plugin.getHookManager().takeCoins(p, price)) {
                p.sendMessage(TextUtil.color("&5[SoraAnime] &cBạn không đủ &e" + price + " Coin&c!"));
                return;
            }
            AnimeItemFactory.giveOrDrop(p, plugin.getItemFactory().createSkillItem(sk));
            p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.3f);
            p.sendMessage(TextUtil.color("&5[SoraAnime] &aĐã mua " + sk.getDisplayName() + "&a!"));
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent e) {
        if (e.getInventory().getHolder() instanceof MenuHolder) {
            e.setCancelled(true);
        }
    }

    private int getArmorPrice(AnimeSetType set) {
        String key = "prices-coin." + set.getId();
        if (plugin.getConfig().contains(key)) {
            return plugin.getConfig().getInt(key, 99);
        }
        String legacyKey = "prices-coin." + set.getId().replaceFirst("^anime_", "armor_");
        return plugin.getConfig().getInt(legacyKey, 99);
    }

    private void fillGlass(Inventory inv) {
        ItemStack glass = icon(Material.GRAY_STAINED_GLASS_PANE, " ");
        for (int i = 0; i < inv.getSize(); i++) inv.setItem(i, glass);
    }

    private ItemStack icon(Material m, String name, String... lore) {
        ItemStack s = new ItemStack(m);
        ItemMeta meta = s.getItemMeta();
        if (meta != null) {
            meta.displayName(TextUtil.color(name));
            if (lore.length > 0) {
                meta.lore(java.util.Arrays.stream(lore).map(TextUtil::color).toList());
            }
            s.setItemMeta(meta);
        }
        return s;
    }
}
