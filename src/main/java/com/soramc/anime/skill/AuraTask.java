package com.soramc.anime.skill;

import com.soramc.anime.SoraAnimePlugin;
import com.soramc.anime.item.AnimeItemFactory;
import com.soramc.anime.model.AnimeSetType;
import com.soramc.anime.model.NarutoWeaponType;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;

/**
 * Smooth, TPS-safe 3D particle aura for Premium Anime sets and AoE team healing for Premium Maid sets.
 * Runs every 4 ticks (5 FPS) for fluid anime-style ribbons/orbits; Maid healing pulses every 32 ticks (~1.6s).
 */
public final class AuraTask extends BukkitRunnable {

    private final SoraAnimePlugin plugin;
    private final AnimeItemFactory factory;
    private int tickStep = 0;

    public AuraTask(SoraAnimePlugin plugin, AnimeItemFactory factory) {
        this.plugin = plugin;
        this.factory = factory;
    }

    @Override
    public void run() {
        tickStep++;
        double angle = (tickStep * 0.28) % (Math.PI * 2.0);
        boolean healPulse = (tickStep % 8 == 0);
        boolean accentTick = (tickStep % 2 == 0);

        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!player.isOnline() || player.isDead() || player.isInvisible()) {
                continue;
            }
            AnimeSetType set = factory.getActivePremiumSet(player);
            if (set != null) {
                spawnSetAura(player, set, angle, accentTick);
                if (healPulse && set.isMaidSet()) {
                    pulseMaidHeal(player, set);
                }
            }
            ItemStack mainHand = player.getInventory().getItemInMainHand();
            if (factory.isInfinitySword(mainHand)) {
                spawnHeldSwordAura(player, factory.getSwordMode(mainHand), angle, accentTick);
            } else {
                NarutoWeaponType nw = factory.getNarutoWeapon(mainHand);
                if (nw != null) {
                    spawnHeldNarutoWeaponAura(player, nw, angle, accentTick);
                }
            }
        }
    }

    private void spawnSetAura(Player player, AnimeSetType set, double angle, boolean accentTick) {
        Location base = player.getLocation().add(0, 1.0, 0);
        World world = player.getWorld();
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);
        double x = cos * 0.95;
        double z = sin * 0.95;
        double waveY = Math.sin(angle * 2.0) * 0.35;

        switch (set) {
            case GOJO, GOJO_SHINJUKU -> {
                // Tilted 3D Blue (Thương) + Red (Hách) twin orbits + violet crown glint
                spawnDust(base.clone().add(x, waveY, z), Color.fromRGB(0, 212, 255), 1.15f);
                spawnDust(base.clone().add(-x, -waveY, -z), Color.fromRGB(255, 40, 85), 1.15f);
                if (accentTick) {
                    spawnDust(base.clone().add(Math.cos(angle * 1.5) * 0.45, 0.95, Math.sin(angle * 1.5) * 0.45),
                            Color.fromRGB(175, 55, 255), 1.0f);
                }
            }
            case SAITAMA -> {
                // Rising golden-crimson hero aura spiral + fiery ground embers
                double spiralY = ((tickStep % 12) / 12.0) * 1.7 - 0.85;
                spawnDust(base.clone().add(x * 0.9, spiralY, z * 0.9), Color.fromRGB(255, 210, 40), 1.2f);
                spawnDust(base.clone().add(-x * 0.9, -spiralY * 0.8, -z * 0.9), Color.fromRGB(255, 65, 30), 1.15f);
                if (accentTick) {
                    world.spawnParticle(Particle.FLAME, base.clone().add(0, -0.75, 0), 2, 0.4, 0.1, 0.4, 0.02);
                }
            }
            case BLUELOCK -> {
                // Rising electric-blue egoist double helix
                double spiralY = ((tickStep % 10) / 10.0) * 1.6 - 0.8;
                spawnDust(base.clone().add(x * 0.85, spiralY, z * 0.85), Color.fromRGB(0, 205, 255), 1.1f);
                spawnDust(base.clone().add(-x * 0.85, spiralY, -z * 0.85), Color.fromRGB(25, 118, 225), 1.1f);
                if (accentTick) {
                    world.spawnParticle(Particle.ELECTRIC_SPARK, base.clone().add(x * 0.5, 0.2, z * 0.5), 1, 0.15, 0.2, 0.15, 0.03);
                }
            }
            case BLUELOCK_BM -> {
                // Rising crimson-gold imperial double helix
                double spiralY = ((tickStep % 10) / 10.0) * 1.6 - 0.8;
                spawnDust(base.clone().add(x * 0.85, spiralY, z * 0.85), Color.fromRGB(235, 45, 45), 1.1f);
                spawnDust(base.clone().add(-x * 0.85, spiralY, -z * 0.85), Color.fromRGB(255, 205, 45), 1.1f);
                if (accentTick) {
                    world.spawnParticle(Particle.ELECTRIC_SPARK, base.clone().add(-x * 0.5, 0.2, -z * 0.5), 1, 0.15, 0.2, 0.15, 0.03);
                }
            }
            case MAID_NU -> {
                // Soft pastel-pink ribbon + gentle cherry blossom petals
                spawnDust(base.clone().add(x * 0.9, waveY * 0.8, z * 0.9), Color.fromRGB(255, 175, 215), 1.05f);
                spawnDust(base.clone().add(-x * 0.9, -waveY * 0.8, -z * 0.9), Color.fromRGB(255, 240, 248), 0.95f);
                if (accentTick) {
                    world.spawnParticle(Particle.CHERRY_LEAVES, base.clone().add(0, 0.55, 0), 3, 0.6, 0.45, 0.6, 0.02);
                }
            }
            case MAID_NU_SAKURA -> {
                // Rich sakura-rose twin petal spiral + dense falling cherry blossoms
                spawnDust(base.clone().add(x * 0.95, waveY, z * 0.95), Color.fromRGB(255, 130, 190), 1.15f);
                spawnDust(base.clone().add(-x * 0.95, -waveY, -z * 0.95), Color.fromRGB(255, 195, 225), 1.05f);
                world.spawnParticle(Particle.CHERRY_LEAVES, base.clone().add(0, 0.6, 0), 3, 0.65, 0.5, 0.65, 0.025);
            }
            case MAID_NAM -> {
                // Ruby-pink ribbon + floating hearts
                spawnDust(base.clone().add(x * 0.9, waveY * 0.8, z * 0.9), Color.fromRGB(255, 95, 135), 1.05f);
                spawnDust(base.clone().add(-x * 0.9, -waveY * 0.8, -z * 0.9), Color.fromRGB(255, 185, 205), 0.95f);
                if (tickStep % 3 == 0) {
                    world.spawnParticle(Particle.HEART, base.clone().add(x * 0.65, 0.65, z * 0.65), 1, 0.1, 0.1, 0.1, 0.0);
                }
            }
            case BUTLER_NAM -> {
                // Golden pocket-watch floor rune + floating silver END_ROD stars
                spawnDust(base.clone().add(x * 0.95, -0.75, z * 0.95), Color.fromRGB(255, 215, 70), 1.05f);
                spawnDust(base.clone().add(-x * 0.95, -0.75, -z * 0.95), Color.fromRGB(240, 244, 250), 0.95f);
                if (accentTick) {
                    world.spawnParticle(Particle.END_ROD, base.clone().add(x * 0.55, 0.45, z * 0.55), 1, 0.05, 0.05, 0.05, 0.01);
                }
            }
            case NARUTO_KURAMA -> {
                // Blazing golden-orange nine-tails chakra helix + flame wisps
                double spiralY = ((tickStep % 10) / 10.0) * 1.7 - 0.8;
                spawnDust(base.clone().add(x * 0.95, spiralY, z * 0.95), Color.fromRGB(255, 145, 0), 1.2f);
                spawnDust(base.clone().add(-x * 0.95, -spiralY * 0.7, -z * 0.95), Color.fromRGB(255, 220, 65), 1.1f);
                if (accentTick) {
                    world.spawnParticle(Particle.FLAME, base.clone().add(0, -0.5, 0), 2, 0.45, 0.25, 0.45, 0.02);
                }
            }
            case AKATSUKI -> {
                // Crimson cloud embers + dark obsidian mist
                spawnDust(base.clone().add(x * 0.95, waveY, z * 0.95), Color.fromRGB(215, 15, 25), 1.15f);
                spawnDust(base.clone().add(-x * 0.95, -waveY, -z * 0.95), Color.fromRGB(30, 25, 38), 1.2f);
                if (accentTick) {
                    world.spawnParticle(Particle.SMOKE, base.clone().add(0, -0.4, 0), 2, 0.4, 0.25, 0.4, 0.015);
                }
            }
        }
    }

    private void pulseMaidHeal(Player caster, AnimeSetType set) {
        if (plugin.getConfig().getStringList("general.disabled-worlds").contains(caster.getWorld().getName())) {
            return;
        }
        double radius = plugin.getConfig().getDouble("skills.maid-heal-radius", 6.0);
        double healAmount = plugin.getConfig().getDouble("skills.maid-heal-amount", 1.5);
        double radiusSq = radius * radius;
        World world = caster.getWorld();

        for (Player target : world.getPlayers()) {
            if (target.isDead()) {
                continue;
            }
            if (target.getLocation().distanceSquared(caster.getLocation()) > radiusSq) {
                continue;
            }
            AttributeInstance maxHpAttr = target.getAttribute(Attribute.MAX_HEALTH);
            double maxHp = maxHpAttr != null ? maxHpAttr.getValue() : 20.0;
            if (target.getHealth() < maxHp) {
                target.setHealth(Math.min(maxHp, target.getHealth() + healAmount));
                world.spawnParticle(Particle.HEART, target.getLocation().add(0, 1.9, 0), 2, 0.25, 0.15, 0.25, 0.0);
            }
            target.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 55, 0, true, false, false));
        }

        // Graceful expanding healing ring around caster
        Location loc = caster.getLocation().add(0, 0.18, 0);
        Color ringCol = switch (set) {
            case MAID_NAM -> Color.fromRGB(255, 105, 140);
            case MAID_NU_SAKURA -> Color.fromRGB(255, 135, 195);
            default -> Color.fromRGB(255, 180, 220);
        };
        for (int i = 0; i < 14; i++) {
            double a = i * ((Math.PI * 2.0) / 14.0);
            spawnDust(loc.clone().add(Math.cos(a) * 1.75, 0, Math.sin(a) * 1.75), ringCol, 1.05f);
        }
    }

    private void spawnHeldSwordAura(Player player, int mode, double angle, boolean accentTick) {
        Location eye = player.getEyeLocation();
        Vector dir = SkillManager.safeNormalize(eye.getDirection(), new Vector(0, 0, 1));
        Vector upRef = Math.abs(dir.getY()) > 0.95 ? new Vector(1, 0, 0) : new Vector(0, 1, 0);
        Vector right = SkillManager.safeNormalize(dir.clone().crossProduct(upRef), new Vector(1, 0, 0));

        // Anchor softly near the player's right hand / blade side
        Location bladeAnchor = player.getLocation().add(0, 1.05, 0)
                .add(right.clone().multiply(0.55))
                .add(dir.clone().multiply(0.35));
        double ox = Math.cos(angle * 2.0) * 0.28;
        double oy = Math.sin(angle * 2.0) * 0.25;
        double oz = Math.sin(angle * 2.0) * 0.28;
        Location sparkLoc = bladeAnchor.clone().add(ox, oy, oz);
        World world = player.getWorld();

        switch (mode) {
            case 0 -> {
                // Sét Vàng
                spawnDust(sparkLoc, Color.fromRGB(255, 230, 50), 0.95f);
                if (accentTick) {
                    world.spawnParticle(Particle.ELECTRIC_SPARK, bladeAnchor, 2, 0.22, 0.25, 0.22, 0.04);
                }
            }
            case 1 -> {
                // Hỏa Thần
                spawnDust(sparkLoc, Color.fromRGB(255, 85, 20), 0.95f);
                if (accentTick) {
                    world.spawnParticle(Particle.FLAME, bladeAnchor, 1, 0.18, 0.2, 0.18, 0.02);
                }
            }
            case 2 -> {
                // Thủy Trảm
                spawnDust(sparkLoc, Color.fromRGB(45, 200, 255), 0.95f);
                if (accentTick) {
                    world.spawnParticle(Particle.SPLASH, bladeAnchor, 2, 0.2, 0.2, 0.2, 0.05);
                }
            }
            default -> {
                // Vô Hạn Thành
                Color col = accentTick ? Color.fromRGB(215, 28, 35) : Color.fromRGB(255, 200, 45);
                spawnDust(sparkLoc, col, 1.0f);
                if (accentTick) {
                    world.spawnParticle(Particle.END_ROD, bladeAnchor, 1, 0.18, 0.22, 0.18, 0.01);
                }
            }
        }
    }

    private void spawnHeldNarutoWeaponAura(Player player, NarutoWeaponType weapon, double angle, boolean accentTick) {
        Location eye = player.getEyeLocation();
        Vector dir = SkillManager.safeNormalize(eye.getDirection(), new Vector(0, 0, 1));
        Vector upRef = Math.abs(dir.getY()) > 0.95 ? new Vector(1, 0, 0) : new Vector(0, 1, 0);
        Vector right = SkillManager.safeNormalize(dir.clone().crossProduct(upRef), new Vector(1, 0, 0));

        Location anchor = player.getLocation().add(0, 1.05, 0)
                .add(right.clone().multiply(0.55))
                .add(dir.clone().multiply(0.35));
        Location spark = anchor.clone().add(Math.cos(angle * 2.0) * 0.28, Math.sin(angle * 2.0) * 0.24, Math.sin(angle * 2.0) * 0.28);
        World world = player.getWorld();

        spawnDust(spark, accentTick ? weapon.getPrimaryColor() : weapon.getSecondaryColor(), 1.0f);
        if (!accentTick) {
            return;
        }
        switch (weapon) {
            case KUNAI_PHI_LOI_THAN, KIEM_KUSANAGI -> world.spawnParticle(Particle.ELECTRIC_SPARK, anchor, 2, 0.2, 0.22, 0.2, 0.04);
            case DAI_DAO_SAMEHADA -> world.spawnParticle(Particle.SPLASH, anchor, 2, 0.2, 0.2, 0.2, 0.05);
            case QUAT_GUNBAI -> world.spawnParticle(Particle.FLAME, anchor, 1, 0.18, 0.2, 0.18, 0.02);
            case LUOI_HAI_HIDAN -> world.spawnParticle(Particle.CRIT, anchor, 2, 0.2, 0.2, 0.2, 0.04);
            case GAY_LUC_DAO -> world.spawnParticle(Particle.END_ROD, anchor, 1, 0.2, 0.22, 0.2, 0.01);
        }
    }

    private void spawnDust(Location loc, Color color, float size) {
        loc.getWorld().spawnParticle(Particle.DUST, loc, 1, 0, 0, 0, 0, new Particle.DustOptions(color, size));
    }
}
