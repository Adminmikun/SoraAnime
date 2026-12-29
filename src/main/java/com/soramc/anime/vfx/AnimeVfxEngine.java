package com.soramc.anime.vfx;

import com.soramc.anime.SoraAnimePlugin;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Precision geometric particle engine (safe zero-vector guards, uniform arc spacing,
 * smooth interpolated 3D ItemDisplay VFX, and configurable force flag for TPS/bandwidth).
 */
public final class AnimeVfxEngine {

    private final SoraAnimePlugin plugin;
    private final Set<ItemDisplay> activeDisplays = ConcurrentHashMap.newKeySet();

    public AnimeVfxEngine(SoraAnimePlugin plugin) {
        this.plugin = plugin;
    }

    public static Vector safeDir(Location from, Location to, Vector fallback) {
        if (from == null || to == null || from.getWorld() == null || !from.getWorld().equals(to.getWorld())) {
            return safeNorm(fallback, new Vector(0, 0, 1));
        }
        Vector v = to.toVector().subtract(from.toVector());
        return safeNorm(v, fallback);
    }

    public static Vector safeNorm(Vector v, Vector fallback) {
        if (v == null || v.lengthSquared() < 1e-6) {
            if (fallback != null && fallback.lengthSquared() >= 1e-6) {
                return fallback.clone().normalize();
            }
            return new Vector(0, 0, 1);
        }
        return v.clone().normalize();
    }

    public void drawFibonacciSphere(Location center, double radius, int points, Color color, float size, boolean coreEndRod) {
        drawFibonacciSphere(center, radius, points, color, size, coreEndRod, true);
    }

    public void drawFibonacciSphere(Location center, double radius, int points, Color color, float size, boolean coreEndRod, boolean force) {
        World w = center.getWorld();
        if (w == null || points <= 0) return;
        Particle.DustOptions dust = new Particle.DustOptions(color, size);
        double golden = Math.PI * (3.0 - Math.sqrt(5.0));
        for (int i = 0; i < points; i++) {
            double y = 1.0 - (i / (double) Math.max(1, points - 1)) * 2.0;
            double r = Math.sqrt(Math.max(0.0, 1.0 - y * y));
            double theta = golden * i;
            double x = Math.cos(theta) * r * radius;
            double z = Math.sin(theta) * r * radius;
            Location pt = center.clone().add(x, y * radius, z);
            w.spawnParticle(Particle.DUST, pt, 1, 0, 0, 0, 0, dust, force);
            if (coreEndRod && i % 6 == 0) {
                w.spawnParticle(Particle.END_ROD, pt, 1, 0, 0, 0, 0, null, force);
            }
        }
    }

    public void drawRing(Location center, double radius, int points, Color color, float size, Particle accent) {
        drawRing(center, radius, points, color, size, accent, true);
    }

    public void drawRing(Location center, double radius, int points, Color color, float size, Particle accent, boolean force) {
        World w = center.getWorld();
        if (w == null || points <= 0) return;
        Particle.DustOptions dust = new Particle.DustOptions(color, size);
        for (int i = 0; i < points; i++) {
            double angle = (2.0 * Math.PI * i) / points;
            Location pt = center.clone().add(Math.cos(angle) * radius, 0.05, Math.sin(angle) * radius);
            w.spawnParticle(Particle.DUST, pt, 1, 0, 0, 0, 0, dust, force);
            if (accent != null && i % 4 == 0) {
                w.spawnParticle(accent, pt, 1, 0, 0, 0, 0, null, force);
            }
        }
    }

    /** Roman numeral clock face: 2 concentric rings + 12 exact 3-dot hour ticks + animated hands. */
    public void drawClockFace(Location center, double radius, double minuteAngleRad, Color rimColor, Color handColor) {
        World w = center.getWorld();
        if (w == null) return;
        drawRing(center, radius, 36, rimColor, 1.35f, Particle.END_ROD, true);
        drawRing(center, radius * 0.84, 28, rimColor, 0.9f, null, true);
        Particle.DustOptions tickDust = new Particle.DustOptions(Color.WHITE, 1.25f);
        double[] tickRadii = {0.84, 0.91, 0.98};
        for (int h = 0; h < 12; h++) {
            double a = (2.0 * Math.PI * h) / 12.0;
            for (double d : tickRadii) {
                Location pt = center.clone().add(Math.cos(a) * radius * d, 0.08, Math.sin(a) * radius * d);
                w.spawnParticle(Particle.DUST, pt, 1, 0, 0, 0, 0, tickDust, true);
            }
        }
        drawLine(center.clone().add(0, 0.12, 0),
                center.clone().add(Math.cos(minuteAngleRad) * radius * 0.78, 0.12, Math.sin(minuteAngleRad) * radius * 0.78),
                0.35, handColor, 1.3f, null, true);
        double hourAng = minuteAngleRad / 12.0;
        drawLine(center.clone().add(0, 0.12, 0),
                center.clone().add(Math.cos(hourAng) * radius * 0.48, 0.12, Math.sin(hourAng) * radius * 0.48),
                0.35, Color.fromRGB(255, 195, 50), 1.6f, null, true);
    }

