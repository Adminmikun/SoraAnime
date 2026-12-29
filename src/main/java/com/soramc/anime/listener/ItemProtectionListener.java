package com.soramc.anime.listener;

import com.soramc.anime.item.AnimeItemFactory;
import com.soramc.anime.model.NarutoWeaponType;
import org.bukkit.Material;
import org.bukkit.block.Crafter;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.CrafterCraftEvent;
import org.bukkit.event.enchantment.EnchantItemEvent;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.event.inventory.PrepareGrindstoneEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.inventory.PrepareSmithingEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.AnvilInventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

/**
 * Protects all SoraAnime armor pieces, weapons, and materials:
 * - Blocks dyeing (crafting table, 1.21 Crafter block, & cauldron washing)
 * - Blocks renaming via Anvil (allows Enchanted Books on armor/Coin weapons while preserving original name)
 * - Blocks ALL anvil & enchanting-table enchants on Kunai Phi Lôi Thần (prevents Riptide/Loyalty exploit)
 * - Blocks Armor Trim / Netherite upgrade via Smithing Table
 * - Blocks Grindstone disenchanting (prevents stripping OP enchants / free XP exploit)
 */
public final class ItemProtectionListener implements Listener {

    private final AnimeItemFactory factory;

    public ItemProtectionListener(AnimeItemFactory factory) {
        this.factory = factory;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onCraft(PrepareItemCraftEvent event) {
        for (ItemStack item : event.getInventory().getMatrix()) {
            if (factory.isAnimeItem(item)) {
                event.getInventory().setResult(null);
                return;
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onCrafterCraft(CrafterCraftEvent event) {
        if (event.getBlock().getState() instanceof Crafter crafter) {
            for (ItemStack item : crafter.getInventory().getContents()) {
                if (factory.isAnimeItem(item)) {
                    event.setCancelled(true);
                    return;
                }
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onCauldronWash(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || event.getClickedBlock() == null) {
            return;
        }
        Material blockType = event.getClickedBlock().getType();
        if (blockType != Material.WATER_CAULDRON && blockType != Material.CAULDRON) {
            return;
        }
        if (factory.isAnimeItem(event.getItem())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onSmithing(PrepareSmithingEvent event) {
        for (int i = 0; i < 3; i++) {
            ItemStack slot = event.getInventory().getItem(i);
            if (factory.isAnimeItem(slot)) {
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

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onEnchantTable(EnchantItemEvent event) {
        if (factory.isAnimeItem(event.getItem())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onAnvilPrepare(PrepareAnvilEvent event) {
        AnvilInventory inv = event.getInventory();
        ItemStack first = inv.getItem(0);
        ItemStack second = inv.getItem(1);

        boolean firstAnime = factory.isAnimeItem(first);
        boolean secondAnime = factory.isAnimeItem(second);
        if (!firstAnime && !secondAnime) {
            return;
        }

        // Disallow combining two anime items or putting anime item in second slot
        if (secondAnime || first == null) {
            event.setResult(null);
            return;
        }

        // Block all anvil operations on throwable Kunai (prevents Riptide/Loyalty/Channeling abuse)
        if (factory.getNarutoWeapon(first) == NarutoWeaponType.KUNAI_PHI_LOI_THAN) {
            event.setResult(null);
            return;
        }

        // Block rename-only operations or non-book second items
        if (second == null || second.getType() != Material.ENCHANTED_BOOK) {
            event.setResult(null);
            return;
        }

        // Allow enchanting via Enchanted Book, but force original displayName to prevent renaming
        ItemStack result = event.getResult();
        if (result != null && first.hasItemMeta()) {
            ItemMeta firstMeta = first.getItemMeta();
            ItemMeta resMeta = result.getItemMeta();
            if (firstMeta != null && resMeta != null && firstMeta.hasDisplayName()) {
                resMeta.displayName(firstMeta.displayName());
                result.setItemMeta(resMeta);
                event.setResult(result);
            }
        }
    }
}
