package com.soramc.anime.listener;

import com.soramc.anime.SoraAnimePlugin;
import com.soramc.anime.item.AnimeItemFactory;
import com.soramc.anime.model.AnimeSetType;
import com.soramc.anime.model.MaterialType;
import com.soramc.anime.util.TextUtil;
import org.bukkit.Bukkit;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.inventory.ItemStack;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Handles pure-Vietnamese per-set kill announcements (Premium sets & Nhật Luân Vô Hạn Đao)
 * and Mảnh Linh Lực mob drops.
 */
public final class KillAnnouncementListener implements Listener {

    private final SoraAnimePlugin plugin;
    private final AnimeItemFactory factory;
    private final Map<UUID, Long> broadcastCooldowns = new ConcurrentHashMap<>();

    public KillAnnouncementListener(SoraAnimePlugin plugin, AnimeItemFactory factory) {
        this.plugin = plugin;
        this.factory = factory;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerKill(PlayerDeathEvent event) {
        Player victim = event.getEntity();
        Player killer = victim.getKiller();
        if (killer == null || killer.equals(victim)) {
            return;
        }
        announceKill(killer, victim.getName(), true);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEntityKill(EntityDeathEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity instanceof Player) {
            return;
        }
        Player killer = entity.getKiller();
        if (killer == null) {
            return;
        }

        // Regular mob drop for Mảnh Linh Lực (excluding Raid Bosses & their minions)
        if (entity instanceof Monster && !plugin.getBossManager().isBossOrMinion(entity)) {
            if (plugin.getConfig().getBoolean("mob-drops.enabled", true)) {
                double chance = plugin.getConfig().getDouble("mob-drops.shard-chance", 0.12);
                if (ThreadLocalRandom.current().nextDouble() < chance) {
                    int min = Math.max(1, plugin.getConfig().getInt("mob-drops.min-amount", 1));
                    int max = Math.max(min, plugin.getConfig().getInt("mob-drops.max-amount", 2));
                    int amount = ThreadLocalRandom.current().nextInt(min, max + 1);
                    event.getDrops().add(factory.createMaterial(MaterialType.SHARD, amount));
                }
            }
        }

        // ActionBar kill message for normal mobs (Boss death broadcast is handled by BossManager)
        if (!plugin.getBossManager().isBoss(entity)) {
            String mobName = entity.customName() != null ? TextUtil.plain(entity.customName()) : entity.getType().name();
            announceKill(killer, mobName, false);
        }
    }

    public void announceKill(Player killer, String victimName, boolean broadcast) {
        String key = resolveKillKey(killer);
        if (key == null) {
            return;
        }
        String template = plugin.getConfig().getString("kill-announcements." + key);
        if (template == null || template.isBlank()) {
            return;
        }
        String formatted = template
                .replace("{attacker}", killer.getName())
                .replace("{victim}", victimName);

        if (broadcast) {
            long now = System.currentTimeMillis();
            long cdMs = plugin.getConfig().getLong("general.kill-broadcast-cooldown-seconds", 5) * 1000L;
            long last = broadcastCooldowns.getOrDefault(killer.getUniqueId(), 0L);
            if (now - last >= cdMs) {
                broadcastCooldowns.put(killer.getUniqueId(), now);
                Bukkit.broadcast(TextUtil.color(formatted));
            }
        } else {
            killer.sendActionBar(TextUtil.color(formatted));
        }
    }

    public String resolveKillKey(Player killer) {
        ItemStack hand = killer.getInventory().getItemInMainHand();
        if (factory.isInfinitySword(hand)) {
            return "infinity_sword";
        }
        AnimeSetType set = factory.getActivePremiumSet(killer);
        return set != null ? set.getId() : null;
    }
}
