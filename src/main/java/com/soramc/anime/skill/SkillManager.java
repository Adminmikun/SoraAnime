package com.soramc.anime.skill;

import com.soramc.anime.SoraAnimePlugin;
import com.soramc.anime.item.AnimeItemFactory;
import com.soramc.anime.model.AnimeSetType;
import com.soramc.anime.util.TextUtil;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.block.Block;
import org.bukkit.entity.Allay;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Tameable;
import org.bukkit.entity.Villager;
import org.bukkit.entity.WanderingTrader;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Handles active skills for Nhật Luân Vô Hạn Đao and Premium Anime sets.
 * Upgraded v1.0.3: Cinema-grade 3D particle choreography (orthonormal rings, double helices,
 * cosmic dome, shockwave cones, pocket-watch clock face, zigzag lightning, water wave, Torii domain)
 * while staying TPS-safe and 100% Bedrock/Geyser particle compatible.
 */
public final class SkillManager implements Listener {

    private final SoraAnimePlugin plugin;
    private final AnimeItemFactory factory;
    private final Map<String, Long> cooldowns = new ConcurrentHashMap<>();

    public SkillManager(SoraAnimePlugin plugin, AnimeItemFactory factory) {
        this.plugin = plugin;
        this.factory = factory;
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        String prefix = event.getPlayer().getUniqueId() + ":";
        cooldowns.keySet().removeIf(k -> k.startsWith(prefix));
    }

