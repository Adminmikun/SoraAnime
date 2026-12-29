package com.soramc.anime.armor;

import com.soramc.anime.SoraAnimePlugin;
import com.soramc.anime.model.AnimeSetType;
import com.soramc.anime.util.TextUtil;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Passive armor buffs ONLY (ZERO bare-hand skills -> never conflicts with ride-player/mob plugin!).
 * Also handles:
 *  - Custom Titan 2.8x AttributeModifier transformation (crash-safe, never mutates baseValue)
 *  - Java 3D ItemDisplay back-piece passenger for the 11 user .bbmodel armor sets (world/passenger safe)
 *  - Subtle 3D geometric aura (force=false for low bandwidth) & Maid team regeneration
 */
public final class ArmorEffectTask extends BukkitRunnable {

    private final SoraAnimePlugin plugin;
    private final NamespacedKey keyTitanScale;
    private final NamespacedKey keyTitanStep;
    private final NamespacedKey keyTitanReach;
    private final Set<UUID> transformedTitans = ConcurrentHashMap.newKeySet();
    private final Map<UUID, ItemDisplay> bodyDisplays = new HashMap<>();
    private final Map<UUID, AnimeSetType> bodyDisplaySet = new HashMap<>();
    private int tick = 0;

    public ArmorEffectTask(SoraAnimePlugin plugin) {
        this.plugin = plugin;
        this.keyTitanScale = new NamespacedKey(plugin, "titan_scale");
        this.keyTitanStep = new NamespacedKey(plugin, "titan_step");
        this.keyTitanReach = new NamespacedKey(plugin, "titan_reach");
    }

