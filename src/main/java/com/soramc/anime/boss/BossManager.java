package com.soramc.anime.boss;

import com.soramc.anime.SoraAnimePlugin;
import com.soramc.anime.item.AnimeItemFactory;
import com.soramc.anime.model.BossType;
import com.soramc.anime.model.MaterialType;
import com.soramc.anime.model.SkillItemType;
import com.soramc.anime.util.TextUtil;
import com.soramc.anime.vfx.AnimeVfxEngine;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.WitherSkeleton;
import org.bukkit.entity.Zombie;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 7 Maximum-Power Anime Raid Bosses (base HP 5,000 - 10,000 per user request + 1,200/player).
 * Features bespoke 3D armor/scale, 3 fierce phases, true damage, anti-cheese blink,
 * minion waves, VN-timezone auto-schedule + despawn timer, clean BossBar serialization,
 * projectile damage attribution, and Infinity Castle phase 3 drop for Ác Ma Vô Hạn Thành!
 */
public final class BossManager implements Listener {

    private final SoraAnimePlugin plugin;
    private final NamespacedKey bossKey;
    private final NamespacedKey minionKey;
    private final Map<UUID, Double> damageMap = new ConcurrentHashMap<>();
    private final List<LivingEntity> minions = new ArrayList<>();

    private LivingEntity activeBoss;
    private BossType activeType;
    private BossBar bossBar;
    private int phase = 1;
    private long spawnTimeMs = 0L;
    private BukkitRunnable aiTask;
    private BukkitRunnable scheduleTask;
    private int lastScheduledSlot = -1;
    private double maxHp = 5000.0;

    public BossManager(SoraAnimePlugin plugin) {
        this.plugin = plugin;
        this.bossKey = new NamespacedKey(plugin, "raid_boss");
        this.minionKey = new NamespacedKey(plugin, "raid_minion");
    }

    public void startAutoScheduler() {
        if (scheduleTask != null) scheduleTask.cancel();
        scheduleTask = new BukkitRunnable() {
            @Override
            public void run() {
                if (!plugin.getConfig().getBoolean("boss.auto-schedule.enabled", true)) return;
                if (hasActiveBoss()) return;
                String tz = plugin.getConfig().getString("general.timezone", "Asia/Ho_Chi_Minh");
                ZoneId zone;
                try {
                    zone = ZoneId.of(tz);
                } catch (Exception ex) {
                    zone = ZoneId.of("Asia/Ho_Chi_Minh");
                }
                ZonedDateTime now = ZonedDateTime.now(zone);
                List<Integer> hours = plugin.getConfig().getIntegerList("boss.auto-schedule.hours");
                int targetMin = plugin.getConfig().getInt("boss.auto-schedule.minute", 0);
                if (!hours.contains(now.getHour()) || now.getMinute() != targetMin) return;
                int slot = now.getDayOfYear() * 10000 + now.getHour() * 100 + now.getMinute();
                if (slot == lastScheduledSlot) return;
                lastScheduledSlot = slot;

                String worldName = plugin.getConfig().getString("boss.spawn.world", "world");
                World w = Bukkit.getWorld(worldName);
                if (w == null) return;
                Location loc = new Location(
                        w,
                        plugin.getConfig().getDouble("boss.spawn.x", 0.5),
                        plugin.getConfig().getDouble("boss.spawn.y", 80.0),
                        plugin.getConfig().getDouble("boss.spawn.z", 0.5)
                );
                BossType[] types = BossType.values();
                BossType pick = types[ThreadLocalRandom.current().nextInt(types.length)];
                spawnBoss(pick, loc);
            }
        };
        scheduleTask.runTaskTimer(plugin, 20L * 20L, 20L * 20L);
    }

    public void stopAutoScheduler() {
        if (scheduleTask != null) {
            scheduleTask.cancel();
            scheduleTask = null;
        }
    }

    private String bossName(BossType type) {
        return plugin.getConfig().getString("boss.types." + type.getId() + ".name", bossName(type));
    }

    private static String toBossBarTitle(String ampText) {
        return LegacyComponentSerializer.legacySection().serialize(TextUtil.color(ampText));
    }

