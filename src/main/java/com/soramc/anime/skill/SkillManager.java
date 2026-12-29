package com.soramc.anime.skill;

import com.soramc.anime.SoraAnimePlugin;
import com.soramc.anime.item.AnimeItemFactory;
import com.soramc.anime.model.KunaiType;
import com.soramc.anime.model.SkillItemType;
import com.soramc.anime.util.TextUtil;
import com.soramc.anime.vfx.AnimeVfxEngine;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Trident;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 100% of active skills live on dedicated Skill Items / Weapons / 10 Kunai.
 * ZERO bare-hand skills! PlayerInteractEntityEvent is cancelled at LOWEST priority so right-clicking
 * never triggers the server's ride-player/ride-mob plugin when casting.
 * Debounced per-tick to prevent double casting / double sword-mode skips.
 */
public final class SkillManager implements Listener {

    private static final Map<KunaiType, Particle.DustOptions> KUNAI_TRAIL_DUST = new EnumMap<>(KunaiType.class);

    static {
        for (KunaiType kt : KunaiType.values()) {
            Color col = switch (kt) {
                case PHI_LOI_THAN -> Color.fromRGB(255, 220, 45);
                case BUA_NO, HUYET_NGUYET -> Color.fromRGB(235, 40, 45);
                case LOI_DON, BANG_TUYET -> Color.fromRGB(55, 215, 255);
                case HOA_DON -> Color.fromRGB(255, 130, 30);
                case DOC_TO -> Color.fromRGB(60, 235, 110);
                case LUONG_TU, KHOI_MU -> Color.fromRGB(165, 65, 255);
                default -> Color.fromRGB(230, 235, 245);
            };
            KUNAI_TRAIL_DUST.put(kt, new Particle.DustOptions(col, 1.0f));
        }
    }

    private final SoraAnimePlugin plugin;
    private final NamespacedKey kunaiProjKey;
    private final Map<String, Long> cooldowns = new ConcurrentHashMap<>();
    private final Map<UUID, Integer> lastInteractTick = new ConcurrentHashMap<>();

    public SkillManager(SoraAnimePlugin plugin) {
        this.plugin = plugin;
        this.kunaiProjKey = new NamespacedKey(plugin, "kunai_proj");
    }

    public void clearCooldowns(UUID id) {
        String prefix = id.toString() + ":";
        cooldowns.keySet().removeIf(k -> k.startsWith(prefix));
        lastInteractTick.remove(id);
    }

    private boolean markTickHandled(Player p) {
        int nowTick = Bukkit.getCurrentTick();
        Integer prev = lastInteractTick.put(p.getUniqueId(), nowTick);
        return prev == null || prev != nowTick;
    }

    /** Prevent riding players/mobs when holding ANY anime Skill Item or Kunai! */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onRightClickEntity(PlayerInteractEntityEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        Player p = event.getPlayer();
        if (p.getGameMode() == GameMode.SPECTATOR) return;
        if (plugin.getNpcManager().isNpcEntity(event.getRightClicked())) return;
        ItemStack hand = p.getInventory().getItemInMainHand();
        SkillItemType sk = plugin.getItemFactory().getSkillItem(hand);
        KunaiType ku = plugin.getItemFactory().getKunai(hand);
        if (sk != null) {
            event.setCancelled(true);
            if (markTickHandled(p)) handleSkillItemUse(p, hand, sk);
        } else if (ku != null) {
            event.setCancelled(true);
            if (markTickHandled(p)) throwKunai(p, hand, ku);
        }
    }

    @EventHandler(priority = EventPriority.NORMAL)
    public void onRightClick(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        Action a = event.getAction();
        if (a != Action.RIGHT_CLICK_AIR && a != Action.RIGHT_CLICK_BLOCK) return;
        Player p = event.getPlayer();
        if (p.getGameMode() == GameMode.SPECTATOR) return;
        ItemStack hand = p.getInventory().getItemInMainHand();
        SkillItemType sk = plugin.getItemFactory().getSkillItem(hand);
        if (sk != null) {
            event.setCancelled(true);
            if (markTickHandled(p)) handleSkillItemUse(p, hand, sk);
            return;
        }
        KunaiType ku = plugin.getItemFactory().getKunai(hand);
        if (ku != null) {
            event.setCancelled(true);
            if (markTickHandled(p)) throwKunai(p, hand, ku);
        }
    }

    @EventHandler
    public void onTridentLaunch(ProjectileLaunchEvent event) {
        if (event.getEntity() instanceof Trident t && t.getShooter() instanceof Player p) {
            if (plugin.getItemFactory().getKunai(p.getInventory().getItemInMainHand()) != null
                    || plugin.getItemFactory().getKunai(p.getInventory().getItemInOffHand()) != null) {
                event.setCancelled(true);
            }
        }
    }

    @EventHandler
    public void onKunaiHit(ProjectileHitEvent event) {
        if (!(event.getEntity() instanceof Trident t)) return;
        String id = t.getPersistentDataContainer().get(kunaiProjKey, PersistentDataType.STRING);
        if (id == null) return;
        KunaiType type = KunaiType.fromId(id);
        t.remove();
        if (type == null || !(t.getShooter() instanceof Player caster)) return;
        Location hit = t.getLocation();
        Entity hitEntity = event.getHitEntity();
        applyKunaiImpact(caster, type, hit, hitEntity);
    }