    @Override
    public void run() {
        tick++;
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (p.isDead()) continue;
            AnimeSetType fullSet = plugin.getItemFactory().getFullEquippedSet(p, true);
            syncTitanTransform(p, fullSet == AnimeSetType.CUSTOM_TITAN);
            syncBackDisplay(p, fullSet);
            if (fullSet == null) continue;

            // Refresh passive potion effects cleanly
            PotionEffectType e1 = fullSet.getEffect1();
            PotionEffectType e2 = fullSet.getEffect2();
            if (e1 != null) p.addPotionEffect(new PotionEffect(e1, 65, fullSet.getAmp1(), true, false, false));
            if (e2 != null) p.addPotionEffect(new PotionEffect(e2, 65, fullSet.getAmp2(), true, false, false));

            // Subtle thematic geometric aura (force=false to avoid flooding distant clients)
            Location loc = p.getLocation();
            if (tick % 2 == 0) {
                switch (fullSet) {
                    case GOJO, GOJO_SHINJUKU -> plugin.getVfx().drawRing(loc, 1.0, 12, Color.fromRGB(165, 60, 255), 0.7f, Particle.END_ROD, false);
                    case BLUELOCK_U20, BLUELOCK_TEAM_Z, BLUELOCK_BM -> plugin.getVfx().drawRing(loc, 1.0, 10, Color.fromRGB(45, 195, 255), 0.7f, null, false);
                    case BLUELOCK_NAGI -> plugin.getVfx().drawRing(loc, 1.0, 10, Color.fromRGB(150, 75, 255), 0.75f, Particle.WITCH, false);
                    case SAITAMA, SAITAMA_SERIOUS -> p.getWorld().spawnParticle(Particle.FLAME, loc.clone().add(0, 1.1, 0), 3, 0.35, 0.45, 0.35, 0.01, null, false);
                    case CUSTOM_TITAN -> p.getWorld().spawnParticle(Particle.CLOUD, loc.clone().add(0, 3.6, 0), 5, 0.65, 0.6, 0.65, 0.03, null, false);
                    case AOT_SCOUT -> p.getWorld().spawnParticle(Particle.CLOUD, loc.clone().add(0, 0.9, 0), 2, 0.25, 0.2, 0.25, 0.01, null, false);
                    case NARUTO_KURAMA -> p.getWorld().spawnParticle(Particle.FLAME, loc.clone().add(0, 1.0, 0), 4, 0.35, 0.5, 0.35, 0.02, null, false);
                    case AKATSUKI -> plugin.getVfx().drawRing(loc, 1.1, 10, Color.fromRGB(220, 30, 45), 0.7f, Particle.ASH, false);
                    case MAID_NU, MAID_NU_SAKURA, MAID_NAM -> {
                        p.getWorld().spawnParticle(Particle.CHERRY_LEAVES, loc.clone().add(0, 1.3, 0), 4, 0.5, 0.4, 0.5, 0.02, null, false);
                        if (tick % 4 == 0) {
                            for (Player ally : p.getWorld().getPlayers()) {
                                if (ally.getLocation().distanceSquared(loc) <= 36.0 && !ally.isDead()) {
                                    ally.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 50, 0, true, false));
                                }
                            }
                        }
                    }
                    case BUTLER_NAM -> plugin.getVfx().drawRing(loc, 0.9, 8, Color.fromRGB(255, 205, 65), 0.65f, null, false);
                }
            }
        }
    }

    private void syncTitanTransform(Player p, boolean shouldBeTitan) {
        UUID id = p.getUniqueId();
        boolean currentlyTitan = transformedTitans.contains(id);
        if (shouldBeTitan && !currentlyTitan) {
            transformedTitans.add(id);
            double scale = plugin.getConfig().getDouble("titan-transform.player-scale", 2.8);
            double step = plugin.getConfig().getDouble("titan-transform.player-step-height", 1.8);
            double reach = plugin.getConfig().getDouble("titan-transform.player-entity-range", 5.5);

            applyDeltaModifier(p, Attribute.SCALE, keyTitanScale, scale - 1.0);
            applyDeltaModifier(p, Attribute.STEP_HEIGHT, keyTitanStep, step - 0.6);
            applyDeltaModifier(p, Attribute.ENTITY_INTERACTION_RANGE, keyTitanReach, reach - 3.0);

            Location loc = p.getLocation();
            p.getWorld().strikeLightningEffect(loc);
            plugin.getVfx().drawJaggedLightning(loc.clone().add(0, 16, 0), loc, Color.fromRGB(255, 215, 50), 10);
            plugin.getVfx().drawRing(loc, 3.6, 36, Color.fromRGB(255, 225, 110), 1.6f, Particle.CLOUD, true);
            p.getWorld().playSound(loc, Sound.ENTITY_ENDER_DRAGON_GROWL, 1.5f, 0.55f);
            TextUtil.sendActionBar(p, "&4&lBIẾN HÌNH TITAN &e(" + scale + "x)!");
        } else if (!shouldBeTitan && currentlyTitan) {
            resetTitanScale(p);
        }
    }

    public void resetTitanScale(Player p) {
        transformedTitans.remove(p.getUniqueId());
        removeModifier(p, Attribute.SCALE, keyTitanScale);
        removeModifier(p, Attribute.STEP_HEIGHT, keyTitanStep);
        removeModifier(p, Attribute.ENTITY_INTERACTION_RANGE, keyTitanReach);
    }

    private void syncBackDisplay(Player p, AnimeSetType set) {
        if (!plugin.getConfig().getBoolean("custom-models.armor-3d-body-display", true)) {
            removeDisplay(p.getUniqueId());
            return;
        }
        AnimeSetType wanted = (set != null && set.hasUserModel()) ? set : null;
        UUID id = p.getUniqueId();
        ItemDisplay cur = bodyDisplays.get(id);
        if (wanted == null) {
            removeDisplay(id);
            return;
        }
        if (cur != null && cur.isValid() && cur.getWorld().equals(p.getWorld())
                && p.getPassengers().contains(cur) && bodyDisplaySet.get(id) == wanted) {
            return;
        }
        removeDisplay(id);
        float s = (wanted == AnimeSetType.CUSTOM_TITAN)
                ? (float) plugin.getConfig().getDouble("titan-transform.player-scale", 2.8)
                : 1.0f;
        ItemStack backItem = new ItemStack(Material.LEATHER_CHESTPLATE);
        ItemMeta meta = backItem.getItemMeta();
        NamespacedKey key = NamespacedKey.fromString("soramc:armor_" + wanted.getId() + "_body3d");
        if (meta != null && key != null) {
            meta.setItemModel(key);
            backItem.setItemMeta(meta);
        }
        ItemDisplay d = p.getWorld().spawn(p.getLocation(), ItemDisplay.class, disp -> {
            disp.setItemStack(backItem);
            disp.setBillboard(Display.Billboard.FIXED);
            disp.setPersistent(false);
            disp.setTransformation(new Transformation(
                    new Vector3f(0f, -0.52f * s, 0f),
                    new AxisAngle4f(0f, 0f, 1f, 0f),
                    new Vector3f(s, s, s),
                    new AxisAngle4f(0f, 0f, 1f, 0f)
            ));
        });
        p.addPassenger(d);
        bodyDisplays.put(id, d);
        bodyDisplaySet.put(id, wanted);
    }

    public void removeDisplay(UUID id) {
        ItemDisplay d = bodyDisplays.remove(id);
        bodyDisplaySet.remove(id);
        if (d != null && d.isValid()) d.remove();
    }

    public void cleanupAll() {
        for (ItemDisplay d : bodyDisplays.values()) {
            if (d != null && d.isValid()) d.remove();
        }
        bodyDisplays.clear();
        bodyDisplaySet.clear();
        for (UUID id : transformedTitans) {
            Player p = Bukkit.getPlayer(id);
            if (p != null) {
                removeModifier(p, Attribute.SCALE, keyTitanScale);
                removeModifier(p, Attribute.STEP_HEIGHT, keyTitanStep);
                removeModifier(p, Attribute.ENTITY_INTERACTION_RANGE, keyTitanReach);
            }
        }
        transformedTitans.clear();
    }

    private static void applyDeltaModifier(Player p, Attribute attr, NamespacedKey key, double delta) {
        AttributeInstance inst = p.getAttribute(attr);
        if (inst == null) return;
        inst.removeModifier(key);
        if (Math.abs(delta) < 1e-6) return;
        inst.addTransientModifier(new AttributeModifier(key, delta, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.ANY));
    }

    private static void removeModifier(Player p, Attribute attr, NamespacedKey key) {
        AttributeInstance inst = p.getAttribute(attr);
        if (inst != null) {
            inst.removeModifier(key);
        }
    }
}