    public boolean spawnBoss(BossType type, Location loc) {
        killActiveBoss(false);
        World w = loc.getWorld();
        if (w == null) return false;

        int nearby = (int) w.getPlayers().stream().filter(pl -> pl.getLocation().distanceSquared(loc) <= 45.0 * 45.0).count();
        double baseHp = plugin.getConfig().getDouble("boss.types." + type.getId() + ".base-hp", type.getDefaultBaseHp());
        double scalePerPlayer = plugin.getConfig().getDouble("boss.hp-scale-per-player", 1200.0);
        this.maxHp = baseHp + (Math.max(0, nearby - 1) * scalePerPlayer);
        double scale = plugin.getConfig().getDouble("boss.types." + type.getId() + ".scale", type.getDefaultScale());
        double atk = plugin.getConfig().getDouble("boss.types." + type.getId() + ".attack-damage", type.getDefaultAttack());

        this.activeType = type;
        this.phase = 1;
        this.spawnTimeMs = System.currentTimeMillis();
        this.damageMap.clear();

        this.activeBoss = w.spawn(loc, WitherSkeleton.class, b -> {
            b.customName(TextUtil.color(bossName(type) + " &8[&cPha 1&8]"));
            b.setCustomNameVisible(true);
            b.setRemoveWhenFarAway(false);
            b.setPersistent(false);
            b.getPersistentDataContainer().set(bossKey, PersistentDataType.STRING, type.getId());
            setAttr(b, Attribute.MAX_HEALTH, maxHp);
            b.setHealth(maxHp);
            setAttr(b, Attribute.ATTACK_DAMAGE, atk);
            setAttr(b, Attribute.MOVEMENT_SPEED, type == BossType.BLUELOCK_EGOIST ? 0.40 : 0.33);
            setAttr(b, Attribute.KNOCKBACK_RESISTANCE, 0.85);
            setAttr(b, Attribute.SCALE, scale);
            for (EquipmentSlot slot : type.getArmorSet().getSlots()) {
                var piece = plugin.getItemFactory().createArmorPiece(type.getArmorSet(), slot, true);
                if (piece == null) continue;
                switch (slot) {
                    case HEAD -> b.getEquipment().setHelmet(piece);
                    case CHEST -> b.getEquipment().setChestplate(piece);
                    case LEGS -> b.getEquipment().setLeggings(piece);
                    case FEET -> b.getEquipment().setBoots(piece);
                    default -> {
                    }
                }
            }
            b.getEquipment().setItemInMainHand(plugin.getItemFactory().createSkillItem(
                    type == BossType.INFINITY_DEMON ? SkillItemType.NHAT_LUAN_DAO : SkillItemType.GAY_LUC_DAO
            ));
        });

        this.bossBar = Bukkit.createBossBar(
                toBossBarTitle(bossName(type) + " &7(" + (int) maxHp + " HP)"),
                type.getBarColor(),
                BarStyle.SEGMENTED_10
        );
        bossBar.setProgress(1.0);
        for (Player pl : w.getPlayers()) {
            bossBar.addPlayer(pl);
        }

        Bukkit.broadcast(TextUtil.color("&5[SoraAnime] &c&lCẢNH BÁO RAID BOSS! " + bossName(type) + " &eđã giáng lâm (" + (int) maxHp + " HP)!"));
        w.strikeLightningEffect(loc);
        startAiLoop();
        return true;
    }