    private void handleSkillItemUse(Player p, ItemStack hand, SkillItemType sk) {
        if (plugin.getConfig().getStringList("general.disabled-worlds").contains(p.getWorld().getName())) {
            TextUtil.sendActionBar(p, "&cKhông thể dùng kỹ năng ở thế giới này!");
            return;
        }
        boolean sneak = p.isSneaking();
        if (sk == SkillItemType.NHAT_LUAN_DAO && sneak) {
            int next = plugin.getItemFactory().cycleSwordMode(hand);
            TextUtil.sendActionBar(p, "&eNhật Luân Đao &8→ &c&l" + AnimeItemFactory.SWORD_MODES[next]);
            p.playSound(p.getLocation(), Sound.ITEM_ARMOR_EQUIP_IRON, 1.0f, 1.4f);
            return;
        }
        if (sk == SkillItemType.NHAT_LUAN_DAO && plugin.getItemFactory().getSwordMode(hand) == 3 && !plugin.getCastleManager().isAvailable()) {
            TextUtil.sendActionBar(p, "&cVô Hạn Thành tạm thời chưa sẵn sàng!");
            return;
        }
        String cdKey = p.getUniqueId() + ":" + sk.getId() + (sneak ? ":2" : ":1");
        if (!checkCooldown(p, cdKey, sk.getCooldownSeconds() * 1000L)) return;

        Location eye = p.getEyeLocation();
        Vector dir = AnimeVfxEngine.safeNorm(eye.getDirection(), new Vector(0, 0, 1));

        switch (sk) {
            case NHAT_LUAN_DAO -> castNichirinMode(p, plugin.getItemFactory().getSwordMode(hand), eye, dir);
            case ODM_DUAL_BLADES -> {
                if (!sneak) {
                    Location target = eye.clone().add(dir.clone().multiply(16.0));
                    plugin.getVfx().drawLine(p.getLocation().add(0, 1.0, 0), target, 0.45, Color.fromRGB(220, 226, 236), 0.9f, Particle.CLOUD, true);
                    p.setVelocity(dir.clone().multiply(2.0).setY(Math.max(0.42, dir.getY() * 1.4 + 0.35)));
                    p.getWorld().playSound(p.getLocation(), Sound.ENTITY_FISHING_BOBBER_THROW, 1.4f, 1.6f);
                    p.getWorld().playSound(p.getLocation(), Sound.ENTITY_BREEZE_SHOOT, 1.2f, 1.2f);
                    TextUtil.sendActionBar(p, "&2&lDây Móc Cơ Động 3D!");
                } else {
                    for (int i = 0; i < 4; i++) {
                        plugin.getVfx().drawSlashArc(p.getLocation().add(0, 1.2, 0), dir, 4.2, 340, 28, i * 0.55, Color.fromRGB(210, 240, 255), 1.45f, i == 0 ? Particle.SWEEP_ATTACK : Particle.CRIT);
                    }
                    p.getWorld().playSound(p.getLocation(), Sound.ENTITY_PLAYER_ATTACK_SWEEP, 1.6f, 1.5f);
                    p.setVelocity(dir.clone().multiply(1.45).setY(0.28));
                    for (LivingEntity target : getTargets(p, p.getLocation(), 5.5)) {
                        double dmg = 34.0;
                        if (plugin.getBossManager().isColossalTitan(target) || p.getLocation().getY() > target.getLocation().getY() + 1.8) {
                            dmg *= 1.8;
                            TextUtil.sendActionBar(p, "&4&lCHÍ MẠNG SAU GÁY TITAN! &ex1.8");
                        }
                        damageTarget(p, target, dmg);
                    }
                }
            }
            case GOJO_LUC_NHAN -> {
                if (!sneak) {
                    Location core = eye.clone().add(dir.clone().multiply(2.0));
                    plugin.getVfx().spawnSpinningProp(core, Material.AMETHYST_CLUSTER, "vfx_hollow_purple", 2.0f, 34, true);
                    plugin.getVfx().drawFibonacciSphere(core, 2.2, 48, Color.fromRGB(165, 55, 255), 1.5f, true);
                    plugin.getVfx().drawDoubleHelix(eye, dir, 22.0, 1.2, Color.fromRGB(55, 195, 255), Color.fromRGB(240, 45, 70));
                    p.getWorld().playSound(p.getLocation(), Sound.ENTITY_WARDEN_SONIC_BOOM, 1.6f, 0.8f);
                    for (LivingEntity target : getRayTargets(p, eye, dir, 22.0, 3.2)) {
                        damageTarget(p, target, 36.0);
                    }
                    TextUtil.sendActionBar(p, "&5&lHư Thức: Tử!");
                } else {
                    plugin.getVfx().drawFibonacciSphere(p.getLocation().add(0, 2.0, 0), 7.5, 90, Color.fromRGB(205, 175, 255), 1.2f, true);
                    p.getWorld().playSound(p.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, 2.0f, 0.6f);
                    for (LivingEntity target : getTargets(p, p.getLocation(), 8.0)) {
                        target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 100, 6));
                        target.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 80, 1));
                        damageTarget(p, target, 24.0);
                    }
                    TextUtil.sendActionBar(p, "&d&lVô Lượng Không Xứ!");
                }
            }
            case SAITAMA_GLOVE -> {
                if (!sneak) {
                    plugin.getVfx().drawMachCone(eye, dir, 22.0, 10, Color.fromRGB(255, 145, 35));
                    p.getWorld().playSound(p.getLocation(), Sound.ENTITY_GENERIC_EXPLODE, 1.8f, 0.65f);
                    for (LivingEntity target : getRayTargets(p, eye, dir, 22.0, 3.6)) {
                        damageTarget(p, target, 42.0);
                        target.setVelocity(dir.clone().multiply(1.8).setY(0.55));
                    }
                    TextUtil.sendActionBar(p, "&c&lĐẤM NGHIÊM TÚC!");
                } else {
                    new BukkitRunnable() {
                        int n = 0;
                        @Override public void run() {
                            if (n >= 5 || !p.isOnline()) { cancel(); return; }
                            Vector d = AnimeVfxEngine.safeNorm(p.getEyeLocation().getDirection(), dir);
                            Location c = p.getEyeLocation().add(d.multiply(2.8));
                            plugin.getVfx().drawRing(c, 1.2 + n * 0.25, 16, Color.fromRGB(255, 215, 70), 1.3f, Particle.CRIT, true);
                            p.getWorld().playSound(c, Sound.ENTITY_PLAYER_ATTACK_STRONG, 1.2f, 1.2f + n * 0.1f);
                            for (LivingEntity t : getTargets(p, c, 3.8)) damageTarget(p, t, 11.0);
                            n++;
                        }
                    }.runTaskTimer(plugin, 0L, 4L);
                }
            }
            case TITAN_GAUNTLET -> {
                Location c = p.getLocation();
                if (!sneak) {
                    for (int r = 1; r <= 3; r++) {
                        final int ring = r;
                        new BukkitRunnable() {
                            @Override public void run() {
                                if (c.getWorld() == null) return;
                                plugin.getVfx().drawRing(c, ring * 3.0, 32, Color.fromRGB(255, 95, 45), 1.6f, Particle.CAMPFIRE_COSY_SMOKE, true);
                                c.getWorld().spawnParticle(Particle.EXPLOSION, c.clone().add(0, 0.5, 0), 1, 0.4, 0.2, 0.4, 0, null, true);
                                c.getWorld().playSound(c, Sound.ENTITY_GENERIC_EXPLODE, 1.4f, 0.55f);
                                for (LivingEntity t : getTargets(p, c, ring * 3.2)) {
                                    damageTarget(p, t, 18.0);
                                    Vector push = AnimeVfxEngine.safeDir(c, t.getLocation(), dir);
                                    t.setVelocity(push.multiply(0.9).setY(0.7));
                                }
                            }
                        }.runTaskLater(plugin, r * 4L);
                    }
                    TextUtil.sendActionBar(p, "&4&lĐập Đất Địa Chấn!");
                } else {
                    plugin.getVfx().drawMachCone(eye, dir, 16.0, 8, Color.fromRGB(245, 250, 255));
                    p.getWorld().playSound(c, Sound.ENTITY_ENDER_DRAGON_GROWL, 2.0f, 0.5f);
                    for (LivingEntity t : getTargets(p, c, 10.0)) {
                        t.setFireTicks(100);
                        damageTarget(p, t, 30.0);
                    }
                    TextUtil.sendActionBar(p, "&f&lTiếng Gầm Hơi Nước Titan!");
                }
            }
            case ISAGI_BALL -> {
                plugin.getVfx().drawDoubleHelix(eye, dir, 18.0, 0.8, Color.fromRGB(45, 195, 255), Color.fromRGB(15, 65, 220));
                p.getWorld().playSound(p.getLocation(), Sound.ENTITY_BREEZE_SHOOT, 1.4f, 1.1f);
                if (!sneak) {
                    for (LivingEntity t : getRayTargets(p, eye, dir, 18.0, 2.6)) damageTarget(p, t, 32.0);
                    TextUtil.sendActionBar(p, "&b&lCú Sút Trực Diện!");
                } else {
                    p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 140, 3));
                    p.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, 80, 0));
                    plugin.getVfx().drawRing(p.getLocation().add(0, 1.8, 0), 2.4, 24, Color.fromRGB(55, 225, 255), 1.2f, Particle.END_ROD, true);
                    TextUtil.sendActionBar(p, "&9&lNhãn Quan Metavision!");
                }
            }
            case NAGI_BALL -> {
                Location target = eye.clone().add(dir.clone().multiply(9.0));
                plugin.getVfx().drawFibonacciSphere(target, 2.0, 36, Color.fromRGB(145, 65, 255), 1.4f, true);
                p.getWorld().playSound(target, Sound.ENTITY_ENDERMAN_TELEPORT, 1.5f, 0.6f);
                for (LivingEntity t : getTargets(p, target, 7.0)) {
                    Vector pull = AnimeVfxEngine.safeDir(t.getLocation(), target, dir).multiply(1.1);
                    t.setVelocity(pull);
                    damageTarget(p, t, sneak ? 34.0 : 22.0);
                }
                TextUtil.sendActionBar(p, sneak ? "&d&lVô-Lê Xoay Hai Nhịp!" : "&5&lHãm Bóng Hố Đen!");
            }
            case MAID_TRAY -> {
                Location c = p.getLocation();
                plugin.getVfx().drawRing(c, 6.0, 42, Color.fromRGB(255, 165, 215), 1.3f, Particle.HEART, true);
                p.getWorld().playSound(c, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1.4f, 1.3f);
                if (!sneak) {
                    for (Player ally : p.getWorld().getPlayers()) {
                        if (ally.getLocation().distanceSquared(c) <= 49.0) {
                            ally.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 120, 2));
                            ally.removePotionEffect(PotionEffectType.POISON);
                        }
                    }
                    TextUtil.sendActionBar(p, "&d&lHồi Máu Cánh Hoa!");
                } else {
                    for (LivingEntity t : getTargets(p, c, 6.5)) {
                        Vector push = AnimeVfxEngine.safeDir(c, t.getLocation(), dir);
                        t.setVelocity(push.multiply(1.3).setY(0.5));
                        damageTarget(p, t, 22.0);
                    }
                    TextUtil.sendActionBar(p, "&d&lSóng Dọn Dẹp!");
                }
            }
            case BUTLER_WATCH -> {
                if (!sneak) {
                    for (int i = -2; i <= 2; i++) {
                        Vector d = dir.clone().rotateAroundY(Math.toRadians(i * 10));
                        plugin.getVfx().drawLine(eye, eye.clone().add(d.clone().multiply(14.0)), 0.5, Color.fromRGB(220, 230, 245), 1.1f, Particle.CRIT, true);
                        for (LivingEntity t : getRayTargets(p, eye, d, 14.0, 1.8)) damageTarget(p, t, 14.0);
                    }
                    p.getWorld().playSound(p.getLocation(), Sound.ENTITY_ARROW_SHOOT, 1.4f, 1.8f);
                    TextUtil.sendActionBar(p, "&f&lPhóng 5 Dao Bạc!");
                } else {
                    Location c = p.getLocation();
                    plugin.getVfx().spawnSpinningProp(c.clone().add(0, 0.2, 0), Material.CLOCK, "vfx_clock_face", 3.2f, 80, true);
                    new BukkitRunnable() {
                        int t = 0;
                        @Override public void run() {
                            if (t >= 60 || c.getWorld() == null) { cancel(); return; }
                            plugin.getVfx().drawClockFace(c, 7.0, t * 0.22, Color.fromRGB(255, 205, 65), Color.fromRGB(255, 255, 255));
                            t += 6;
                        }
                    }.runTaskTimer(plugin, 0L, 6L);
                    p.getWorld().playSound(c, Sound.BLOCK_BELL_USE, 1.8f, 0.6f);
                    for (LivingEntity t : getTargets(p, c, 8.0)) {
                        t.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 100, 6));
                        damageTarget(p, t, 18.0);
                    }
                    TextUtil.sendActionBar(p, "&6&lNgưng Đọng Thời Gian!");
                }
            }
            case NARUTO_CHAKRA -> {
                if (!sneak) {
                    Location core = eye.clone().add(dir.clone().multiply(3.0));
                    plugin.getVfx().drawFibonacciSphere(core, 1.8, 36, Color.fromRGB(55, 210, 255), 1.4f, true);
                    plugin.getVfx().drawDoubleHelix(eye, dir, 16.0, 0.9, Color.fromRGB(255, 195, 40), Color.fromRGB(55, 210, 255));
                    p.getWorld().playSound(core, Sound.ENTITY_WIND_CHARGE_WIND_BURST, 1.6f, 0.8f);
                    for (LivingEntity t : getRayTargets(p, eye, dir, 16.0, 3.0)) damageTarget(p, t, 36.0);
                    TextUtil.sendActionBar(p, "&b&lLoa Toàn Hoàn!");
                } else {
                    plugin.getVfx().drawRing(p.getLocation(), 5.5, 36, Color.fromRGB(255, 145, 20), 1.5f, Particle.FLAME, true);
                    p.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, 160, 2));
                    p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 160, 2));
                    p.getWorld().playSound(p.getLocation(), Sound.ENTITY_BLAZE_AMBIENT, 1.6f, 0.6f);
                    TextUtil.sendActionBar(p, "&6&lBộc Phát Cửu Vĩ!");
                }
            }
            case AKATSUKI_RING -> {
                Location c = p.getLocation();
                if (!sneak) {
                    plugin.getVfx().drawRing(c, 8.5, 48, Color.fromRGB(220, 55, 255), 1.5f, Particle.END_ROD, true);
                    c.getWorld().spawnParticle(Particle.SONIC_BOOM, c.clone().add(0, 1.2, 0), 1, 0, 0, 0, 0, null, true);
                    p.getWorld().playSound(c, Sound.ENTITY_WARDEN_SONIC_BOOM, 1.5f, 1.0f);
                    for (LivingEntity t : getTargets(p, c, 9.0)) {
                        Vector push = AnimeVfxEngine.safeDir(c, t.getLocation(), dir);
                        t.setVelocity(push.multiply(2.0).setY(0.65));
                        damageTarget(p, t, 32.0);
                    }
                    TextUtil.sendActionBar(p, "&f&lThần La Thiên Chinh!");
                } else {
                    plugin.getVfx().drawFibonacciSphere(eye.clone().add(dir.clone().multiply(6.0)), 2.8, 42, Color.fromRGB(20, 15, 30), 1.6f, false);
                    for (LivingEntity t : getRayTargets(p, eye, dir, 14.0, 3.2)) {
                        t.setFireTicks(140);
                        t.addPotionEffect(new PotionEffect(PotionEffectType.WITHER, 100, 2));
                        damageTarget(p, t, 30.0);
                    }
                    TextUtil.sendActionBar(p, "&4&lThiên Chiếu!");
                }
            }
            case KIEM_KUSANAGI -> {
                if (!sneak) {
                    Location end = eye.clone().add(dir.clone().multiply(16.0));
                    plugin.getVfx().drawJaggedLightning(eye, end, Color.fromRGB(70, 215, 255), 8);
                    p.getWorld().playSound(eye, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 1.2f, 1.5f);
                    for (LivingEntity t : getRayTargets(p, eye, dir, 16.0, 2.5)) damageTarget(p, t, 34.0);
                    TextUtil.sendActionBar(p, "&b&lThiên Điểu Kusanagi!");
                } else {
                    p.setVelocity(dir.clone().multiply(2.1).setY(0.28));
                    Location end = eye.clone().add(dir.clone().multiply(10.0));
                    plugin.getVfx().drawJaggedLightning(p.getLocation().add(0, 1.0, 0), end, Color.fromRGB(115, 235, 255), 6);
                    p.getWorld().playSound(p.getLocation(), Sound.ENTITY_LIGHTNING_BOLT_IMPACT, 1.3f, 1.6f);
                    for (LivingEntity t : getRayTargets(p, eye, dir, 10.0, 3.0)) {
                        damageTarget(p, t, 30.0);
                        t.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 40, 2));
                    }
                    TextUtil.sendActionBar(p, "&b&lLôi Kiếm Lướt Sét!");
                }
            }
            case DAI_DAO_SAMEHADA -> {
                if (!sneak) {
                    plugin.getVfx().drawSlashArc(p.getLocation().add(0, 1.2, 0), dir, 4.5, 160, 26, 0.2, Color.fromRGB(35, 130, 235), 1.5f, Particle.SPLASH);
                    double healed = 0;
                    for (LivingEntity t : getTargets(p, p.getLocation(), 5.5)) {
                        damageTarget(p, t, 32.0);
                        healed += 2.5;
                    }
                    if (healed > 0) healPlayer(p, Math.min(8.0, healed));
                    TextUtil.sendActionBar(p, "&3&lSamehada Trảm Hút Máu!");
                } else {
                    plugin.getVfx().drawDoubleHelix(eye, dir, 16.0, 1.3, Color.fromRGB(25, 145, 245), Color.fromRGB(95, 225, 255));
                    p.getWorld().playSound(p.getLocation(), Sound.ENTITY_DOLPHIN_SPLASH, 1.6f, 0.8f);
                    for (LivingEntity t : getRayTargets(p, eye, dir, 16.0, 3.2)) {
                        damageTarget(p, t, 34.0);
                        t.setVelocity(dir.clone().multiply(1.3).setY(0.45));
                    }
                    TextUtil.sendActionBar(p, "&3&lSóng Cá Mập Càn Quét!");
                }
            }
            case QUAT_GUNBAI -> {
                if (!sneak) {
                    plugin.getVfx().drawMachCone(eye, dir, 15.0, 7, Color.fromRGB(255, 85, 35));
                    p.getWorld().playSound(p.getLocation(), Sound.ITEM_FIRECHARGE_USE, 1.5f, 0.8f);
                    for (LivingEntity t : getRayTargets(p, eye, dir, 15.0, 3.0)) {
                        t.setFireTicks(80);
                        t.setVelocity(dir.clone().multiply(1.5).setY(0.5));
                        damageTarget(p, t, 30.0);
                    }
                    TextUtil.sendActionBar(p, "&c&lHỏa Long Phong Gunbai!");
                } else {
                    Location c = p.getLocation();
                    plugin.getVfx().drawRing(c, 6.5, 36, Color.fromRGB(240, 245, 255), 1.45f, Particle.CLOUD, true);
                    p.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 80, 2));
                    p.getWorld().playSound(c, Sound.ENTITY_BREEZE_DEFLECT, 1.6f, 0.9f);
                    for (LivingEntity t : getTargets(p, c, 6.5)) {
                        Vector push = AnimeVfxEngine.safeDir(c, t.getLocation(), dir);
                        t.setVelocity(push.multiply(1.8).setY(0.55));
                        damageTarget(p, t, 26.0);
                    }
                    TextUtil.sendActionBar(p, "&f&lPhản Đòn Gió Gunbai!");
                }
            }
            case LUOI_HAI_HIDAN -> {
                if (!sneak) {
                    plugin.getVfx().drawSlashArc(p.getLocation().add(0, 1.2, 0), dir, 5.0, 240, 30, 0.4, Color.fromRGB(220, 25, 45), 1.55f, Particle.DAMAGE_INDICATOR);
                    for (LivingEntity t : getTargets(p, p.getLocation(), 5.8)) {
                        t.addPotionEffect(new PotionEffect(PotionEffectType.WITHER, 80, 1));
                        damageTarget(p, t, 32.0);
                    }
                    TextUtil.sendActionBar(p, "&4&lHuyết Trảm Hidan!");
                } else {
                    Location c = p.getLocation();
                    plugin.getVfx().drawRing(c, 5.5, 36, Color.fromRGB(190, 15, 30), 1.5f, Particle.DAMAGE_INDICATOR, true);
                    p.getWorld().playSound(c, Sound.ENTITY_WITHER_AMBIENT, 1.2f, 0.7f);
                    double stolen = 0.0;
                    for (LivingEntity t : getTargets(p, c, 6.0)) {
                        t.addPotionEffect(new PotionEffect(PotionEffectType.WITHER, 100, 2));
                        damageTarget(p, t, 28.0);
                        stolen += 3.0;
                    }
                    if (stolen > 0) healPlayer(p, Math.min(10.0, stolen));
                    TextUtil.sendActionBar(p, "&4&lNghi Thức Hiến Tế Hidan!");
                }
            }
            case GAY_LUC_DAO -> {
                if (!sneak) {
                    Location core = eye.clone().add(dir.clone().multiply(4.0));
                    plugin.getVfx().spawnSpinningProp(core, Material.OBSIDIAN, "vfx_truth_orb", 1.8f, 36, true);
                    plugin.getVfx().drawFibonacciSphere(core, 2.4, 44, Color.fromRGB(165, 55, 255), 1.45f, true);
                    for (LivingEntity t : getRayTargets(p, eye, dir, 20.0, 3.5)) damageTarget(p, t, 38.0);
                    TextUtil.sendActionBar(p, "&6&lCầu Đạo Ngọc Lục Đạo!");
                } else {
                    Location c = p.getLocation();
                    plugin.getVfx().drawRing(c, 8.5, 44, Color.fromRGB(255, 200, 60), 1.6f, Particle.END_ROD, true);
                    plugin.getVfx().drawJaggedLightning(c.clone().add(0, 14, 0), c, Color.fromRGB(255, 215, 75), 9);
                    p.getWorld().playSound(c, Sound.ENTITY_GENERIC_EXPLODE, 1.6f, 0.6f);
                    for (LivingEntity t : getTargets(p, c, 8.5)) {
                        damageTarget(p, t, 36.0);
                        t.setVelocity(new Vector(0, 0.85, 0));
                    }
                    TextUtil.sendActionBar(p, "&6&lLục Đạo Chấn Thiên!");
                }
            }
        }
    }

    private void castNichirinMode(Player p, int mode, Location eye, Vector dir) {
        switch (mode) {
            case 0 -> {
                Location end = eye.clone().add(dir.clone().multiply(16.0));
                plugin.getVfx().drawJaggedLightning(eye, end, Color.fromRGB(255, 220, 50), 9);
                plugin.getVfx().spawnSpinningProp(eye.clone().add(dir.clone().multiply(2.0)), Material.GOLD_INGOT, "vfx_slash_arc_gold", 2.0f, 12, false);
                p.getWorld().playSound(eye, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 1.4f, 1.4f);
                for (LivingEntity t : getRayTargets(p, eye, dir, 16.0, 2.8)) damageTarget(p, t, 34.0);
                TextUtil.sendActionBar(p, "&e&lThức 1: Sét Vàng!");
            }
            case 1 -> {
                plugin.getVfx().drawSlashArc(p.getLocation().add(0, 1.2, 0), dir, 4.8, 320, 32, 0.0, Color.fromRGB(255, 115, 25), 1.6f, Particle.FLAME);
                plugin.getVfx().spawnSpinningProp(p.getLocation().add(0, 1.2, 0), Material.BLAZE_POWDER, "vfx_slash_arc_fire", 2.2f, 16, true);
                p.getWorld().playSound(p.getLocation(), Sound.ITEM_FIRECHARGE_USE, 1.6f, 0.8f);
                for (LivingEntity t : getTargets(p, p.getLocation(), 5.8)) {
                    t.setFireTicks(100);
                    damageTarget(p, t, 36.0);
                }
                TextUtil.sendActionBar(p, "&c&lThức 2: Bánh Xe Hỏa Thần!");
            }
            case 2 -> {
                plugin.getVfx().drawDoubleHelix(eye, dir, 14.0, 1.2, Color.fromRGB(45, 210, 255), Color.fromRGB(20, 115, 240));
                plugin.getVfx().spawnSpinningProp(eye.clone().add(dir.clone().multiply(2.5)), Material.HEART_OF_THE_SEA, "vfx_slash_arc_water", 2.0f, 14, false);
                p.getWorld().playSound(p.getLocation(), Sound.ENTITY_DOLPHIN_SPLASH, 1.6f, 1.1f);
                healPlayer(p, 4.0);
                for (LivingEntity t : getRayTargets(p, eye, dir, 14.0, 3.0)) damageTarget(p, t, 32.0);
                TextUtil.sendActionBar(p, "&b&lThức 3: Thủy Trảm Long!");
            }
            default -> {
                if (!plugin.getCastleManager().isAvailable()) {
                    TextUtil.sendActionBar(p, "&cVô Hạn Thành tạm thời chưa sẵn sàng!");
                    return;
                }
                List<Player> victims = new ArrayList<>();
                victims.add(p);
                for (LivingEntity t : getTargets(p, p.getLocation(), 8.5)) {
                    damageTarget(p, t, 28.0);
                    if (t instanceof Player tp && plugin.getConfig().getBoolean("general.allow-pvp-skills", true)) {
                        victims.add(tp);
                    }
                }
                int secs = plugin.getConfig().getInt("infinity-castle.sword-duration-seconds", 20);
                plugin.getCastleManager().dropPlayersIntoCastle(victims, secs, "Nhật Luân Đao • Rơi vào Vô Hạn Thành!", false);
            }
        }
    }

    private void throwKunai(Player p, ItemStack hand, KunaiType type) {
        if (plugin.getConfig().getStringList("general.disabled-worlds").contains(p.getWorld().getName())) {
            TextUtil.sendActionBar(p, "&cKhông thể phóng Kunai ở thế giới này!");
            return;
        }
        if (!checkCooldown(p, p.getUniqueId() + ":k:" + type.getId(), type.getCooldownTicks() * 50L)) return;
        if (hand.getAmount() > 1) {
            hand.setAmount(hand.getAmount() - 1);
        } else {
            p.getInventory().setItemInMainHand(null);
        }
        Vector dir = AnimeVfxEngine.safeNorm(p.getEyeLocation().getDirection(), new Vector(0, 0, 1));
        Location spawn = p.getEyeLocation().add(dir.clone().multiply(0.6));
        Trident proj = p.getWorld().spawn(spawn, Trident.class, t -> {
            t.setShooter(p);
            t.setVelocity(dir.clone().multiply(2.4));
            t.setPickupStatus(Trident.PickupStatus.DISALLOWED);
            t.getPersistentDataContainer().set(kunaiProjKey, PersistentDataType.STRING, type.getId());
        });
        p.getWorld().playSound(spawn, Sound.ITEM_TRIDENT_THROW, 1.0f, 1.5f);
        Particle.DustOptions dust = KUNAI_TRAIL_DUST.getOrDefault(type, new Particle.DustOptions(Color.WHITE, 1.0f));
        new BukkitRunnable() {
            int ticks = 0;
            @Override public void run() {
                if (!proj.isValid() || ticks++ > 60) { cancel(); return; }
                proj.getWorld().spawnParticle(Particle.DUST, proj.getLocation(), 1, 0, 0, 0, 0, dust, false);
            }
        }.runTaskTimer(plugin, 1L, 1L);
    }

    private void applyKunaiImpact(Player caster, KunaiType type, Location hit, Entity directTarget) {
        if (hit.getWorld() == null) return;
        if (directTarget instanceof LivingEntity le && !directTarget.equals(caster) && !le.isDead()
                && !plugin.getNpcManager().isNpcEntity(directTarget)) {
            boolean blockedPvp = directTarget instanceof Player && !plugin.getConfig().getBoolean("general.allow-pvp-skills", true);
            boolean blockedClaim = !plugin.getBossManager().isBossOrMinion(directTarget) && plugin.getHookManager().isBlockedByClaim(caster, directTarget);
            if (!blockedPvp && !blockedClaim) {
                damageTarget(caster, le, type.getDamage());
            }
        }
        switch (type) {
            case THUONG -> hit.getWorld().playSound(hit, Sound.ITEM_TRIDENT_HIT, 0.9f, 1.4f);
            case BUA_NO -> {
                plugin.getVfx().drawRing(hit, 2.0, 18, Color.fromRGB(255, 45, 45), 1.3f, null, true);
                hit.getWorld().playSound(hit, Sound.ENTITY_TNT_PRIMED, 1.2f, 1.5f);
                new BukkitRunnable() {
                    @Override public void run() {
                        if (hit.getWorld() == null) return;
                        hit.getWorld().spawnParticle(Particle.EXPLOSION_EMITTER, hit, 1, 0, 0, 0, 0, null, true);
                        hit.getWorld().playSound(hit, Sound.ENTITY_GENERIC_EXPLODE, 1.4f, 1.0f);
                        if (caster.isOnline() && caster.getWorld().equals(hit.getWorld())) {
                            for (LivingEntity t : getTargets(caster, hit, 4.5)) damageTarget(caster, t, 22.0);
                        }
                    }
                }.runTaskLater(plugin, 20L);
            }
            case PHI_LOI_THAN -> {
                if (!caster.isOnline() || !caster.getWorld().equals(hit.getWorld())) return;
                if (plugin.getConfig().getStringList("general.disabled-worlds").contains(hit.getWorld().getName())) return;
                Location tp = hit.clone();
                if (tp.getBlock().getType().isSolid()) tp.add(0, 1.0, 0);
                tp.setYaw(caster.getLocation().getYaw());
                tp.setPitch(caster.getLocation().getPitch());
                plugin.getVfx().drawJaggedLightning(caster.getLocation(), tp, Color.fromRGB(255, 220, 45), 7);
                caster.teleport(tp);
                tp.getWorld().playSound(tp, Sound.ENTITY_ENDERMAN_TELEPORT, 1.2f, 1.4f);
                tp.getWorld().strikeLightningEffect(tp);
            }
            case KHOI_MU -> {
                hit.getWorld().spawnParticle(Particle.CAMPFIRE_COSY_SMOKE, hit, 45, 2.2, 1.4, 2.2, 0.02, null, true);
                hit.getWorld().playSound(hit, Sound.ENTITY_BREEZE_DEFLECT, 1.2f, 0.7f);
                if (caster.isOnline()) caster.addPotionEffect(new PotionEffect(PotionEffectType.INVISIBILITY, 60, 0));
                for (LivingEntity t : getTargets(caster, hit, 5.0)) t.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 70, 0));
            }
            case LOI_DON -> {
                List<LivingEntity> chain = getTargets(caster, hit, 6.5);
                Location prev = hit;
                for (int i = 0; i < Math.min(3, chain.size()); i++) {
                    LivingEntity t = chain.get(i);
                    plugin.getVfx().drawJaggedLightning(prev, t.getLocation().add(0, 1, 0), Color.fromRGB(65, 220, 255), 5);
                    damageTarget(caster, t, 18.0);
                    prev = t.getLocation().add(0, 1, 0);
                }
            }
            case BANG_TUYET -> {
                plugin.getVfx().drawFibonacciSphere(hit, 2.2, 28, Color.fromRGB(165, 235, 255), 1.3f, false);
                for (LivingEntity t : getTargets(caster, hit, 4.5)) t.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 90, 3));
            }
            case HOA_DON -> {
                plugin.getVfx().drawRing(hit, 4.0, 28, Color.fromRGB(255, 115, 25), 1.4f, Particle.FLAME, true);
                for (LivingEntity t : getTargets(caster, hit, 4.5)) {
                    t.setFireTicks(100);
                    damageTarget(caster, t, 14.0);
                }
            }
            case DOC_TO -> {
                plugin.getVfx().drawRing(hit, 3.5, 24, Color.fromRGB(65, 235, 105), 1.3f, Particle.HAPPY_VILLAGER, true);
                for (LivingEntity t : getTargets(caster, hit, 4.2)) {
                    t.addPotionEffect(new PotionEffect(PotionEffectType.POISON, 100, 2));
                    t.addPotionEffect(new PotionEffect(PotionEffectType.WITHER, 60, 0));
                }
            }
            case HUYET_NGUYET -> {
                Vector dir = caster.isOnline() ? caster.getEyeLocation().getDirection() : new Vector(0, 0, 1);
                plugin.getVfx().drawSlashArc(hit, dir, 3.2, 160, 20, 0.3, Color.fromRGB(220, 25, 45), 1.4f, null);
                if (caster.isOnline()) healPlayer(caster, 4.0);
            }
            case LUONG_TU -> {
                plugin.getVfx().drawRing(hit, 5.0, 30, Color.fromRGB(175, 65, 255), 1.4f, Particle.PORTAL, true);
                for (LivingEntity t : getTargets(caster, hit, 6.0)) {
                    Vector pull = AnimeVfxEngine.safeDir(t.getLocation(), hit, new Vector(0, 0.3, 0)).multiply(1.2);
                    t.setVelocity(pull);
                }
            }
        }
    }

    private List<LivingEntity> getTargets(Player caster, Location center, double radius) {
        List<LivingEntity> out = new ArrayList<>();
        if (center.getWorld() == null) return out;
        for (Entity e : center.getWorld().getNearbyEntities(center, radius, radius, radius)) {
            if (!(e instanceof LivingEntity le) || e.equals(caster) || le.isDead()) continue;
            if (plugin.getNpcManager().isNpcEntity(e)) continue;
            if (e instanceof Player && !plugin.getConfig().getBoolean("general.allow-pvp-skills", true)) continue;
            if (!plugin.getBossManager().isBossOrMinion(e) && plugin.getHookManager().isBlockedByClaim(caster, e)) continue;
            out.add(le);
        }
        return out;
    }

    private List<LivingEntity> getRayTargets(Player caster, Location start, Vector dir, double len, double width) {
        List<LivingEntity> out = new ArrayList<>();
        Vector d = AnimeVfxEngine.safeNorm(dir, new Vector(0, 0, 1));
        for (LivingEntity le : getTargets(caster, start.clone().add(d.clone().multiply(len * 0.5)), len * 0.65)) {
            Vector to = le.getLocation().add(0, le.getHeight() * 0.5, 0).toVector().subtract(start.toVector());
            double proj = to.dot(d);
            if (proj < 0 || proj > len) continue;
            double perp = to.clone().subtract(d.clone().multiply(proj)).length();
            if (perp <= width) out.add(le);
        }
        return out;
    }

    private void damageTarget(Player caster, LivingEntity target, double amount) {
        if (target.isDead()) return;
        target.damage(amount, caster);
    }

    private static void healPlayer(Player p, double amount) {
        AttributeInstance inst = p.getAttribute(Attribute.MAX_HEALTH);
        double max = inst != null ? inst.getValue() : 20.0;
        p.setHealth(Math.min(max, p.getHealth() + amount));
    }

    private boolean checkCooldown(Player p, String key, long ms) {
        long now = System.currentTimeMillis();
        Long until = cooldowns.get(key);
        if (until != null && until > now) {
            double left = (until - now) / 1000.0;
            TextUtil.sendActionBar(p, "&7Hồi chiêu: &e" + String.format("%.1fs", left));
            return false;
        }
        cooldowns.put(key, now + ms);
        return true;
    }
}
