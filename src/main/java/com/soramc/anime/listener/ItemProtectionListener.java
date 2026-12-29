package com.soramc.anime.listener;

import com.soramc.anime.SoraAnimePlugin;
import com.soramc.anime.item.AnimeItemFactory;
import com.soramc.anime.util.TextUtil;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.event.inventory.PrepareGrindstoneEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.inventory.PrepareSmithingEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.AnvilInventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

/**
 * Blocks dyeing, cauldron washing, renaming, smithing trim, and grindstone disenchanting on SoraAnime items,
 * while allowing normal enchanting via Enchanting Table and Anvil Enchanted Books.
 */
public final class ItemProtectionListener implements Listener {

    private final SoraAnimePlugin plugin;
    private final AnimeItemFactory factory;

    public ItemProtectionListener(SoraAnimePlugin plugin, AnimeItemFactory factory) {
        this.plugin = plugin;
        this.factory = factory;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onCraftDye(PrepareItemCraftEvent event) {
        for (ItemStack item : event.getInventory().getMatrix()) {
            if (factory.isAnimeItem(item)) {
                event.getInventory().setResult(null);
                return;
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onCauldronWash(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        Block block = event.getClickedBlock();
        if (block == null || block.getType() != Material.WATER_CAULDRON) {
            return;
        }
        ItemStack hand = event.getItem();
        if (factory.isAnimeItem(hand)) {
            event.setCancelled(true);
            event.getPlayer().sendMessage(TextUtil.color(plugin.prefix() + "&cKhông thể rửa hoặc đổi màu trang bị SoraAnime."));
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onSmithingTrim(PrepareSmithingEvent event) {
        for (ItemStack item : event.getInventory().getContents()) {
            if (factory.isAnimeItem(item)) {
                event.setResult(null);
                return;
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onGrindstone(PrepareGrindstoneEvent event) {
        for (ItemStack item : event.getInventory().getContents()) {
            if (factory.isAnimeItem(item)) {
                event.setResult(null);
                return;
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onAnvilPrepare(PrepareAnvilEvent event) {
        AnvilInventory inv = event.getInventory();
        ItemStack first = inv.getFirstItem();
        ItemStack second = inv.getSecondItem();
        ItemStack result = event.getResult();

        if (!factory.isAnimeItem(first) && !factory.isAnimeItem(second)) {
            return;
        }
        if (factory.isAnimeItem(second)) {
            event.setResult(null);
            return;
        }
        if (second == null || second.getType() == Material.AIR) {
            event.setResult(null);
            return;
        }
        if (second.getType() != Material.ENCHANTED_BOOK) {
            event.setResult(null);
            return;
        }

        if (result != null && first != null && first.hasItemMeta()) {
            ItemMeta firstMeta = first.getItemMeta();
            ItemMeta resMeta = result.getItemMeta();
            if (firstMeta != null && resMeta != null) {
                Component origName = firstMeta.displayName();
                resMeta.displayName(origName);
                result.setItemMeta(resMeta);
                event.setResult(result);
            }
        }
    }
}