    /**
     * Unsheathe (Rút kiếm) anime VFX + blade-draw sound when switching hotbar slot onto Nhật Luân Vô Hạn Đao.
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDrawSword(PlayerItemHeldEvent event) {
        Player player = event.getPlayer();
        ItemStack next = player.getInventory().getItem(event.getNewSlot());
        if (!factory.isInfinitySword(next)) {
            return;
        }
        String key = player.getUniqueId() + ":sword_draw";
        long now = System.currentTimeMillis();
        if (now < cooldowns.getOrDefault(key, 0L)) {
            return;
        }
        cooldowns.put(key, now + 1500L);

        int mode = factory.getSwordMode(next);
        playSwordDrawVfx(player, mode);
    }

    /**
     * Elemental melee slash sparks when hitting targets with Nhật Luân Vô Hạn Đao.
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onSwordMeleeHit(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player attacker) || !(event.getEntity() instanceof LivingEntity target)) {
            return;
        }
        ItemStack hand = attacker.getInventory().getItemInMainHand();
        if (!factory.isInfinitySword(hand)) {
            return;
        }
        String key = attacker.getUniqueId() + ":sword_hit_vfx";
        long now = System.currentTimeMillis();
        if (now < cooldowns.getOrDefault(key, 0L)) {
            return;
        }
        cooldowns.put(key, now + 250L);

        int mode = factory.getSwordMode(hand);
        Location hitLoc = target.getLocation().add(0, target.getHeight() * 0.55, 0);
        World world = hitLoc.getWorld();
        switch (mode) {
            case 0 -> {
                spawnDust(hitLoc, Color.fromRGB(255, 230, 50), 1.35f);
                world.spawnParticle(Particle.ELECTRIC_SPARK, hitLoc, 8, 0.35, 0.35, 0.35, 0.08);
            }
            case 1 -> {
                spawnDust(hitLoc, Color.fromRGB(255, 75, 20), 1.35f);
                world.spawnParticle(Particle.FLAME, hitLoc, 8, 0.35, 0.35, 0.35, 0.05);
            }
            case 2 -> {
                spawnDust(hitLoc, Color.fromRGB(45, 200, 255), 1.35f);
                world.spawnParticle(Particle.SPLASH, hitLoc, 10, 0.4, 0.35, 0.4, 0.1);
            }
            default -> {
                spawnDust(hitLoc, Color.fromRGB(215, 28, 35), 1.4f);
                spawnDust(hitLoc.clone().add(0, 0.25, 0), Color.fromRGB(255, 200, 45), 1.25f);
                world.spawnParticle(Particle.SWEEP_ATTACK, hitLoc, 1, 0.2, 0.2, 0.2, 0);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        Player player = event.getPlayer();

        // Do not fire skills when right-clicking interactive blocks (chests, doors, crafting tables, buttons, etc.)
        if (action == Action.RIGHT_CLICK_BLOCK && !player.isSneaking()) {
            Block clicked = event.getClickedBlock();
            if (clicked != null && clicked.getType().isInteractable()) {
                return;
            }
        }

        ItemStack hand = player.getInventory().getItemInMainHand();

        // 1. Nhật Luân Vô Hạn Đao
        if (factory.isInfinitySword(hand)) {
            if (player.isSneaking()) {
                int nextMode = factory.cycleSwordMode(hand);
                playSwordStanceSwitchVfx(player, nextMode);
                player.sendActionBar(TextUtil.color("&c⚔ Chiêu đang chọn: &e&l" + AnimeItemFactory.SWORD_MODES[nextMode]));
                return;
            }
            if (!canCastHere(player)) {
                return;
            }
            int mode = factory.getSwordMode(hand);
            if (!checkCooldown(player, "sword", plugin.getConfig().getInt("skills.sword-cooldown", 8))) {
                return;
            }
            castInfinitySword(player, mode);
            return;
        }

        // 2. Premium Armor Set skills
        AnimeSetType set = factory.getActivePremiumSet(player);
        if (set == null || set.isMaidSet()) {
            return;
        }

        // Gojo and Saitama require BARE HAND
        boolean bareHand = (hand == null || hand.getType() == Material.AIR);
        if (set.isBareHandOnly() && !bareHand) {
            return;
        }
        if (!set.isBareHandOnly() && !bareHand && (hand.getType().isBlock() || hand.getType().isEdible())) {
            return;
        }

        if (!canCastHere(player)) {
            return;
        }

        boolean sneaking = player.isSneaking();
        if (set.isGojoSet()) {
            if (sneaking) {
                if (checkCooldown(player, "gojo_void", plugin.getConfig().getInt("skills.gojo-void-cooldown", 22))) {
                    castUnlimitedVoid(player);
                }
            } else {
                if (checkCooldown(player, "gojo_purple", plugin.getConfig().getInt("skills.gojo-purple-cooldown", 14))) {
                    castHollowPurple(player);
                }
            }
        } else if (set == AnimeSetType.SAITAMA) {
            if (sneaking) {
                if (checkCooldown(player, "saitama_barrage", plugin.getConfig().getInt("skills.saitama-barrage-cooldown", 16))) {
                    castNormalPunches(player);
                }
            } else {
                if (checkCooldown(player, "saitama_punch", plugin.getConfig().getInt("skills.saitama-punch-cooldown", 12))) {
                    castSeriousPunch(player);
                }
            }
        } else if (set.isBlueLockSet()) {
            if (sneaking) {
                if (checkCooldown(player, "bluelock_vision", plugin.getConfig().getInt("skills.bluelock-vision-cooldown", 18))) {
                    castMetavision(player);
                }
            } else {
                if (checkCooldown(player, "bluelock_shot", plugin.getConfig().getInt("skills.bluelock-shot-cooldown", 10))) {
                    castDirectShot(player, set == AnimeSetType.BLUELOCK_BM);
                }
            }
        } else if (set == AnimeSetType.BUTLER_NAM) {
            if (sneaking) {
                if (checkCooldown(player, "butler_time", plugin.getConfig().getInt("skills.butler-time-cooldown", 18))) {
                    castButlerTimeFreeze(player);
                }
            } else {
                if (checkCooldown(player, "butler_knives", plugin.getConfig().getInt("skills.butler-knives-cooldown", 8))) {
                    castButlerKnives(player);
                }
            }
        }
    }

    // ==================== GOJO SKILLS ====================

    /**
     * Hư Thức: Tử — Blue & Red twin orbs spiral inward and fuse into a massive violet-white
     * singularity orb trailing double-helix energy and 3D sonic rings.
     */
    private void castHollowPurple(Player caster) {
        double damage = plugin.getConfig().getDouble("skills.gojo-purple-damage", 24.0);
        caster.sendActionBar(TextUtil.color("&5✦ Đang tụ lực &bThương &7+ &cHách &7→ &d&lHư Thức: Tử&5..."));
        caster.getWorld().playSound(caster.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, 1.0f, 1.55f);

        new BukkitRunnable() {
            int step = 0;
            Location orbLoc;
            Vector unitDir;
            Vector right;
            Vector up;
            final Set<UUID> hitOnce = new HashSet<>();

            @Override
            public void run() {
                if (!caster.isOnline() || caster.isDead()) {
                    cancel();
                    return;
                }
                World world = caster.getWorld();

                // Phase 1: Blue + Red twin orbs orbiting and merging (14 ticks)
                if (step < 14) {
                    Vector look = safeNormalize(caster.getLocation().getDirection(), new Vector(0, 0, 1));
                    Vector r = rightAxis(look);
                    Vector u = upAxis(look, r);
                    Location front = caster.getEyeLocation().add(look.clone().multiply(2.1));

                    double progress = step / 14.0;
                    double orbitRadius = (1.0 - progress) * 1.55 + 0.12;
                    double angle = step * 0.55;

                    Vector offset = r.clone().multiply(Math.cos(angle) * orbitRadius)
                            .add(u.clone().multiply(Math.sin(angle) * orbitRadius));
                    Location blueLoc = front.clone().add(offset);
                    Location redLoc = front.clone().subtract(offset);

                    // Blue mini-orb + core
                    spawnDust(blueLoc, Color.fromRGB(0, 212, 255), 1.65f);
                    spawnDust(blueLoc, Color.fromRGB(185, 245, 255), 1.0f);
                    // Red mini-orb + core
                    spawnDust(redLoc, Color.fromRGB(255, 32, 82), 1.65f);
                    spawnDust(redLoc, Color.fromRGB(255, 195, 210), 1.0f);

                    if (step % 3 == 0) {
                        world.spawnParticle(Particle.ELECTRIC_SPARK, front, 4, 0.35, 0.35, 0.35, 0.06);
                        world.playSound(front, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.7f, 0.8f + (float) (progress * 1.1));
                    }
                    step++;
                    return;
                }

                // Phase 2: Fusion & launch (tick 14)
                if (step == 14) {
                    unitDir = safeNormalize(caster.getLocation().getDirection(), new Vector(0, 0, 1));
                    right = rightAxis(unitDir);
                    up = upAxis(unitDir, right);
                    orbLoc = caster.getEyeLocation().add(unitDir.clone().multiply(1.8));
                    world.playSound(orbLoc, Sound.ENTITY_WARDEN_SONIC_BOOM, 1.0f, 1.2f);
                    world.playSound(orbLoc, Sound.ENTITY_ENDER_DRAGON_FLAP, 0.9f, 1.4f);
                    spawnRing3D(orbLoc, right, up, 1.8, 18, Color.fromRGB(205, 85, 255), 1.6f);
                    world.spawnParticle(Particle.END_ROD, orbLoc, 14, 0.5, 0.5, 0.5, 0.14);
                }

                // Phase 3: Singularity flight (24 ticks)
                orbLoc.add(unitDir.clone().multiply(1.3));
                int flightTick = step - 14;
                if (orbLoc.getBlock().getType().isSolid() || flightTick > 24) {
                    // Grand violet implosion burst
                    world.spawnParticle(Particle.EXPLOSION, orbLoc, 2, 0.4, 0.4, 0.4, 0);
                    world.spawnParticle(Particle.WITCH, orbLoc, 24, 1.1, 1.1, 1.1, 0.15);
                    world.spawnParticle(Particle.END_ROD, orbLoc, 16, 0.7, 0.7, 0.7, 0.18);
                    spawnRing3D(orbLoc, right, up, 2.8, 22, Color.fromRGB(168, 30, 255), 1.9f);
                    spawnHorizontalRing(orbLoc, 2.6, 20, Color.fromRGB(240, 195, 255), 1.5f);
                    world.playSound(orbLoc, Sound.ENTITY_GENERIC_EXPLODE, 0.9f, 0.85f);
                    cancel();
                    return;
                }

                // Bright white-violet singularity core
                spawnDust(orbLoc, Color.fromRGB(252, 235, 255), 2.3f);
                spawnDust(orbLoc, Color.fromRGB(145, 20, 255), 1.9f);

                // Orbiting 3D sphere shell + double helix trail
                for (int i = 0; i < 6; i++) {
                    double a = (flightTick * 0.75) + i * (Math.PI / 3.0);
                    Vector shell = right.clone().multiply(Math.cos(a) * 1.15)
                            .add(up.clone().multiply(Math.sin(a) * 1.15));
                    Color col = (i % 2 == 0) ? Color.fromRGB(168, 30, 255) : Color.fromRGB(95, 10, 210);
                    spawnDust(orbLoc.clone().add(shell), col, 1.55f);
                }

                // Sonic rings every 4 ticks behind the orb
                if (flightTick % 4 == 0) {
                    Location trailPt = orbLoc.clone().subtract(unitDir.clone().multiply(0.9));
                    spawnRing3D(trailPt, right, up, 1.75, 14, Color.fromRGB(215, 125, 255), 1.3f);
                }
                world.spawnParticle(Particle.WITCH, orbLoc, 3, 0.65, 0.65, 0.65, 0.02);

                for (Entity e : world.getNearbyEntities(orbLoc, 2.5, 2.5, 2.5)) {
                    if (isValidTarget(caster, e) && hitOnce.add(e.getUniqueId())) {
                        LivingEntity target = (LivingEntity) e;
                        target.damage(damage, caster);
                        Vector pull = safeNormalize(orbLoc.toVector().subtract(target.getLocation().toVector()), new Vector(0, 0.2, 0)).multiply(0.5);
                        target.setVelocity(pull);
                        world.spawnParticle(Particle.ELECTRIC_SPARK, target.getLocation().add(0, 1.0, 0), 8, 0.4, 0.5, 0.4, 0.08);
                    }
                }
                step++;
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    /**
     * Vô Lượng Không Xứ — Expanding 3D starry cosmic dome with glowing floor mandala,
     * floating starlight END_ROD & void PORTAL wisps.
     */
    private void castUnlimitedVoid(Player caster) {
        int durationSec = plugin.getConfig().getInt("skills.gojo-void-duration-seconds", 6);
        Location center = caster.getLocation().clone();
        World world = center.getWorld();
        caster.sendActionBar(TextUtil.color("&5✦ Lãnh Địa Triển Khai: &f&lVô Lượng Không Xứ&5!"));
        world.playSound(center, Sound.ENTITY_ENDER_DRAGON_GROWL, 0.75f, 1.55f);
        world.playSound(center, Sound.BLOCK_BEACON_ACTIVATE, 1.0f, 0.7f);

        new BukkitRunnable() {
            int pulse = 0;
            final int maxPulses = Math.max(4, durationSec * 5); // runs every 4 ticks

            @Override
            public void run() {
                if (pulse >= maxPulses || !caster.isOnline()) {
                    world.playSound(center, Sound.BLOCK_BEACON_DEACTIVATE, 0.8f, 1.1f);
                    cancel();
                    return;
                }

                // Smoothly expand dome from 2.0 -> 7.5 blocks over first 5 pulses
                double radius = Math.min(7.5, 2.0 + pulse * 1.15);
                double spin = pulse * 0.14;

                // Floor cosmic mandala ring + inner starlight ring
                spawnHorizontalRing(center.clone().add(0, 0.2, 0), radius, 24, Color.fromRGB(125, 30, 235), 1.35f);
                if (pulse % 2 == 0) {
                    spawnHorizontalRing(center.clone().add(0, 0.25, 0), radius * 0.55, 14, Color.fromRGB(240, 230, 255), 1.1f);
                }

                // 3D Hemisphere dome ribs (4 rotating meridian arcs + upper crown)
                for (int arc = 0; arc < 4; arc++) {
                    double yaw = spin + arc * (Math.PI / 2.0);
                    double cosY = Math.cos(yaw);
                    double sinY = Math.sin(yaw);
                    for (int step = 1; step <= 5; step++) {
                        double elev = step * (Math.PI / 11.0); // up to ~82 deg
                        double rHoriz = Math.cos(elev) * radius;
                        double y = Math.sin(elev) * (radius * 0.72);
                        Location pt = center.clone().add(cosY * rHoriz, y, sinY * rHoriz);
                        Color domeCol = (step % 2 == 0) ? Color.fromRGB(235, 225, 255) : Color.fromRGB(75, 10, 165);
                        spawnDust(pt, domeCol, 1.25f);
                    }
                }

                // Starry void sky particles inside the dome
                world.spawnParticle(Particle.END_ROD, center.clone().add(0, 2.6, 0), 5, radius * 0.55, 1.8, radius * 0.55, 0.01);
                world.spawnParticle(Particle.PORTAL, center.clone().add(0, 1.8, 0), 10, radius * 0.6, 1.5, radius * 0.6, 0.2);

                // Apply domain debuffs every 2 pulses (8 ticks)
                if (pulse % 2 == 0) {
                    for (Entity e : world.getNearbyEntities(center, 7.5, 5.5, 7.5)) {
                        if (isValidTarget(caster, e)) {
                            LivingEntity target = (LivingEntity) e;
                            target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 25, 4, true, false));
                            target.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, 25, 1, true, false));
                        }
                    }
                }
                pulse++;
            }
        }.runTaskTimer(plugin, 0L, 4L);
    }

    // ==================== SAITAMA SKILLS ====================

    /**
     * Đấm Nghiêm Túc — Multi-tick roaring Mach shockwave cone with concentric 3D pressure rings,
     * cloud bursts, and golden-crimson core blast.
     */
    private void castSeriousPunch(Player caster) {
        double damage = plugin.getConfig().getDouble("skills.saitama-punch-damage", 26.0);
        Location origin = caster.getEyeLocation().clone();
        Vector unitDir = safeNormalize(origin.getDirection(), new Vector(0, 0, 1));
        Vector right = rightAxis(unitDir);
        Vector up = upAxis(unitDir, right);
        World world = origin.getWorld();

        caster.sendActionBar(TextUtil.color("&6✦ &c&lĐẤM NGHIÊM TÚC&6!"));
        world.playSound(origin, Sound.ENTITY_GENERIC_EXPLODE, 1.0f, 0.7f);
        world.playSound(origin, Sound.ENTITY_WITHER_BREAK_BLOCK, 0.8f, 0.65f);

        Set<UUID> hit = new HashSet<>();
        new BukkitRunnable() {
            int wave = 0;

            @Override
            public void run() {
                if (wave >= 8) {
                    cancel();
                    return;
                }
                double dist = 1.6 + wave * 1.55;
                double coneRadius = 0.85 + wave * 0.36;
                Location pt = origin.clone().add(unitDir.clone().multiply(dist));

                // Expanding 3D golden-crimson shockwave ring
                Color ringCol = (wave % 2 == 0) ? Color.fromRGB(255, 205, 40) : Color.fromRGB(255, 65, 30);
                spawnRing3D(pt, right, up, coneRadius, 12 + wave * 2, ringCol, 1.55f);

                // White air-pressure Mach ring & cloud rupture
                world.spawnParticle(Particle.CLOUD, pt, 5 + wave, coneRadius * 0.45, coneRadius * 0.45, coneRadius * 0.45, 0.08);
                if (wave == 0 || wave == 3 || wave == 6) {
                    world.spawnParticle(Particle.EXPLOSION, pt, 1, 0.2, 0.2, 0.2, 0.0);
                }
                spawnDust(pt, Color.fromRGB(255, 245, 190), 2.1f);

                for (Entity e : world.getNearbyEntities(pt, coneRadius + 0.6, coneRadius + 0.6, coneRadius + 0.6)) {
                    if (isValidTarget(caster, e) && hit.add(e.getUniqueId())) {
                        LivingEntity target = (LivingEntity) e;
                        target.damage(damage, caster);
                        target.setVelocity(unitDir.clone().multiply(1.55).setY(0.45));
                    }
                }
                wave++;
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    /**
     * Liên Hoàn Đấm Thường — Rapid 14-punch afterimage barrage alternating left/right/high/low
     * with mini shock rings, SWEEP_ATTACK, and fiery impact sparks.
     */
    private void castNormalPunches(Player caster) {
        double dmgPerHit = plugin.getConfig().getDouble("skills.saitama-barrage-damage-per-hit", 6.5);
        caster.sendActionBar(TextUtil.color("&e✦ &6&lLiên Hoàn Đấm Thường&e!"));

        new BukkitRunnable() {
            int punch = 0;

            @Override
            public void run() {
                if (!caster.isOnline() || caster.isDead() || punch >= 12) {
                    cancel();
                    return;
                }
                World world = caster.getWorld();
                Vector look = safeNormalize(caster.getLocation().getDirection(), new Vector(0, 0, 1));
                Vector right = rightAxis(look);
                Vector up = upAxis(look, right);

                // Alternate left/right/up/down punch offsets for true afterimage feel
                double sideOffset = ((punch % 2 == 0) ? 1 : -1) * (0.45 + ThreadLocalRandom.current().nextDouble(0.35));
                double vertOffset = ThreadLocalRandom.current().nextDouble(-0.35, 0.4);
                Location fistLoc = caster.getEyeLocation()
                        .add(look.clone().multiply(2.2 + (punch % 3) * 0.35))
                        .add(right.clone().multiply(sideOffset))
                        .add(up.clone().multiply(vertOffset));

                spawnRing3D(fistLoc, right, up, 0.65, 8, (punch % 2 == 0) ? Color.fromRGB(255, 200, 45) : Color.fromRGB(255, 75, 35), 1.25f);
                world.spawnParticle(Particle.SWEEP_ATTACK, fistLoc, 1, 0, 0, 0, 0);
                world.spawnParticle(Particle.CRIT, fistLoc, 8, 0.45, 0.35, 0.45, 0.15);
                world.spawnParticle(Particle.CLOUD, fistLoc, 2, 0.2, 0.2, 0.2, 0.06);
                world.playSound(fistLoc, Sound.ENTITY_PLAYER_ATTACK_STRONG, 0.75f, 1.15f + (punch * 0.04f));

                // Damage every 2nd punch (6 crisp hits total, balanced DPS)
                if (punch % 2 == 0) {
                    Location hitCenter = caster.getEyeLocation().add(look.clone().multiply(2.4));
                    for (Entity e : world.getNearbyEntities(hitCenter, 2.7, 2.3, 2.7)) {
                        if (isValidTarget(caster, e)) {
                            LivingEntity target = (LivingEntity) e;
                            target.setNoDamageTicks(0);
                            target.damage(dmgPerHit, caster);
                        }
                    }
                }
                punch++;
            }
        }.runTaskTimer(plugin, 0L, 2L);
    }

    // ==================== BLUE LOCK SKILLS ====================

    /**
     * Cú Sút Trực Diện — Blazing egoist sphere wrapped in a 3D double-helix corkscrew aura
     * and electric sparks, bursting into a shockwave ring on impact.
     */
    private void castDirectShot(Player caster, boolean bastardMunchen) {
        double damage = plugin.getConfig().getDouble("skills.bluelock-shot-damage", 20.0);
        Color primary = bastardMunchen ? Color.fromRGB(235, 45, 45) : Color.fromRGB(0, 215, 255);
        Color secondary = bastardMunchen ? Color.fromRGB(255, 205, 45) : Color.fromRGB(25, 110, 235);
        World world = caster.getWorld();

        caster.sendActionBar(TextUtil.color((bastardMunchen ? "&c⚽ &6&l" : "&b⚽ &l") + "Cú Sút Trực Diện!"));
        world.playSound(caster.getLocation(), Sound.ENTITY_FIREWORK_ROCKET_LAUNCH, 1.0f, 1.35f);
        world.playSound(caster.getLocation(), Sound.ENTITY_PLAYER_ATTACK_KNOCKBACK, 0.9f, 1.1f);

        Vector unitDir = safeNormalize(caster.getLocation().getDirection(), new Vector(0, 0, 1));
        Vector right = rightAxis(unitDir);
        Vector up = upAxis(unitDir, right);
        Location loc = caster.getEyeLocation().add(unitDir.clone().multiply(1.2));
        Vector stepVec = unitDir.clone().multiply(1.55);

        // Kick-off shockwave ring
        spawnRing3D(loc, right, up, 1.15, 12, primary, 1.35f);

        new BukkitRunnable() {
            int step = 0;

            @Override
            public void run() {
                loc.add(stepVec);
                if (loc.getBlock().getType().isSolid() || step > 20) {
                    spawnRing3D(loc, right, up, 2.0, 16, primary, 1.5f);
                    world.spawnParticle(Particle.ELECTRIC_SPARK, loc, 10, 0.5, 0.5, 0.5, 0.12);
                    cancel();
                    return;
                }

                // Bright energy ball core
                spawnDust(loc, Color.fromRGB(250, 250, 255), 1.8f);
                spawnDust(loc, primary, 1.5f);

                // Double-helix corkscrew aura wrapping around the ball
                double a1 = step * 0.85;
                double a2 = a1 + Math.PI;
                Vector h1 = right.clone().multiply(Math.cos(a1) * 0.65).add(up.clone().multiply(Math.sin(a1) * 0.65));
                Vector h2 = right.clone().multiply(Math.cos(a2) * 0.65).add(up.clone().multiply(Math.sin(a2) * 0.65));
                spawnDust(loc.clone().add(h1), primary, 1.35f);
                spawnDust(loc.clone().add(h2), secondary, 1.35f);

                world.spawnParticle(Particle.ELECTRIC_SPARK, loc, 3, 0.25, 0.25, 0.25, 0.05);
                world.spawnParticle(Particle.CRIT, loc, 4, 0.2, 0.2, 0.2, 0.05);

                for (Entity e : world.getNearbyEntities(loc, 1.9, 1.9, 1.9)) {
                    if (isValidTarget(caster, e)) {
                        LivingEntity target = (LivingEntity) e;
                        target.damage(damage, caster);
                        target.setVelocity(unitDir.clone().multiply(1.15).setY(0.38));
                        world.spawnParticle(Particle.EXPLOSION, loc, 1, 0, 0, 0, 0);
                        spawnRing3D(loc, right, up, 2.3, 18, primary, 1.7f);
                        spawnRing3D(loc, right, up, 1.4, 12, secondary, 1.4f);
                        world.playSound(loc, Sound.ENTITY_FIREWORK_ROCKET_BLAST, 1.0f, 1.2f);
                        cancel();
                        return;
                    }
                }
                step++;
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    /**
     * Nhãn Quan Toàn Cảnh — Expanding cyan tactical radar ring, glowing eye halo,
     * and vertical lock-on markers on detected enemies.
     */
    private void castMetavision(Player caster) {
        caster.sendActionBar(TextUtil.color("&b✦ Đã kích hoạt &9&lNhãn Quan Toàn Cảnh&b!"));
        World world = caster.getWorld();
        Location origin = caster.getLocation().clone();
        world.playSound(origin, Sound.BLOCK_CONDUIT_ACTIVATE, 1.0f, 1.45f);
        world.playSound(origin, Sound.BLOCK_AMETHYST_CLUSTER_HIT, 0.9f, 1.6f);

        caster.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 140, 2, true, false));
        caster.addPotionEffect(new PotionEffect(PotionEffectType.JUMP_BOOST, 140, 1, true, false));

        for (Entity e : world.getNearbyEntities(origin, 16, 10, 16)) {
            if (isValidTarget(caster, e)) {
                LivingEntity target = (LivingEntity) e;
                target.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, 160, 0, true, false));
                // Lock-on vertical cyan beacon above detected target
                Location tLoc = target.getLocation().add(0, target.getHeight() + 0.3, 0);
                for (double dy = 0; dy <= 1.2; dy += 0.3) {
                    spawnDust(tLoc.clone().add(0, dy, 0), Color.fromRGB(0, 225, 255), 1.15f);
                }
            }
        }

        // Expanding radar scan wave + eye halo
        new BukkitRunnable() {
            int step = 0;

            @Override
            public void run() {
                if (step >= 10 || !caster.isOnline()) {
                    cancel();
                    return;
                }
                double r = 1.5 + step * 1.45;
                spawnHorizontalRing(origin.clone().add(0, 0.25, 0), r, 22, Color.fromRGB(0, 220, 255), 1.3f);
                if (step < 6) {
                    Location eye = caster.getEyeLocation();
                    double a = step * 1.05;
                    spawnDust(eye.clone().add(Math.cos(a) * 0.7, 0.15, Math.sin(a) * 0.7), Color.fromRGB(160, 245, 255), 1.0f);
                    spawnDust(eye.clone().add(-Math.cos(a) * 0.7, 0.15, -Math.sin(a) * 0.7), Color.fromRGB(25, 130, 255), 1.0f);
                    world.spawnParticle(Particle.END_ROD, eye.clone().add(0, 0.35, 0), 2, 0.25, 0.1, 0.25, 0.02);
                }
                step++;
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    // ==================== BUTLER SKILLS ====================

    /**
     * Phóng 3 Dao Bạc — Three razor-sharp silver-white blade streaks with steel sparks
     * and crisp SWEEP_ATTACK bursts on impact.
     */
    private void castButlerKnives(Player caster) {
        double damage = plugin.getConfig().getDouble("skills.butler-knives-damage", 14.0);
        World world = caster.getWorld();
        caster.sendActionBar(TextUtil.color("&6✦ Phóng &f&l3 Dao Bạc&6!"));
        world.playSound(caster.getLocation(), Sound.ENTITY_ARROW_SHOOT, 1.0f, 1.6f);
        world.playSound(caster.getLocation(), Sound.ITEM_TRIDENT_THROW, 0.75f, 1.8f);

        Vector baseDir = safeNormalize(caster.getLocation().getDirection(), new Vector(0, 0, 1));
        double[] angles = {-0.15, 0.0, 0.15};
        for (double yawOffset : angles) {
            Vector dir = baseDir.clone().rotateAroundY(yawOffset).multiply(1.45);
            Location loc = caster.getEyeLocation().clone().add(dir.clone().multiply(0.5));
            new BukkitRunnable() {
                int step = 0;

                @Override
                public void run() {
                    loc.add(dir);
                    if (loc.getBlock().getType().isSolid() || step > 16) {
                        world.spawnParticle(Particle.CRIT, loc, 6, 0.2, 0.2, 0.2, 0.1);
                        cancel();
                        return;
                    }
                    // Silver blade core + steel shimmer trail
                    world.spawnParticle(Particle.END_ROD, loc, 1, 0, 0, 0, 0);
                    spawnDust(loc, Color.fromRGB(235, 242, 250), 1.15f);
                    spawnDust(loc.clone().subtract(dir.clone().multiply(0.35)), Color.fromRGB(165, 180, 195), 0.9f);
                    world.spawnParticle(Particle.CRIT, loc, 2, 0.08, 0.08, 0.08, 0.03);

                    for (Entity e : world.getNearbyEntities(loc, 1.25, 1.25, 1.25)) {
                        if (isValidTarget(caster, e)) {
                            LivingEntity target = (LivingEntity) e;
                            target.damage(damage, caster);
                            world.spawnParticle(Particle.SWEEP_ATTACK, target.getLocation().add(0, 1.0, 0), 1, 0.2, 0.2, 0.2, 0);
                            world.spawnParticle(Particle.CRIT, target.getLocation().add(0, 1.0, 0), 10, 0.35, 0.4, 0.35, 0.15);
                            world.playSound(target.getLocation(), Sound.BLOCK_ANVIL_LAND, 0.4f, 2.0f);
                            cancel();
                            return;
                        }
                    }
                    step++;
                }
            }.runTaskTimer(plugin, 0L, 1L);
        }
    }

    /**
     * Ngưng Đọng Thời Gian — Draws an ornate golden pocket-watch clock face on the ground
     * with 12 hour markers and animated hands sweeping backward before freezing time.
     */
    private void castButlerTimeFreeze(Player caster) {
        caster.sendActionBar(TextUtil.color("&6⌚ &e&lNgưng Đọng Thời Gian &7(4 giây)!"));
        Location center = caster.getLocation().clone();
        World world = center.getWorld();
        world.playSound(center, Sound.BLOCK_BELL_USE, 1.0f, 0.65f);

        for (Entity e : world.getNearbyEntities(center, 8.0, 5.0, 8.0)) {
            if (isValidTarget(caster, e)) {
                LivingEntity target = (LivingEntity) e;
                target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 80, 5, true, false));
                target.addPotionEffect(new PotionEffect(PotionEffectType.MINING_FATIGUE, 80, 2, true, false));
                spawnHorizontalRing(target.getLocation().add(0, 0.2, 0), 0.9, 10, Color.fromRGB(255, 220, 95), 1.15f);
            }
        }

        // Animated pocket-watch clock face (10 pulses x 2 ticks)
        new BukkitRunnable() {
            int frame = 0;

            @Override
            public void run() {
                if (frame >= 10) {
                    cancel();
                    return;
                }
                Location base = center.clone().add(0, 0.22, 0);
                // Outer ornate gold rim
                spawnHorizontalRing(base, 6.2, 28, Color.fromRGB(255, 205, 60), 1.35f);
                // 12 bright hour markers
                for (int h = 0; h < 12; h++) {
                    double a = h * (Math.PI / 6.0);
                    Location mark = base.clone().add(Math.cos(a) * 5.4, 0.05, Math.sin(a) * 5.4);
                    spawnDust(mark, Color.fromRGB(255, 250, 220), 1.3f);
                }
                // Minute hand & Hour hand sweeping backward then locking
                double minAngle = -frame * 0.42;
                double hourAngle = -frame * 0.12 + 1.2;
                for (double r = 0.6; r <= 4.8; r += 0.7) {
                    spawnDust(base.clone().add(Math.cos(minAngle) * r, 0.1, Math.sin(minAngle) * r), Color.fromRGB(255, 245, 190), 1.25f);
                }
                for (double r = 0.6; r <= 3.0; r += 0.6) {
                    spawnDust(base.clone().add(Math.cos(hourAngle) * r, 0.1, Math.sin(hourAngle) * r), Color.fromRGB(255, 180, 40), 1.4f);
                }
                if (frame % 2 == 0) {
                    world.playSound(center, Sound.BLOCK_NOTE_BLOCK_HAT, 0.7f, 1.5f - frame * 0.06f);
                }
                frame++;
            }
        }.runTaskTimer(plugin, 0L, 2L);
    }

    // ==================== KIẾM VÀNG VÔ HẠN THÀNH (4 MODES) ====================

    private void castInfinitySword(Player caster, int mode) {
        double baseDmg = plugin.getConfig().getDouble("skills.sword-base-damage", 22.0);
        World world = caster.getWorld();

        switch (mode) {
            case 0 -> {
                // Chiêu 1: Sét Vàng — Jagged zigzag golden lightning dash + thunder-ring burst
                caster.sendActionBar(TextUtil.color("&e⚡ &lSét Vàng&e!"));
                Vector stepDir = safeNormalize(caster.getLocation().getDirection(), new Vector(0, 0, 1));
                Vector right = rightAxis(stepDir);
                Vector up = upAxis(stepDir, right);
                Location start = caster.getLocation().add(0, 1.0, 0);

                caster.setVelocity(stepDir.clone().setY(0.16).multiply(1.85));
                world.playSound(start, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 0.85f, 1.55f);
                world.playSound(start, Sound.ENTITY_LIGHTNING_BOLT_IMPACT, 0.7f, 1.7f);

                Set<UUID> hit = new HashSet<>();
                new BukkitRunnable() {
                    int seg = 0;

                    @Override
                    public void run() {
                        if (seg >= 6) {
                            Location endPt = start.clone().add(stepDir.clone().multiply(9.5));
                            spawnHorizontalRing(endPt, 2.5, 18, Color.fromRGB(255, 235, 65), 1.6f);
                            world.spawnParticle(Particle.ELECTRIC_SPARK, endPt, 18, 0.9, 0.7, 0.9, 0.15);
                            cancel();
                            return;
                        }
                        for (int sub = 0; sub < 2; sub++) {
                            double d = 0.8 + (seg * 2 + sub) * 0.8;
                            double zig = ((seg + sub) % 2 == 0 ? 1 : -1) * 0.55;
                            double zag = ThreadLocalRandom.current().nextDouble(-0.3, 0.3);
                            Location pt = start.clone()
                                    .add(stepDir.clone().multiply(d))
                                    .add(right.clone().multiply(zig))
                                    .add(up.clone().multiply(zag));

                            spawnDust(pt, Color.fromRGB(255, 230, 45), 1.75f);
                            spawnDust(pt, Color.fromRGB(255, 252, 215), 1.15f);
                            world.spawnParticle(Particle.ELECTRIC_SPARK, pt, 5, 0.3, 0.3, 0.3, 0.08);
                            world.spawnParticle(Particle.END_ROD, pt, 1, 0.1, 0.1, 0.1, 0.02);

                            Location hitLoc = start.clone().add(stepDir.clone().multiply(d));
                            for (Entity e : world.getNearbyEntities(hitLoc, 2.3, 2.3, 2.3)) {
                                if (isValidTarget(caster, e) && hit.add(e.getUniqueId())) {
                                    LivingEntity target = (LivingEntity) e;
                                    target.damage(baseDmg, caster);
                                    world.spawnParticle(Particle.SWEEP_ATTACK, target.getLocation().add(0, 1.0, 0), 1, 0.2, 0.2, 0.2, 0);
                                }
                            }
                        }
                        seg++;
                    }
                }.runTaskTimer(plugin, 0L, 1L);
            }
            case 1 -> {
                // Chiêu 2: Hỏa Thần — Dual-tier rotating sun-dragon fire wheel expanding outward
                caster.sendActionBar(TextUtil.color("&c🔥 &6&lHỏa Thần&c!"));
                Location center = caster.getLocation().add(0, 0.6, 0);
                world.playSound(center, Sound.ITEM_FIRECHARGE_USE, 1.0f, 0.85f);
                world.playSound(center, Sound.ENTITY_BLAZE_SHOOT, 0.9f, 0.75f);

                Set<UUID> hit = new HashSet<>();
                new BukkitRunnable() {
                    int frame = 0;

                    @Override
                    public void run() {
                        if (frame >= 10) {
                            cancel();
                            return;
                        }
                        double radius = 1.6 + frame * 0.4;
                        double yLift = frame * 0.14;
                        double spin = frame * 0.52;

                        // Two counter-rotating blazing arcs (solar gold + crimson flame)
                        for (int i = 0; i < 16; i++) {
                            double a = spin + i * (Math.PI / 8.0);
                            Location pt1 = center.clone().add(Math.cos(a) * radius, yLift, Math.sin(a) * radius);
                            spawnDust(pt1, (i % 2 == 0) ? Color.fromRGB(255, 65, 15) : Color.fromRGB(255, 185, 30), 1.55f);
                            if (i % 2 == 0) {
                                world.spawnParticle(Particle.FLAME, pt1, 2, 0.12, 0.12, 0.12, 0.03);
                            }
                            if (i % 4 == 0) {
                                Location pt2 = center.clone().add(Math.cos(-a) * (radius * 0.65), yLift + 0.55, Math.sin(-a) * (radius * 0.65));
                                world.spawnParticle(Particle.SOUL_FIRE_FLAME, pt2, 1, 0.1, 0.1, 0.1, 0.02);
                            }
                        }

                        if (frame == 2 || frame == 6) {
                            for (Entity e : world.getNearbyEntities(center, 5.4, 3.2, 5.4)) {
                                if (isValidTarget(caster, e) && hit.add(e.getUniqueId())) {
                                    LivingEntity target = (LivingEntity) e;
                                    target.damage(baseDmg * 1.05, caster);
                                    target.setFireTicks(80);
                                    world.spawnParticle(Particle.SWEEP_ATTACK, target.getLocation().add(0, 1.0, 0), 1, 0.2, 0.2, 0.2, 0);
                                }
                            }
                        }
                        frame++;
                    }
                }.runTaskTimer(plugin, 0L, 1L);
            }
            case 2 -> {
                // Chiêu 3: Thủy Trảm — 3D undulating water-dragon wave surging forward + healing mist
                caster.sendActionBar(TextUtil.color("&b💧 &lThủy Trảm&b!"));
                Location origin = caster.getLocation().add(0, 1.0, 0);
                Vector unitDir = safeNormalize(caster.getLocation().getDirection(), new Vector(0, 0, 1));
                Vector right = rightAxis(unitDir);
                world.playSound(origin, Sound.ENTITY_PLAYER_SPLASH_HIGH_SPEED, 1.0f, 1.1f);
                world.playSound(origin, Sound.ITEM_TRIDENT_RIPTIDE_2, 0.8f, 1.25f);

                // Heal caster with aqua spiral droplets
                AttributeInstance maxHp = caster.getAttribute(Attribute.MAX_HEALTH);
                double cap = maxHp != null ? maxHp.getValue() : 20.0;
                caster.setHealth(Math.min(cap, caster.getHealth() + 4.0));
                spawnHorizontalRing(caster.getLocation().add(0, 0.5, 0), 1.2, 12, Color.fromRGB(115, 235, 255), 1.2f);

                Set<UUID> hit = new HashSet<>();
                new BukkitRunnable() {
                    int wave = 0;

                    @Override
                    public void run() {
                        if (wave >= 9) {
                            cancel();
                            return;
                        }
                        double d = 1.2 + wave * 0.9;
                        double crestY = Math.sin(wave * 0.7) * 0.65;
                        Location centerPt = origin.clone().add(unitDir.clone().multiply(d)).add(0, crestY, 0);

                        // Curved water-dragon wave crest across width
                        for (double w = -1.6; w <= 1.6; w += 0.53) {
                            double archY = (1.0 - (w * w) / 3.2) * 0.55;
                            Location pt = centerPt.clone().add(right.clone().multiply(w)).add(0, archY, 0);
                            Color waterCol = (Math.abs(w) < 0.7) ? Color.fromRGB(0, 145, 235) : Color.fromRGB(95, 220, 255);
                            spawnDust(pt, waterCol, 1.55f);
                            world.spawnParticle(Particle.SPLASH, pt, 4, 0.25, 0.2, 0.25, 0.08);
                        }
                        world.spawnParticle(Particle.CLOUD, centerPt.clone().add(0, 0.5, 0), 2, 0.5, 0.15, 0.5, 0.03);

                        for (Entity e : world.getNearbyEntities(centerPt, 2.5, 2.2, 2.5)) {
                            if (isValidTarget(caster, e) && hit.add(e.getUniqueId())) {
                                LivingEntity target = (LivingEntity) e;
                                target.damage(baseDmg * 0.9, caster);
                                target.setVelocity(unitDir.clone().multiply(0.75).setY(0.28));
                            }
                        }
                        wave++;
                    }
                }.runTaskTimer(plugin, 0L, 1L);
            }
            default -> {
                // Chiêu 4: Vô Hạn Thành — 4 crimson-gold Shoji/Torii pillars + rotating slashing domain
                caster.sendActionBar(TextUtil.color("&c⛩ &e&lVô Hạn Thành&c!"));
                Location center = caster.getLocation().clone();
                world.playSound(center, Sound.BLOCK_NOTE_BLOCK_BANJO, 1.0f, 0.55f);
                world.playSound(center, Sound.ENTITY_PLAYER_ATTACK_SWEEP, 1.0f, 0.8f);

                // Pull & slash enemies inside domain
                for (Entity e : world.getNearbyEntities(center, 7.0, 4.5, 7.0)) {
                    if (isValidTarget(caster, e)) {
                        LivingEntity target = (LivingEntity) e;
                        Vector pull = safeNormalize(center.toVector().subtract(target.getLocation().toVector()), new Vector(0, 0.2, 0)).multiply(0.85);
                        target.setVelocity(pull);
                        target.damage(baseDmg * 1.15, caster);
                        Location tMid = target.getLocation().add(0, 1.0, 0);
                        world.spawnParticle(Particle.SWEEP_ATTACK, tMid, 3, 0.45, 0.45, 0.45, 0);
                        spawnDust(tMid, Color.fromRGB(220, 25, 35), 1.7f);
                    }
                }

                // Animated 4 crimson-gold pillars + rotating geometric lattice frame (10 ticks)
                new BukkitRunnable() {
                    int frame = 0;

                    @Override
                    public void run() {
                        if (frame >= 10) {
                            cancel();
                            return;
                        }
                        double rot = frame * 0.12;
                        double r = 5.8;
                        Color crimson = Color.fromRGB(215, 28, 35);
                        Color gold = Color.fromRGB(255, 200, 45);

                        // 4 corner pillars + connecting upper/lower golden beams
                        for (int c = 0; c < 4; c++) {
                            double a = rot + c * (Math.PI / 2.0) + (Math.PI / 4.0);
                            double nextA = a + (Math.PI / 2.0);
                            double px = Math.cos(a) * r;
                            double pz = Math.sin(a) * r;

                            // Vertical crimson pillar
                            for (double y = 0.2; y <= 3.8; y += 0.6) {
                                spawnDust(center.clone().add(px, y, pz), crimson, 1.55f);
                            }
                            // Horizontal golden shoji frame beam connecting to next pillar
                            double nx = Math.cos(nextA) * r;
                            double nz = Math.sin(nextA) * r;
                            for (int s = 1; s <= 4; s++) {
                                double t = s / 5.0;
                                double bx = px + (nx - px) * t;
                                double bz = pz + (nz - pz) * t;
                                spawnDust(center.clone().add(bx, 0.35, bz), gold, 1.35f);
                                spawnDust(center.clone().add(bx, 3.6, bz), gold, 1.35f);
                            }
                        }

                        if (frame % 3 == 0) {
                            world.playSound(center, Sound.BLOCK_NOTE_BLOCK_BANJO, 0.8f, 0.65f + frame * 0.05f);
                            world.spawnParticle(Particle.SWEEP_ATTACK, center.clone().add(0, 1.5, 0), 3, 2.2, 0.8, 2.2, 0);
                        }
                        frame++;
                    }
                }.runTaskTimer(plugin, 0L, 2L);
            }
        }
    }

    private void playSwordDrawVfx(Player player, int mode) {
        Location eye = player.getEyeLocation();
        Vector dir = safeNormalize(eye.getDirection(), new Vector(0, 0, 1));
        Vector right = rightAxis(dir);
        Vector up = upAxis(dir, right);
        Location front = player.getLocation().add(0, 1.15, 0).add(dir.clone().multiply(1.15));
        World world = player.getWorld();

        // Crisp anime blade-unsheathe sound
        world.playSound(front, Sound.ITEM_TRIDENT_RETURN, 0.8f, 1.75f);
        world.playSound(front, Sound.ENTITY_PLAYER_ATTACK_SWEEP, 0.7f, 1.55f);

        Color primary = switch (mode) {
            case 0 -> Color.fromRGB(255, 230, 50);
            case 1 -> Color.fromRGB(255, 80, 20);
            case 2 -> Color.fromRGB(45, 200, 255);
            default -> Color.fromRGB(215, 28, 35);
        };
        Color accent = (mode == 3) ? Color.fromRGB(255, 200, 45) : Color.fromRGB(255, 250, 235);

        // Diagonal unsheathe slash arc right in front of the swordsman
        for (int i = -4; i <= 4; i++) {
            double t = i * 0.24;
            Location pt = front.clone()
                    .add(right.clone().multiply(t))
                    .add(up.clone().multiply(t * 0.65 - (t * t) * 0.2));
            spawnDust(pt, (i % 2 == 0) ? primary : accent, 1.25f);
        }
        world.spawnParticle(Particle.SWEEP_ATTACK, front, 1, 0, 0, 0, 0);
        world.spawnParticle(Particle.END_ROD, front, 4, 0.35, 0.25, 0.35, 0.04);
    }

    private void playSwordStanceSwitchVfx(Player player, int mode) {
        Location base = player.getLocation().add(0, 0.35, 0);
        World world = player.getWorld();
        switch (mode) {
            case 0 -> {
                spawnHorizontalRing(base, 1.35, 14, Color.fromRGB(255, 230, 50), 1.25f);
                world.spawnParticle(Particle.ELECTRIC_SPARK, base.clone().add(0, 0.7, 0), 10, 0.45, 0.4, 0.45, 0.08);
                world.playSound(base, Sound.ENTITY_LIGHTNING_BOLT_IMPACT, 0.45f, 1.85f);
            }
            case 1 -> {
                spawnHorizontalRing(base, 1.35, 14, Color.fromRGB(255, 80, 20), 1.25f);
                world.spawnParticle(Particle.FLAME, base.clone().add(0, 0.7, 0), 10, 0.45, 0.4, 0.45, 0.04);
                world.playSound(base, Sound.ITEM_FIRECHARGE_USE, 0.65f, 1.35f);
            }
            case 2 -> {
                spawnHorizontalRing(base, 1.35, 14, Color.fromRGB(45, 200, 255), 1.25f);
                world.spawnParticle(Particle.SPLASH, base.clone().add(0, 0.7, 0), 12, 0.5, 0.35, 0.5, 0.1);
                world.playSound(base, Sound.ENTITY_PLAYER_SPLASH, 0.7f, 1.45f);
            }
            default -> {
                spawnHorizontalRing(base, 1.35, 14, Color.fromRGB(215, 28, 35), 1.3f);
                spawnHorizontalRing(base.clone().add(0, 0.45, 0), 1.0, 10, Color.fromRGB(255, 200, 45), 1.15f);
                world.spawnParticle(Particle.END_ROD, base.clone().add(0, 0.8, 0), 6, 0.4, 0.4, 0.4, 0.04);
                world.playSound(base, Sound.BLOCK_NOTE_BLOCK_BANJO, 0.85f, 0.8f);
            }
        }
    }

    // ==================== 3D GEOMETRY & SAFETY HELPERS ====================

    private boolean canCastHere(Player player) {
        List<String> disabled = plugin.getConfig().getStringList("general.disabled-worlds");
        if (disabled.contains(player.getWorld().getName())) {
            player.sendActionBar(TextUtil.color("&cKhông thể dùng kỹ năng tại khu vực này."));
            return false;
        }
        if (plugin.getHookManager().isBlockedByClaim(player, player.getLocation())) {
            player.sendActionBar(TextUtil.color("&cKhông thể dùng kỹ năng trong vùng đất của người khác."));
            return false;
        }
        return true;
    }

    private boolean isValidTarget(Player caster, Entity entity) {
        if (!(entity instanceof LivingEntity target) || target.equals(caster) || target.isDead() || target.isInvulnerable()) {
            return false;
        }
        if (target instanceof ArmorStand
                || target instanceof Villager
                || target instanceof WanderingTrader
                || target instanceof Allay
                || target.hasMetadata("NPC")) {
            return false;
        }
        if (target instanceof Tameable tame && tame.isTamed()) {
            return false;
        }
        if (target instanceof Player other) {
            if (!plugin.getConfig().getBoolean("general.allow-pvp-skills", true)) {
                return false;
            }
            if (!caster.getWorld().getPVP() || other.isInvulnerable()) {
                return false;
            }
        }
        return !plugin.getHookManager().isBlockedByClaim(caster, target.getLocation());
    }

    private boolean checkCooldown(Player player, String skillKey, int seconds) {
        String key = player.getUniqueId() + ":" + skillKey;
        long now = System.currentTimeMillis();
        long until = cooldowns.getOrDefault(key, 0L);
        if (now < until) {
            long remain = Math.max(1, (until - now + 999) / 1000);
            player.sendActionBar(TextUtil.color("&e⏳ Hồi chiêu còn &f" + remain + " giây"));
            return false;
        }
        cooldowns.put(key, now + (seconds * 1000L));
        return true;
    }

    public static Vector safeNormalize(Vector v, Vector fallback) {
        if (v == null || v.lengthSquared() < 1.0E-6) {
            return fallback.clone();
        }
        return v.clone().normalize();
    }

    private static Vector rightAxis(Vector forward) {
        Vector upRef = Math.abs(forward.getY()) > 0.95 ? new Vector(1, 0, 0) : new Vector(0, 1, 0);
        return safeNormalize(forward.clone().crossProduct(upRef), new Vector(1, 0, 0));
    }

    private static Vector upAxis(Vector forward, Vector right) {
        return safeNormalize(right.clone().crossProduct(forward), new Vector(0, 1, 0));
    }

    private void spawnRing3D(Location center, Vector right, Vector up, double radius, int points, Color color, float size) {
        double step = (Math.PI * 2.0) / points;
        for (int i = 0; i < points; i++) {
            double a = i * step;
            Vector off = right.clone().multiply(Math.cos(a) * radius)
                    .add(up.clone().multiply(Math.sin(a) * radius));
            spawnDust(center.clone().add(off), color, size);
        }
    }

    private void spawnHorizontalRing(Location center, double radius, int points, Color color, float size) {
        double step = (Math.PI * 2.0) / points;
        for (int i = 0; i < points; i++) {
            double a = i * step;
            spawnDust(center.clone().add(Math.cos(a) * radius, 0, Math.sin(a) * radius), color, size);
        }
    }

    private void spawnDust(Location loc, Color color, float size) {
        loc.getWorld().spawnParticle(Particle.DUST, loc, 1, 0, 0, 0, 0, new Particle.DustOptions(color, size));
    }
}