    public void drawSlashArc(Location center, Vector forward, double radius, double arcDeg, int points,
                             double rollRad, Color color, float size, Particle accent) {
        World w = center.getWorld();
        if (w == null || points <= 0) return;
        Vector dir = safeNorm(forward, new Vector(0, 0, 1));
        Vector worldUp = Math.abs(dir.getY()) > 0.95 ? new Vector(1, 0, 0) : new Vector(0, 1, 0);
        Vector right = safeNorm(dir.clone().crossProduct(worldUp), new Vector(1, 0, 0));
        Vector up = safeNorm(right.clone().crossProduct(dir), new Vector(0, 1, 0));
        Vector rRot = right.clone().multiply(Math.cos(rollRad)).add(up.clone().multiply(Math.sin(rollRad)));
        double half = Math.toRadians(arcDeg) * 0.5;
        Particle.DustOptions dust = new Particle.DustOptions(color, size);
        for (int i = 0; i <= points; i++) {
            double t = -half + (2.0 * half * i) / points;
            Vector offset = dir.clone().multiply(Math.cos(t) * radius).add(rRot.clone().multiply(Math.sin(t) * radius));
            Location pt = center.clone().add(offset);
            w.spawnParticle(Particle.DUST, pt, 1, 0, 0, 0, 0, dust, true);
            if (accent != null && i % 4 == 0) {
                w.spawnParticle(accent, pt, 1, 0, 0, 0, 0, null, true);
            }
        }
    }

    /** Shockwave cone expanding evenly along direction with uniform arc-length density. */
    public void drawMachCone(Location origin, Vector direction, double length, int rings, Color color) {
        World w = origin.getWorld();
        if (w == null || rings <= 0) return;
        Vector dir = safeNorm(direction, new Vector(0, 0, 1));
        Vector ref = Math.abs(dir.getY()) > 0.95 ? new Vector(1, 0, 0) : new Vector(0, 1, 0);
        Vector u = safeNorm(dir.clone().crossProduct(ref), new Vector(1, 0, 0));
        Vector v = safeNorm(u.clone().crossProduct(dir), new Vector(0, 1, 0));
        Particle.DustOptions dust = new Particle.DustOptions(color, 1.55f);
        for (int r = 1; r <= rings; r++) {
            double dist = (length / rings) * r;
            double radius = 0.65 + (r * 0.58);
            Location c = origin.clone().add(dir.clone().multiply(dist));
            int pts = Math.max(12, (int) Math.ceil((2.0 * Math.PI * radius) / 0.55));
            for (int i = 0; i < pts; i++) {
                double a = (2.0 * Math.PI * i) / pts;
                Vector offset = u.clone().multiply(Math.cos(a) * radius).add(v.clone().multiply(Math.sin(a) * radius));
                w.spawnParticle(Particle.DUST, c.clone().add(offset), 1, 0, 0, 0, 0, dust, true);
            }
            if (r == 1 || r == rings / 2) {
                w.spawnParticle(Particle.SONIC_BOOM, c, 1, 0, 0, 0, 0, null, true);
            }
        }
    }

    public void drawJaggedLightning(Location from, Location to, Color color, int segments) {
        World w = from.getWorld();
        if (w == null || !w.equals(to.getWorld()) || segments <= 0) return;
        Vector diff = to.toVector().subtract(from.toVector());
        Location prev = from.clone();
        for (int i = 1; i <= segments; i++) {
            double t = i / (double) segments;
            Location next = from.clone().add(diff.clone().multiply(t));
            if (i < segments) {
                next.add((Math.random() - 0.5) * 0.9, (Math.random() - 0.5) * 0.9, (Math.random() - 0.5) * 0.9);
            }
            drawLine(prev, next, 0.28, color, 1.4f, Particle.ELECTRIC_SPARK, true);
            prev = next;
        }
    }