    private void startAiLoop() {
        if (aiTask != null) aiTask.cancel();
        aiTask = new BukkitRunnable() {
            int ticks = 0;
            @Override public void run() {
                if (activeBoss == null || activeBoss.isDead() || !activeBoss.isValid()) {
                    cleanupBoss();
                    cancel();
                    return;
                }
                long despawnMs = plugin.getConfig().getLong("boss.despawn-minutes", 20L) * 60_000L;
                if (despawnMs > 0 && System.currentTimeMillis() - spawnTimeMs >= despawnMs) {
                    Bukkit.broadcast(TextUtil.color("&5[SoraAnime] " + bossName(activeType) + " &eđã rút lui sau thời gian chờ!"));
                    plugin.getCastleManager().returnBossPlayersOnly();
                    killActiveBoss(false);
                    cancel();
                    return;
                }
                ticks += 20;
                double ratio = Math.max(0.0, Math.min(1.0, activeBoss.getHealth() / maxHp));
                bossBar.setProgress(ratio);
                bossBar.setTitle(toBossBarTitle(bossName(activeType) + " &8• &ePha " + phase + " &8• &c" + (int) activeBoss.getHealth() + "/" + (int) maxHp + " HP"));
                World bw = activeBoss.getWorld();
                for (Player existing : List.copyOf(bossBar.getPlayers())) {
                    if (!existing.isOnline() || !existing.getWorld().equals(bw)) {
                        bossBar.removePlayer(existing);
                    }
                }
                for (Player pl : bw.getPlayers()) {
                    if (!bossBar.getPlayers().contains(pl)) bossBar.addPlayer(pl);
                }

                // Phase transitions
                if (phase == 1 && ratio <= 0.65) {
                    phase = 2;
                    activeBoss.customName(TextUtil.color(bossName(activeType) + " &8[&6Pha 2 • Cuồng Nộ&8]"));
                    activeBoss.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 20 * 600, 1));
                    spawnMinions(3);
                    Bukkit.broadcast(TextUtil.color("&5[SoraAnime] " + bossName(activeType) + " &6đã bước vào &lPha 2 Cuồng Nộ&6!"));
                } else if (phase == 2 && ratio <= 0.30) {
                    phase = 3;
                    activeBoss.customName(TextUtil.color(bossName(activeType) + " &8[&4&lPha 3 • Hủy Diệt&8]"));
                    setAttr(activeBoss, Attribute.KNOCKBACK_RESISTANCE, 1.0);
                    spawnMinions(3);
                    triggerPhase3Ultimate();
                }

                // Anti-cheese blink if nearest survival player is camping high up or far away
                Player target = findNearestPlayer(activeBoss.getLocation(), 38.0);
                if (target == null) return;
                if (target.getLocation().getY() - activeBoss.getLocation().getY() > 3.5 || target.getLocation().distanceSquared(activeBoss.getLocation()) > 225.0) {
                    plugin.getVfx().drawJaggedLightning(activeBoss.getLocation(), target.getLocation(), Color.fromRGB(255, 65, 65), 6);
                    activeBoss.teleport(target.getLocation().add(1.5, 0, 1.5));
                }

                // Signature thematic attacks every 4 seconds (3s in phase 3)
                int interval = phase == 3 ? 60 : 80;
                if (ticks % interval == 0) {
                    castBossSignatureSkill(target);
                }
            }
        };
        aiTask.runTaskTimer(plugin, 20L, 20L);
    }

    private void castBossSignatureSkill(Player target) {
        Location bLoc = activeBoss.getLocation();
        double trueDmg = plugin.getConfig().getDouble("boss.types." + activeType.getId() + ".true-damage", activeType.getDefaultTrueDmg());
        // Red telegraph warning ring
        plugin.getVfx().drawRing(bLoc, 8.0, 36, Color.fromRGB(255, 35, 35), 1.45f, Particle.FLAME, true);
        bLoc.getWorld().playSound(bLoc, Sound.ENTITY_WARDEN_SONIC_BOOM, 1.6f, 0.7f);

        new BukkitRunnable() {
            @Override public void run() {
                if (activeBoss == null || activeBoss.isDead() || !activeBoss.isValid()) return;
                Location c = activeBoss.getLocation();
                Vector fallback = AnimeVfxEngine.safeNorm(c.getDirection(), new Vector(0, 0, 1));
                Vector d = (target != null && target.isOnline() && target.getWorld().equals(c.getWorld()))
                        ? AnimeVfxEngine.safeDir(c, target.getLocation(), fallback)
                        : fallback;
                switch (activeType) {
                    case CURSED_LORD -> {
                        plugin.getVfx().drawFibonacciSphere(c.clone().add(0, 2.2, 0).add(d.clone().multiply(3.0)), 2.8, 42, Color.fromRGB(165, 55, 255), 1.55f, true);
                        plugin.getVfx().drawDoubleHelix(c.clone().add(0, 1.6, 0), d, 20.0, 1.4, Color.fromRGB(55, 195, 255), Color.fromRGB(240, 45, 70));
                    }
                    case COLOSSAL_TITAN -> {
                        plugin.getVfx().drawRing(c, 10.0, 48, Color.fromRGB(245, 245, 255), 1.7f, Particle.CLOUD, true);
                        c.getWorld().playSound(c, Sound.ENTITY_GENERIC_EXPLODE, 2.0f, 0.5f);
                    }
                    case INFINITY_DEMON -> plugin.getVfx().drawSlashArc(c.clone().add(0, 1.5, 0), d, 6.5, 340, 36, 0.25, Color.fromRGB(235, 35, 45), 1.6f, Particle.FLAME);
                    case METEOR_TITAN -> plugin.getVfx().drawMachCone(c.clone().add(0, 1.6, 0), d, 20.0, 9, Color.fromRGB(255, 145, 35));
                    case BUTLER_SHADOW -> plugin.getVfx().drawClockFace(c, 8.5, System.currentTimeMillis() * 0.004, Color.fromRGB(255, 205, 65), Color.WHITE);
                    case SHINOBI_LORD -> {
                        plugin.getVfx().drawRing(c, 9.0, 44, Color.fromRGB(220, 40, 255), 1.6f, Particle.END_ROD, true);
                        c.getWorld().spawnParticle(Particle.SONIC_BOOM, c.clone().add(0, 1.5, 0), 1, 0, 0, 0, 0, null, true);
                    }
                    case BLUELOCK_EGOIST -> plugin.getVfx().drawDoubleHelix(c.clone().add(0, 1.4, 0), d, 18.0, 1.1, Color.fromRGB(45, 195, 255), Color.fromRGB(255, 65, 65));
                }
                for (Player pl : c.getWorld().getPlayers()) {
                    if (pl.getGameMode() == GameMode.CREATIVE || pl.getGameMode() == GameMode.SPECTATOR) continue;
                    if (pl.getLocation().distanceSquared(c) <= 81.0 && !pl.isDead()) {
                        pl.setHealth(Math.max(0.5, pl.getHealth() - trueDmg));
                        pl.damage(phase == 3 ? 28.0 : 18.0, activeBoss);
                        Vector kb = AnimeVfxEngine.safeDir(c, pl.getLocation(), d);
                        pl.setVelocity(kb.multiply(0.8).setY(0.45));
                    }
                }
            }
        }.runTaskLater(plugin, 20L);
    }

    private void triggerPhase3Ultimate() {
        Bukkit.broadcast(TextUtil.color("&4&l[TUYỆT KỸ] " + bossName(activeType) + " &cđã kích hoạt &lPha 3 Hủy Diệt&c!"));
        if (activeType == BossType.INFINITY_DEMON && plugin.getCastleManager().isAvailable()) {
            List<Player> nearby = activeBoss.getWorld().getPlayers().stream()
                    .filter(p -> p.getLocation().distanceSquared(activeBoss.getLocation()) <= 40.0 * 40.0)
                    .toList();
            int secs = plugin.getConfig().getInt("infinity-castle.boss-duration-seconds", 45);
            plugin.getCastleManager().dropPlayersIntoCastle(nearby, secs, "Ác Ma Vô Hạn Thành • Pha 3!", true);
            Location center = plugin.getCastleManager().getCastleCenter();
            if (center != null) {
                activeBoss.teleport(center);
            }
        }
    }

    private void spawnMinions(int count) {
        int maxM = plugin.getConfig().getInt("boss.max-minions", 6);
        minions.removeIf(e -> !e.isValid() || e.isDead());
        int toSpawn = Math.min(count, Math.max(0, maxM - minions.size()));
        for (int i = 0; i < toSpawn; i++) {
            Location l = activeBoss.getLocation().clone().add((Math.random() - 0.5) * 6, 0, (Math.random() - 0.5) * 6);
            Zombie m = l.getWorld().spawn(l, Zombie.class, z -> {
                z.customName(TextUtil.color("&cĐệ Tử " + bossName(activeType)));
                z.setCustomNameVisible(true);
                z.setPersistent(false);
                z.getPersistentDataContainer().set(minionKey, PersistentDataType.BYTE, (byte) 1);
                setAttr(z, Attribute.MAX_HEALTH, 220.0);
                z.setHealth(220.0);
                z.getEquipment().setHelmet(new org.bukkit.inventory.ItemStack(Material.IRON_HELMET));
            });
            minions.add(m);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onBossDamaged(EntityDamageByEntityEvent event) {
        if (activeBoss == null || !event.getEntity().equals(activeBoss)) return;
        double cap = plugin.getConfig().getDouble("boss.max-damage-per-hit", 45.0);
        if (event.getDamage() > cap) {
            event.setDamage(cap);
        }
        Player attacker = null;
        if (event.getDamager() instanceof Player p) {
            attacker = p;
        } else if (event.getDamager() instanceof Projectile proj && proj.getShooter() instanceof Player p) {
            attacker = p;
        }
        if (attacker != null) {
            damageMap.merge(attacker.getUniqueId(), event.getFinalDamage(), Double::sum);
        }
    }

    @EventHandler
    public void onBossDeath(EntityDeathEvent event) {
        if (activeBoss == null || !event.getEntity().equals(activeBoss)) return;
        event.getDrops().clear();
        double minDmg = plugin.getConfig().getDouble("boss.min-participation-damage", 80.0);
        List<Map.Entry<UUID, Double>> board = new ArrayList<>(damageMap.entrySet());
        board.sort(Map.Entry.comparingByValue(Comparator.reverseOrder()));

        int rank = 1;
        for (Map.Entry<UUID, Double> e : board) {
            Player p = Bukkit.getPlayer(e.getKey());
            if (p != null && e.getValue() >= minDmg) {
                int crystals = rank == 1 ? 8 : (rank <= 3 ? 5 : 3);
                int emblems = rank == 1 ? 3 : (rank <= 3 ? 2 : 1);
                AnimeItemFactory.giveOrDrop(p, plugin.getItemFactory().createMaterial(MaterialType.CRYSTAL, crystals));
                AnimeItemFactory.giveOrDrop(p, plugin.getItemFactory().createMaterial(MaterialType.EMBLEM, emblems));
                p.sendMessage(TextUtil.color("&5[SoraAnime] &aHạng #" + rank + " sát thương Boss! Nhận &b" + crystals + " Tinh Thạch &a+ &6" + emblems + " Huy Hiệu&a!"));
                rank++;
            }
        }
        Bukkit.broadcast(TextUtil.color("&5[SoraAnime] " + bossName(activeType) + " &ađã bị đánh bại!"));
        plugin.getCastleManager().returnBossPlayersOnly();
        cleanupBoss();
    }

    public boolean isBossOrMinion(Entity e) {
        if (e == null) return false;
        return e.getPersistentDataContainer().has(bossKey, PersistentDataType.STRING)
                || e.getPersistentDataContainer().has(minionKey, PersistentDataType.BYTE);
    }

    public boolean isColossalTitan(Entity e) {
        if (e == null) return false;
        String id = e.getPersistentDataContainer().get(bossKey, PersistentDataType.STRING);
        return BossType.COLOSSAL_TITAN.getId().equals(id);
    }

    public BossType getActiveType() { return activeType; }
    public boolean hasActiveBoss() { return activeBoss != null && !activeBoss.isDead(); }

    public void killActiveBoss(boolean announce) {
        if (announce && activeType != null) {
            Bukkit.broadcast(TextUtil.color("&5[SoraAnime] &eAdmin đã thu hồi " + bossName(activeType)));
        }
        if (activeBoss != null && activeBoss.isValid()) activeBoss.remove();
        cleanupBoss();
    }

    private void cleanupBoss() {
        if (aiTask != null) aiTask.cancel();
        aiTask = null;
        if (bossBar != null) bossBar.removeAll();
        bossBar = null;
        for (LivingEntity m : minions) {
            if (m != null && m.isValid()) m.remove();
        }
        minions.clear();
        activeBoss = null;
        activeType = null;
    }

    private Player findNearestPlayer(Location loc, double maxDist) {
        Player best = null;
        double bestSq = maxDist * maxDist;
        for (Player p : loc.getWorld().getPlayers()) {
            if (p.isDead() || p.getGameMode() == GameMode.CREATIVE || p.getGameMode() == GameMode.SPECTATOR) continue;
            double sq = p.getLocation().distanceSquared(loc);
            if (sq < bestSq) {
                bestSq = sq;
                best = p;
            }
        }
        return best;
    }

    private static void setAttr(LivingEntity e, Attribute a, double v) {
        AttributeInstance inst = e.getAttribute(a);
        if (inst != null) inst.setBaseValue(v);
    }
}
