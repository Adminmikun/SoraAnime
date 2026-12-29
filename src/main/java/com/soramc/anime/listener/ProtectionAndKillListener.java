package com.soramc.anime.listener;

import com.soramc.anime.SoraAnimePlugin;
import com.soramc.anime.model.MaterialType;
import com.soramc.anime.util.TextUtil;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.event.inventory.PrepareGrindstoneEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.ItemStack;

import java.util.concurrent.ThreadLocalRandom;

public final class ProtectionAndKillListener implements Listener {

    private final SoraAnimePlugin plugin;
    private long lastKillBroadcastMs = 0L;

    public ProtectionAndKillListener(SoraAnimePlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onCraft(PrepareItemCraftEvent e) {
        for (ItemStack s : e.getInventory().getMatrix()) {
            if (plugin.getItemFactory().isAnimeItem(s)) {
                e.getInventory().setResult(null);
                return;
            }
        }
    }

    @EventHandler
    public void onGrindstone(PrepareGrindstoneEvent e) {
        if (plugin.getItemFactory().isAnimeItem(e.getInventory().getUpperItem())
                || plugin.getItemFactory().isAnimeItem(e.getInventory().getLowerItem())) {
            e.setResult(null);
        }
    }

    @EventHandler
    public void onAnvil(PrepareAnvilEvent e) {
        if (plugin.getItemFactory().isAnimeItem(e.getInventory().getFirstItem())
                || plugin.getItemFactory().isAnimeItem(e.getInventory().getSecondItem())) {
            e.setResult(null);
        }
    }

    @EventHandler
    public void onMobDeath(EntityDeathEvent e) {
        if (e.getEntity() instanceof Monster && !plugin.getBossManager().isBossOrMinion(e.getEntity())) {
            if (!plugin.getConfig().getBoolean("mob-drops.enabled", true)) return;
            double chance = plugin.getConfig().getDouble("mob-drops.shard-chance", 0.14);
            if (ThreadLocalRandom.current().nextDouble() <= chance) {
                int min = plugin.getConfig().getInt("mob-drops.min-amount", 1);
                int max = plugin.getConfig().getInt("mob-drops.max-amount", 2);
                int amt = min + ThreadLocalRandom.current().nextInt(Math.max(1, max - min + 1));
                e.getDrops().add(plugin.getItemFactory().createMaterial(MaterialType.SHARD, amt));
            }
        }
    }

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent e) {
        Player victim = e.getEntity();
        plugin.getArmorEffectTask().removeDisplay(victim.getUniqueId());
        Player killer = victim.getKiller();
        if (killer != null && !killer.equals(victim)) {
            var sk = plugin.getItemFactory().getSkillItem(killer.getInventory().getItemInMainHand());
            if (sk != null) {
                long cd = plugin.getConfig().getLong("general.kill-broadcast-cooldown-seconds", 5L) * 1000L;
                long now = System.currentTimeMillis();
                if (now - lastKillBroadcastMs >= cd) {
                    lastKillBroadcastMs = now;
                    Bukkit.broadcast(TextUtil.color("&5[SoraAnime] &e" + killer.getName() + " &7đã hạ gục &f" + victim.getName() + " &7bằng " + sk.getDisplayName() + "&7!"));
                }
            }
        }
    }

    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent e) {
        plugin.getArmorEffectTask().removeDisplay(e.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        plugin.getArmorEffectTask().resetTitanScale(e.getPlayer());
        plugin.getCastleManager().rescueIfStrandedOnJoin(e.getPlayer());
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent e) {
        Location back = plugin.getCastleManager().consumeSavedReturn(e.getPlayer().getUniqueId());
        if (back != null) {
            e.setRespawnLocation(back);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        Player p = e.getPlayer();
        plugin.getArmorEffectTask().removeDisplay(p.getUniqueId());
        plugin.getArmorEffectTask().resetTitanScale(p);
        plugin.getSkillManager().clearCooldowns(p.getUniqueId());
        plugin.getCastleManager().returnPlayer(p);
    }
}
