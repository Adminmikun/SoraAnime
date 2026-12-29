package com.soramc.anime.listener;

import com.soramc.anime.SoraAnimePlugin;
import com.soramc.anime.item.AnimeItemFactory;
import com.soramc.anime.model.AnimeSetType;
import com.soramc.anime.model.MaterialType;
import com.soramc.anime.model.NarutoWeaponType;
import com.soramc.anime.util.TextUtil;
import org.bukkit.Bukkit;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Monster;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.entity.Trident;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.persistence.PersistentDataType;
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
    private final NamespacedKey keyThrownKunai;
    private final Map<UUID, Long> broadcastCooldowns = new ConcurrentHashMap<>();
    private final Map<UUID, Long> recentKunaiVictims = new ConcurrentHashMap<>();

    public KillAnnouncementListener(SoraAnimePlugin plugin, AnimeItemFactory factory) {
        this.plugin = plugin;
        this.factory = factory;
        this.keyThrownKunai = new NamespacedKey(plugin, "thrown_kunai");
    }

    public void markKunaiHit(UUID victimId) {
        long now = System.currentTimeMillis();
        if (recentKunaiVictims.size() > 32) {
            recentKunaiVictims.entrySet().removeIf(e -> now > e.getValue());
        }
        recentKunaiVictims.put(victimId, now + 1500L);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        broadcastCooldowns.remove(id);
        recentKunaiVictims.remove(id);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerKill(PlayerDeathEvent event) {
        Player victim = event.getEntity();
        Player killer = victim.getKiller();
        if (killer == null || killer.equals(victim)) {
            return;
        }
        announceKill(killer, victim, victim.getName(), true);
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
        if (!plugin.getBossManager().isBossOrMinion(entity)) {
            String mobName = entity.customName() != null ? TextUtil.plain(entity.customName()) : entity.getType().name();
            announceKill(killer, entity, mobName, false);
        }
    }

    public void announceKill(Player killer, LivingEntity victim, String victimName, boolean broadcast) {
        String key = resolveKillKey(killer, victim);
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

    public String resolveKillKey(Player killer, LivingEntity victim) {
        // 1. Check thrown Kunai Phi Lôi Thần kill (works even if player threw last Kunai or switched slots!)
        if (victim != null) {
            Long expire = recentKunaiVictims.remove(victim.getUniqueId());
            if (expire != null && System.currentTimeMillis() <= expire) {
                return NarutoWeaponType.KUNAI_PHI_LOI_THAN.getId();
            }
            if (victim.getLastDamageCause() instanceof EntityDamageByEntityEvent dmgEvent
                    && dmgEvent.getDamager() instanceof Trident trident
                    && trident.getPersistentDataContainer().has(keyThrownKunai, PersistentDataType.BYTE)) {
                return NarutoWeaponType.KUNAI_PHI_LOI_THAN.getId();
            }
        }
        // 2. Check held weapon
        ItemStack hand = killer.getInventory().getItemInMainHand();
        if (factory.isInfinitySword(hand)) {
            return "infinity_sword";
        }
        NarutoWeaponType nw = factory.getNarutoWeapon(hand);
        if (nw != null) {
            return nw.getId();
        }
        // 3. Fallback to active Premium armor set
        AnimeSetType set = factory.getActivePremiumSet(killer);
        return set != null ? set.getId() : null;
    }
}