    /** Dual phase-shifted helices along a ray. */
    public void drawDoubleHelix(Location start, Vector dir, double length, double radius, Color c1, Color c2) {
        World w = start.getWorld();
        if (w == null) return;
        Vector d = safeNorm(dir, new Vector(0, 0, 1));
        Vector ref = Math.abs(d.getY()) > 0.95 ? new Vector(1, 0, 0) : new Vector(0, 1, 0);
        Vector u = safeNorm(d.clone().crossProduct(ref), new Vector(1, 0, 0));
        Vector v = safeNorm(u.clone().crossProduct(d), new Vector(0, 1, 0));
        Particle.DustOptions d1 = new Particle.DustOptions(c1, 1.3f);
        Particle.DustOptions d2 = new Particle.DustOptions(c2, 1.3f);
        int steps = (int) Math.max(12, length * 3.5);
        for (int i = 0; i <= steps; i++) {
            double t = i / (double) steps;
            double ang = t * Math.PI * 6.0;
            Location base = start.clone().add(d.clone().multiply(t * length));
            Vector o1 = u.clone().multiply(Math.cos(ang) * radius).add(v.clone().multiply(Math.sin(ang) * radius));
            w.spawnParticle(Particle.DUST, base.clone().add(o1), 1, 0, 0, 0, 0, d1, true);
            w.spawnParticle(Particle.DUST, base.clone().subtract(o1), 1, 0, 0, 0, 0, d2, true);
        }
    }

    public void drawLine(Location a, Location b, double step, Color color, float size, Particle accent, boolean force) {
        World w = a.getWorld();
        if (w == null || !w.equals(b.getWorld())) return;
        Vector dir = b.toVector().subtract(a.toVector());
        double dist = dir.length();
        if (dist < 0.05) return;
        double safeStep = Math.max(0.10, step);
        dir.normalize();
        Particle.DustOptions dust = new Particle.DustOptions(color, size);
        int count = 0;
        for (double d = 0; d <= dist; d += safeStep) {
            Location pt = a.clone().add(dir.clone().multiply(d));
            w.spawnParticle(Particle.DUST, pt, 1, 0, 0, 0, 0, dust, force);
            if (accent != null && count % 4 == 0) {
                w.spawnParticle(accent, pt, 1, 0, 0, 0, 0, null, force);
            }
            count++;
        }
    }

    public ItemDisplay spawnSpinningProp(Location loc, Material fallbackMat, String customModelId,
                                         float scale, int durationTicks, boolean spin) {
        World w = loc.getWorld();
        if (w == null) return null;
        ItemStack stack = new ItemStack(fallbackMat);
        if (customModelId != null && plugin.getConfig().getBoolean("custom-models.unprovided-vfx-displays", false)) {
            ItemMeta m = stack.getItemMeta();
            NamespacedKey nk = NamespacedKey.fromString("soramc:" + customModelId);
            if (m != null && nk != null) {
                m.setItemModel(nk);
                stack.setItemMeta(m);
            }
        }
        ItemDisplay disp = w.spawn(loc, ItemDisplay.class, d -> {
            d.setItemStack(stack);
            d.setBillboard(Display.Billboard.FIXED);
            d.setBrightness(new Display.Brightness(15, 15));
            d.setPersistent(false);
            d.setInterpolationDelay(0);
            d.setInterpolationDuration(2);
            d.setTransformation(new Transformation(
                    new Vector3f(0, 0, 0),
                    new AxisAngle4f(0, 0, 1, 0),
                    new Vector3f(scale, scale, scale),
                    new AxisAngle4f(0, 0, 1, 0)
            ));
        });
        activeDisplays.add(disp);
        new BukkitRunnable() {
            int t = 0;
            @Override
            public void run() {
                if (!disp.isValid() || t >= durationTicks) {
                    activeDisplays.remove(disp);
                    if (disp.isValid()) disp.remove();
                    cancel();
                    return;
                }
                if (spin) {
                    float ang = t * 0.25f;
                    disp.setInterpolationDelay(0);
                    disp.setInterpolationDuration(2);
                    disp.setTransformation(new Transformation(
                            new Vector3f(0, 0, 0),
                            new AxisAngle4f(ang, 0, 1, 0),
                            new Vector3f(scale, scale, scale),
                            new AxisAngle4f(ang * 0.4f, 1, 0, 0)
                    ));
                }
                t += 2;
            }
        }.runTaskTimer(plugin, 1L, 2L);
        return disp;
    }

    public void cleanupAll() {
        for (ItemDisplay d : activeDisplays) {
            if (d != null && d.isValid()) {
                d.remove();
            }
        }
        activeDisplays.clear();
    }
}
