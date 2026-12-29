package com.soramc.anime.boss;

import com.soramc.anime.SoraAnimePlugin;
import com.soramc.anime.item.AnimeItemFactory;
import com.soramc.anime.model.AnimeSetType;
import com.soramc.anime.model.ArmorTier;
import com.soramc.anime.model.MaterialType;
import com.soramc.anime.util.TextUtil;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.WitherSkeleton;
import org.bukkit.entity.Zombie;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;

import java.time.Duration;
import java.time.DateTimeException;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Manages the 3 ultra-OP Raid Bosses with a virtual HP pool (immune to Spigot's 2048 maxHealth cap),
 * 3-phase mechanics, true damage, damage cap, dynamic player-count HP scaling, and UTC+7 scheduling.
 */
public final class BossManager implements Listener {

    private static final List<String> BOSS_KEYS = List.of("cursed_lord", "infinity_demon", "meteor_titan");

    private final SoraAnimePlugin plugin;
    private final AnimeItemFactory factory;
    private final NamespacedKey keyBossRole;

    private LivingEntity activeBoss;
    private String activeBossKey;
    private String activeBossName;
    private String activeTop1Tag;
    private double activeTrueDamage;
    private double virtualBossMaxHp = 1.0;
    private double virtualBossHp = 0.0;
    private double entityMaxHp = 1000.0;
    private int currentPhase = 1;
    private long bossDespawnAtMs = 0L;
    private BossBar bossBar;

    private final Map<UUID, Double> damageMap = new ConcurrentHashMap<>();
    private final Set<UUID> activeMinions = ConcurrentHashMap.newKeySet();
    private BukkitTask aiTask;
    private BukkitTask scheduleTask;
    private int lastScheduledSlot = -1;

    public BossManager(SoraAnimePlugin plugin, AnimeItemFactory factory) {
        this.plugin = plugin;
        this.factory = factory;
        this.keyBossRole = new NamespacedKey(plugin, "boss_role");
    }

    public void startScheduler() {
        // Remove any leftover Boss/Minion entities from an unclean crash/restart
        for (World w : Bukkit.getWorlds()) {
            for (Entity e : w.getEntities()) {
                if (isBossOrMinion(e)) {
                    e.remove();
                }
            }
        }
        stopScheduler();
        scheduleTask = new BukkitRunnable() {
            @Override
            public void run() {
                if (!plugin.getConfig().getBoolean("boss.auto-schedule.enabled", true) || isBossAlive()) {
                    return;
                }
                ZoneId zone;
                try {
                    zone = ZoneId.of(plugin.getConfig().getString("general.timezone", "Asia/Ho_Chi_Minh"));
                } catch (DateTimeException ex) {
                    zone = ZoneId.of("Asia/Ho_Chi_Minh");
                }
                ZonedDateTime now = ZonedDateTime.now(zone);
                List<Integer> hours = plugin.getConfig().getIntegerList("boss.auto-schedule.hours");
                int targetMinute = plugin.getConfig().getInt("boss.auto-schedule.minute", 0);
                int slot = now.getDayOfYear() * 100 + now.getHour();
                if (hours.contains(now.getHour()) && now.getMinute() == targetMinute && slot != lastScheduledSlot) {
                    lastScheduledSlot = slot;
                    String randomKey = BOSS_KEYS.get(ThreadLocalRandom.current().nextInt(BOSS_KEYS.size()));
                    spawnBoss(randomKey, getConfiguredSpawn());
                }
            }
        }.runTaskTimer(plugin, 200L, 400L);
    }

    public void stopScheduler() {
        if (scheduleTask != null) {
            scheduleTask.cancel();
            scheduleTask = null;
        }
    }

    public boolean isBossAlive() {
        return activeBoss != null && !activeBoss.isDead() && activeBoss.isValid() && virtualBossHp > 0.0;
    }

    public boolean isBoss(Entity entity) {
        return entity != null && activeBoss != null && entity.getUniqueId().equals(activeBoss.getUniqueId());
    }

    public boolean isBossOrMinion(Entity entity) {
        return entity != null && entity.getPersistentDataContainer().has(keyBossRole, PersistentDataType.STRING);
    }

    public String getActiveBossName() {
        return isBossAlive() ? activeBossName : "Chưa xuất hiện";
    }

    public int getActiveBossHpInt() {
        return isBossAlive() ? (int) Math.ceil(virtualBossHp) : 0;
    }

    public Location getConfiguredSpawn() {
        String worldName = plugin.getConfig().getString("boss.spawn.world", "world");
        World world = Bukkit.getWorld(worldName);
        if (world == null && !Bukkit.getWorlds().isEmpty()) {
            world = Bukkit.getWorlds().get(0);
        }
        double x = plugin.getConfig().getDouble("boss.spawn.x", 0.5);
        double y = plugin.getConfig().getDouble("boss.spawn.y", 80.0);
        double z = plugin.getConfig().getDouble("boss.spawn.z", 0.5);
        return world != null ? new Location(world, x, y, z) : null;
    }

    public void setConfiguredSpawn(Location loc) {
        if (loc == null || loc.getWorld() == null) return;
        plugin.getConfig().set("boss.spawn.world", loc.getWorld().getName());
        plugin.getConfig().set("boss.spawn.x", Math.round(loc.getX() * 10.0) / 10.0);
        plugin.getConfig().set("boss.spawn.y", Math.round(loc.getY() * 10.0) / 10.0);
        plugin.getConfig().set("boss.spawn.z", Math.round(loc.getZ() * 10.0) / 10.0);
        plugin.saveConfig();
    }

    public boolean spawnBoss(String bossKey, Location loc) {
        if (loc == null || loc.getWorld() == null) {
            return false;
        }
        ConfigurationSection sec = plugin.getConfig().getConfigurationSection("boss.types." + bossKey);
        if (sec == null) {
            return false;
        }
        clearActiveBoss(false);

        String displayName = sec.getString("name", "&c&lTrùm Sự Kiện");
        double baseHp = sec.getDouble("base-hp", 7500.0);
        double attackDamage = sec.getDouble("attack-damage", 22.0);
        this.activeTrueDamage = sec.getDouble("true-damage", 4.5);
        double scale = sec.getDouble("scale", 1.55);
        String armorSetId = sec.getString("armor-set", "anime_gojo");
        this.activeTop1Tag = sec.getString("top1-tag", "huyen_thoai_anime");

        int nearbyPlayers = 0;
        for (Player p : loc.getWorld().getPlayers()) {
            if (!p.isDead()
                    && p.getGameMode() != GameMode.CREATIVE
                    && p.getGameMode() != GameMode.SPECTATOR
                    && p.getLocation().distanceSquared(loc) <= 1600.0) {
                nearbyPlayers++;
            }
        }
        double hpPerPlayer = plugin.getConfig().getDouble("boss.hp-scale-per-player", 800.0);
        double totalHp = Math.max(500.0, baseHp + Math.max(0, nearbyPlayers - 1) * hpPerPlayer);

        WitherSkeleton boss = (WitherSkeleton) loc.getWorld().spawnEntity(loc, EntityType.WITHER_SKELETON);
        boss.customName(TextUtil.color(displayName));
        boss.setCustomNameVisible(true);
        boss.setRemoveWhenFarAway(false);
        boss.setPersistent(true);
        boss.getPersistentDataContainer().set(keyBossRole, PersistentDataType.STRING, "boss");

        // Safe entity HP <= 1024 to NEVER trigger Spigot's 2048 maxHealth cap exception
        double safeEntityHp = Math.min(1024.0, totalHp);
        setAttr(boss, Attribute.MAX_HEALTH, safeEntityHp);
        AttributeInstance maxAttr = boss.getAttribute(Attribute.MAX_HEALTH);
        this.entityMaxHp = maxAttr != null ? maxAttr.getValue() : safeEntityHp;
        boss.setHealth(this.entityMaxHp);

        this.virtualBossMaxHp = totalHp;
        this.virtualBossHp = totalHp;

        setAttr(boss, Attribute.ATTACK_DAMAGE, attackDamage);
        setAttr(boss, Attribute.KNOCKBACK_RESISTANCE, 1.0);
        setAttr(boss, Attribute.MOVEMENT_SPEED, 0.34);
        setAttr(boss, Attribute.FOLLOW_RANGE, 48.0);
        setAttr(boss, Attribute.SCALE, scale);

        AnimeSetType set = AnimeSetType.fromId(armorSetId);
        EntityEquipment eq = boss.getEquipment();
        if (eq != null) {
            if (set != null) {
                for (EquipmentSlot slot : set.getSlots()) {
                    ItemStack piece = factory.createArmorPiece(set, slot, ArmorTier.FREE);
                    if (piece != null) {
                        eq.setItem(slot, piece);
                    }
                }
            }
            if ("infinity_demon".equals(bossKey)) {
                eq.setItemInMainHand(factory.createInfinitySword());
            } else {
                eq.setItemInMainHand(new ItemStack(Material.AIR));
            }
            eq.setHelmetDropChance(0f);
            eq.setChestplateDropChance(0f);
            eq.setLeggingsDropChance(0f);
            eq.setBootsDropChance(0f);
            eq.setItemInMainHandDropChance(0f);
        }

        this.activeBoss = boss;
        this.activeBossKey = bossKey;
        this.activeBossName = displayName;
        this.currentPhase = 1;
        this.damageMap.clear();
        int despawnMin = Math.max(5, plugin.getConfig().getInt("boss.despawn-minutes", 20));
        this.bossDespawnAtMs = System.currentTimeMillis() + (despawnMin * 60_000L);

        this.bossBar = BossBar.bossBar(
                TextUtil.color(displayName + " &7• &c" + (int) totalHp + " HP"),
                1.0f,
                BossBar.Color.PURPLE,
                BossBar.Overlay.NOTCHED_10
        );
        for (Player p : Bukkit.getOnlinePlayers()) {
            p.showBossBar(bossBar);
            p.playSound(p.getLocation(), Sound.ENTITY_WITHER_SPAWN, 0.85f, 0.9f);
        }

        Bukkit.broadcast(TextUtil.color(plugin.prefix() + displayName + " &eđã giáng lâm tại &f"
                + loc.getWorld().getName() + " (" + loc.getBlockX() + ", " + loc.getBlockY() + ", " + loc.getBlockZ()
                + ") &7— &c" + (int) totalHp + " HP&e! Cả máy chủ cùng hợp sức hạ gục!"));

        startAiLoop();
        return true;
    }

    private void startAiLoop() {
        if (aiTask != null) {
            aiTask.cancel();
        }
        aiTask = new BukkitRunnable() {
            int cycle = 0;

            @Override
            public void run() {
                if (!isBossAlive()) {
                    cancel();
                    return;
                }
                if (System.currentTimeMillis() > bossDespawnAtMs) {
                    Bukkit.broadcast(TextUtil.color(plugin.prefix() + activeBossName + " &7đã rút lui vì hết thời gian sự kiện."));
                    clearActiveBoss(true);
                    cancel();
                    return;
                }
                updateBossBar();
                double pct = virtualBossHp / virtualBossMaxHp;

                if (currentPhase == 1 && pct <= 0.65) {
                    currentPhase = 2;
                    Bukkit.broadcast(TextUtil.color(plugin.prefix() + activeBossName + " &c&lđã bước vào trạng thái CUỒNG NỘ!"));
                    activeBoss.getWorld().playSound(activeBoss.getLocation(), Sound.ENTITY_ENDER_DRAGON_GROWL, 1.4f, 0.8f);
                    summonMinions(3);
                } else if (currentPhase == 2 && pct <= 0.30) {
                    currentPhase = 3;
                    Bukkit.broadcast(TextUtil.color(plugin.prefix() + activeBossName + " &4&lđang giải phóng TUYỆT KỸ CUỐI!"));
                    summonMinions(4);
                }

                cycle++;
                int skillInterval = (currentPhase == 1) ? 4 : (currentPhase == 2 ? 3 : 2);
                if (cycle % skillInterval == 0) {
                    if (currentPhase == 3 && cycle % 6 == 0) {
                        castUltimateWithWarning();
                    } else {
                        castSignatureAttack();
                    }
                }
            }
        }.runTaskTimer(plugin, 40L, 40L);
    }

    private void castSignatureAttack() {
        Location center = activeBoss.getLocation().add(0, 1.2, 0);
        List<Player> targets = getNearbyPlayers(center, 18.0);
        if (targets.isEmpty()) {
            return;
        }
        if (activeBossKey == null) return;
        switch (activeBossKey) {
            case "cursed_lord" -> {
                center.getWorld().playSound(center, Sound.ENTITY_WARDEN_SONIC_BOOM, 1.0f, 1.3f);
                for (Player p : targets) {
                    Vector pull = com.soramc.anime.skill.SkillManager.safeNormalize(center.toVector().subtract(p.getLocation().toVector()), new Vector(0, 0.2, 0)).multiply(0.55);
                    p.setVelocity(pull);
                    applyBossDamage(p, 10.0, activeTrueDamage);
                    p.getWorld().spawnParticle(Particle.DUST, p.getLocation().add(0, 1, 0), 8, 0.5, 0.5, 0.5, 0,
                            new Particle.DustOptions(Color.fromRGB(168, 30, 255), 1.5f));
                }
            }
            case "infinity_demon" -> {
                center.getWorld().playSound(center, Sound.BLOCK_NOTE_BLOCK_BANJO, 1.2f, 0.55f);
                for (int i = 0; i < 20; i++) {
                    double a = i * (Math.PI / 10.0);
                    center.getWorld().spawnParticle(Particle.FLAME, center.clone().add(Math.cos(a) * 6.0, 0.3, Math.sin(a) * 6.0), 2, 0.1, 0.1, 0.1, 0.02);
                }
                for (Player p : targets) {
                    if (p.getLocation().distanceSquared(center) <= 100.0) {
                        applyBossDamage(p, 11.0, activeTrueDamage);
                        p.setFireTicks(80);
                    }
                }
            }
            default -> {
                center.getWorld().playSound(center, Sound.ENTITY_GENERIC_EXPLODE, 1.1f, 0.7f);
                center.getWorld().spawnParticle(Particle.EXPLOSION, center, 4, 2.5, 1.0, 2.5, 0.0);
                for (Player p : targets) {
                    if (p.getLocation().distanceSquared(center) <= 121.0) {
                        Vector push = com.soramc.anime.skill.SkillManager.safeNormalize(p.getLocation().toVector().subtract(center.toVector()), new Vector(0, 0.4, 0)).multiply(1.35).setY(0.55);
                        p.setVelocity(push);
                        applyBossDamage(p, 13.0, activeTrueDamage);
                    }
                }
            }
        }
    }

    private void castUltimateWithWarning() {
        Location center = activeBoss.getLocation().clone();
        List<Player> nearby = getNearbyPlayers(center, 22.0);
        Title warn = Title.title(
                TextUtil.color("&4&lCẢNH BÁO TUYỆT KỸ!"),
                TextUtil.color("&eLùi xa hoặc né đòn trong 2 giây!"),
                Title.Times.times(Duration.ofMillis(150), Duration.ofMillis(1500), Duration.ofMillis(250))
        );
        for (Player p : nearby) {
            p.showTitle(warn);
            p.playSound(p.getLocation(), Sound.BLOCK_BELL_USE, 1.2f, 0.6f);
        }

        new BukkitRunnable() {
            @Override
            public void run() {
                if (!isBossAlive()) {
                    return;
                }
                Location blast = activeBoss.getLocation().add(0, 1.2, 0);
                blast.getWorld().playSound(blast, Sound.ENTITY_WARDEN_SONIC_BOOM, 1.4f, 0.65f);
                blast.getWorld().spawnParticle(Particle.EXPLOSION_EMITTER, blast, 2, 1.5, 1.0, 1.5, 0);
                for (Player p : getNearbyPlayers(blast, 14.0)) {
                    applyBossDamage(p, 16.0, activeTrueDamage * 1.5);
                    p.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 60, 2, true, false));
                }
            }
        }.runTaskLater(plugin, 40L);
    }

    private void applyBossDamage(Player target, double normalDmg, double trueDmg) {
        if (target.isDead() || target.getGameMode() == GameMode.CREATIVE || target.getGameMode() == GameMode.SPECTATOR || target.isInvulnerable()) {
            return;
        }
        target.damage(normalDmg, activeBoss);
        if (!target.isDead() && trueDmg > 0) {
            double remaining = target.getHealth() - trueDmg;
            if (remaining <= 0.5) {
                target.damage(100.0, activeBoss);
            } else {
                target.setHealth(remaining);
            }
        }
    }

    private void summonMinions(int count) {
        if (!isBossAlive()) {
            return;
        }
        activeMinions.removeIf(uid -> {
            Entity e = Bukkit.getEntity(uid);
            return e == null || e.isDead() || !e.isValid();
        });
        int maxMinions = plugin.getConfig().getInt("boss.max-minions", 6);
        int toSpawn = Math.min(count, Math.max(0, maxMinions - activeMinions.size()));
        Location base = activeBoss.getLocation();
        for (int i = 0; i < toSpawn; i++) {
            double angle = ThreadLocalRandom.current().nextDouble(Math.PI * 2.0);
            Location spawnLoc = base.clone().add(Math.cos(angle) * 3.5, 0.2, Math.sin(angle) * 3.5);
            if (spawnLoc.getBlock().getType().isSolid()) spawnLoc = base.clone();
            Zombie minion = (Zombie) base.getWorld().spawnEntity(spawnLoc, EntityType.ZOMBIE);
            minion.setAdult();
            minion.customName(TextUtil.color("&dĐệ Tử Tinh Anh"));
            minion.setCustomNameVisible(true);
            minion.getPersistentDataContainer().set(keyBossRole, PersistentDataType.STRING, "minion");
            setAttr(minion, Attribute.MAX_HEALTH, 120.0);
            minion.setHealth(120.0);
            setAttr(minion, Attribute.ATTACK_DAMAGE, 10.0);
            activeMinions.add(minion.getUniqueId());
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBossDamaged(EntityDamageEvent event) {
        if (!isBoss(event.getEntity())) {
            return;
        }
        EntityDamageEvent.DamageCause cause = event.getCause();
        if (cause == EntityDamageEvent.DamageCause.FIRE
                || cause == EntityDamageEvent.DamageCause.FIRE_TICK
                || cause == EntityDamageEvent.DamageCause.LAVA
                || cause == EntityDamageEvent.DamageCause.DROWNING
                || cause == EntityDamageEvent.DamageCause.SUFFOCATION
                || cause == EntityDamageEvent.DamageCause.POISON
                || cause == EntityDamageEvent.DamageCause.WITHER
                || cause == EntityDamageEvent.DamageCause.FALL
                || cause == EntityDamageEvent.DamageCause.BLOCK_EXPLOSION
                || cause == EntityDamageEvent.DamageCause.ENTITY_EXPLOSION
                || cause == EntityDamageEvent.DamageCause.VOID
                || cause == EntityDamageEvent.DamageCause.FREEZE
                || cause == EntityDamageEvent.DamageCause.CRAMMING
                || cause == EntityDamageEvent.DamageCause.THORNS
                || cause == EntityDamageEvent.DamageCause.MAGIC
                || cause == EntityDamageEvent.DamageCause.FALLING_BLOCK
                || cause == EntityDamageEvent.DamageCause.CONTACT) {
            event.setCancelled(true);
            return;
        }
        double cap = plugin.getConfig().getDouble("boss.max-damage-per-hit", 45.0);
        double effective = Math.min(event.getFinalDamage(), cap);

        // Deduct from virtual HP pool & keep entity alive until virtual HP hits 0
        virtualBossHp = Math.max(0.0, virtualBossHp - effective);
        if (event instanceof EntityDamageByEntityEvent byEntity) {
            Player attacker = null;
            if (byEntity.getDamager() instanceof Player p) {
                attacker = p;
            } else if (byEntity.getDamager() instanceof org.bukkit.entity.Projectile proj && proj.getShooter() instanceof Player p) {
                attacker = p;
            }
            if (attacker != null) {
                damageMap.merge(attacker.getUniqueId(), effective, Double::sum);
            }
        }

        if (virtualBossHp <= 0.0) {
            event.setDamage(entityMaxHp * 2.0);
        } else {
            event.setDamage(0.01);
            double synced = Math.max(1.0, (virtualBossHp / virtualBossMaxHp) * entityMaxHp);
            activeBoss.setHealth(Math.min(entityMaxHp, synced));
        }
        updateBossBar();
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onBossDeath(EntityDeathEvent event) {
        if (!isBoss(event.getEntity())) {
            return;
        }
        event.getDrops().clear();
        event.setDroppedExp(500);

        Player killer = event.getEntity().getKiller();
        if (killer != null) {
            plugin.getKillListener().announceKill(killer, event.getEntity(), TextUtil.plain(TextUtil.color(activeBossName)), true);
        }

        distributeRewards(killer);
        clearActiveBoss(false);
    }

    private void distributeRewards(Player killer) {
        double minDmg = Math.max(0.0, plugin.getConfig().getDouble("boss.min-participation-damage", 120.0));
        List<Map.Entry<UUID, Double>> sorted = new ArrayList<>();
        for (Map.Entry<UUID, Double> e : damageMap.entrySet()) {
            if (e.getValue() >= minDmg) {
                sorted.add(e);
            }
        }
        sorted.sort(Map.Entry.comparingByValue(Comparator.reverseOrder()));

        Bukkit.broadcast(TextUtil.color(plugin.prefix() + activeBossName + " &a&lđã bị đánh bại!"));
        int rank = 1;
        for (Map.Entry<UUID, Double> entry : sorted) {
            Player p = Bukkit.getPlayer(entry.getKey());
            if (rank <= 3) {
                String pname = p != null ? p.getName() : Bukkit.getOfflinePlayer(entry.getKey()).getName();
                Bukkit.broadcast(TextUtil.color("  &e#" + rank + " &f" + (pname != null ? pname : "Ẩn danh")
                        + " &7— &c" + (int) Math.round(entry.getValue()) + " sát thương"));
            }
            if (p != null && p.isOnline()) {
                if (rank == 1) {
                    giveSafe(p, factory.createMaterial(MaterialType.EMBLEM, 3));
                    giveSafe(p, factory.createMaterial(MaterialType.CRYSTAL, 6));
                    giveSafe(p, factory.createMaterial(MaterialType.SHARD, 48));
                    if (activeTop1Tag != null && !activeTop1Tag.isBlank()) {
                        if (plugin.getHookManager().grantTagPermission(p, "deluxetags.tag." + activeTop1Tag)) {
                            p.sendMessage(TextUtil.color(plugin.prefix() + "&dBạn đạt hạng 1 và mở khóa danh hiệu sự kiện!"));
                        }
                    }
                } else if (rank == 2) {
                    giveSafe(p, factory.createMaterial(MaterialType.EMBLEM, 2));
                    giveSafe(p, factory.createMaterial(MaterialType.CRYSTAL, 4));
                    giveSafe(p, factory.createMaterial(MaterialType.SHARD, 32));
                } else if (rank == 3) {
                    giveSafe(p, factory.createMaterial(MaterialType.EMBLEM, 1));
                    giveSafe(p, factory.createMaterial(MaterialType.CRYSTAL, 3));
                    giveSafe(p, factory.createMaterial(MaterialType.SHARD, 24));
                } else {
                    giveSafe(p, factory.createMaterial(MaterialType.CRYSTAL, 1));
                    giveSafe(p, factory.createMaterial(MaterialType.SHARD, 16));
                }
            }
            rank++;
        }

        if (killer != null && killer.isOnline()) {
            giveSafe(killer, factory.createMaterial(MaterialType.EMBLEM, 1));
            killer.sendMessage(TextUtil.color(plugin.prefix() + "&6Thưởng kết liễu Trùm: &e+1 Lệnh Bài Diệt Quỷ!"));
        }
    }

    public void clearActiveBoss(boolean removeEntity) {
        if (aiTask != null) {
            aiTask.cancel();
            aiTask = null;
        }
        if (bossBar != null) {
            for (Player p : Bukkit.getOnlinePlayers()) {
                p.hideBossBar(bossBar);
            }
            bossBar = null;
        }
        if (removeEntity && activeBoss != null && !activeBoss.isDead()) {
            activeBoss.remove();
        }
        for (UUID uid : new HashSet<>(activeMinions)) {
            Entity e = Bukkit.getEntity(uid);
            if (e != null && !e.isDead()) {
                e.remove();
            }
        }
        activeMinions.clear();
        activeBoss = null;
        activeBossKey = null;
        virtualBossHp = 0.0;
        damageMap.clear();
    }

    private void updateBossBar() {
        if (bossBar == null || !isBossAlive()) {
            return;
        }
        float progress = (float) Math.max(0.0, Math.min(1.0, virtualBossHp / virtualBossMaxHp));
        String phaseTag = currentPhase == 1 ? "" : (currentPhase == 2 ? " &c[Cuồng Nộ]" : " &4[Tuyệt Kỹ Cuối]");
        bossBar.name(TextUtil.color(activeBossName + phaseTag + " &7• &c" + (int) Math.ceil(virtualBossHp) + "/" + (int) virtualBossMaxHp + " HP"));
        bossBar.progress(progress);
        for (Player p : Bukkit.getOnlinePlayers()) {
            p.showBossBar(bossBar);
        }
    }

    private List<Player> getNearbyPlayers(Location loc, double radius) {
        List<Player> list = new ArrayList<>();
        double rSq = radius * radius;
        for (Player p : loc.getWorld().getPlayers()) {
            if (!p.isDead()
                    && p.getGameMode() != GameMode.CREATIVE
                    && p.getGameMode() != GameMode.SPECTATOR
                    && p.getLocation().distanceSquared(loc) <= rSq) {
                list.add(p);
            }
        }
        return list;
    }

    private static void setAttr(LivingEntity entity, Attribute attr, double value) {
        AttributeInstance inst = entity.getAttribute(attr);
        if (inst != null) {
            inst.setBaseValue(value);
        }
    }

    private static void giveSafe(Player p, ItemStack item) {
        Map<Integer, ItemStack> overflow = p.getInventory().addItem(item);
        for (ItemStack rem : overflow.values()) {
            p.getWorld().dropItemNaturally(p.getLocation(), rem);
        }
    }
}
