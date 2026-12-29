package com.soramc.anime.castle;

import com.soramc.anime.SoraAnimePlugin;
import com.soramc.anime.util.TextUtil;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.GameRules;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.entity.Player;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;

import java.time.Duration;
import java.util.Collection;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * REAL Infinity Castle (Vô Hạn Thành) void world dimension.
 * Uses Paper 26.2 GameRules API, cancels pending drop tasks cleanly, validates return world,
 * and separates boss-triggered players from manual /anime castle or sword-triggered players.
 */
public final class InfinityCastleManager {

    private final SoraAnimePlugin plugin;
    private World castleWorld;
    private final Map<UUID, Location> savedReturnLocations = new ConcurrentHashMap<>();
    private final Map<UUID, Integer> returnTasks = new ConcurrentHashMap<>();
    private final Map<UUID, Integer> pendingDropTasks = new ConcurrentHashMap<>();
    private final Set<UUID> bossCastlePlayers = ConcurrentHashMap.newKeySet();

    public InfinityCastleManager(SoraAnimePlugin plugin) {
        this.plugin = plugin;
    }

    public void initialize() {
        if (!plugin.getConfig().getBoolean("infinity-castle.enabled", true)) {
            return;
        }
        String worldName = plugin.getConfig().getString("infinity-castle.world-name", "soraanime_infinity_castle");
        World existing = Bukkit.getWorld(worldName);
        if (existing != null) {
            this.castleWorld = existing;
        } else {
            WorldCreator wc = new WorldCreator(worldName);
            wc.generator(new VoidChunkGenerator());
            wc.environment(World.Environment.THE_END);
            this.castleWorld = wc.createWorld();
        }
        if (this.castleWorld != null) {
            castleWorld.setGameRule(GameRules.ADVANCE_TIME, false);
            castleWorld.setGameRule(GameRules.ADVANCE_WEATHER, false);
            castleWorld.setGameRule(GameRules.SPAWN_MOBS, false);
            castleWorld.setGameRule(GameRules.KEEP_INVENTORY, true);
            castleWorld.setTime(18000L);
            buildArenaArchitecture(castleWorld);
        }
    }

    private void buildArenaArchitecture(World w) {
        if (w.getBlockAt(0, 63, 0).getType() == Material.POLISHED_BLACKSTONE) {
            return;
        }
        int baseY = 64;
        for (int x = -18; x <= 18; x++) {
            for (int z = -18; z <= 18; z++) {
                double d = Math.hypot(x, z);
                if (d <= 18.2) {
                    boolean border = d >= 16.5;
                    boolean cross = Math.abs(x) <= 2 || Math.abs(z) <= 2;
                    Material floor = border ? Material.DARK_OAK_PLANKS
                            : (cross ? Material.RED_NETHER_BRICKS : ((Math.abs(x) + Math.abs(z)) % 2 == 0 ? Material.POLISHED_BLACKSTONE : Material.SPRUCE_PLANKS));
                    w.getBlockAt(x, baseY - 1, z).setType(floor, false);
                    if (border && (Math.abs(x) + Math.abs(z)) % 3 == 0) {
                        w.getBlockAt(x, baseY, z).setType(Material.DARK_OAK_FENCE, false);
                    }
                }
            }
        }
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                if (Math.abs(x) == 2 || Math.abs(z) == 2) {
                    w.getBlockAt(x, baseY - 1, z).setType(Material.SHROOMLIGHT, false);
                }
            }
        }
        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int[] dir : dirs) {
            int dx = dir[0], dz = dir[1];
            for (int layerY : new int[]{baseY + 9, baseY + 17}) {
                for (int i = 10; i <= 26; i++) {
                    for (int side = -2; side <= 2; side++) {
                        int bx = dx * i + (dz != 0 ? side : 0);
                        int bz = dz * i + (dx != 0 ? side : 0);
                        w.getBlockAt(bx, layerY, bz).setType(Math.abs(side) == 2 ? Material.DARK_OAK_LOG : Material.DARK_OAK_PLANKS, false);
                        if (Math.abs(side) == 2 && i % 2 == 0) {
                            w.getBlockAt(bx, layerY + 1, bz).setType(Material.DARK_OAK_FENCE, false);
                        }
                    }
                }
            }
            for (int y = baseY; y <= baseY + 28; y++) {
                for (int side = -9; side <= 9; side++) {
                    int wx = dx * 24 + (dz != 0 ? side : 0);
                    int wz = dz * 24 + (dx != 0 ? side : 0);
                    boolean frame = Math.abs(side) == 9 || Math.abs(side) == 3 || y % 6 == 0;
                    w.getBlockAt(wx, y, wz).setType(frame ? Material.DARK_OAK_PLANKS : Material.SHROOMLIGHT, false);
                }
            }
        }
        Random rng = new Random(2026262L);
        for (int i = 0; i < 36; i++) {
            double ang = (Math.PI * 2.0 * i) / 36.0;
            double r = 10.0 + rng.nextDouble() * 14.0;
            int lx = (int) Math.round(Math.cos(ang) * r);
            int lz = (int) Math.round(Math.sin(ang) * r);
            int ly = baseY + 7 + rng.nextInt(18);
            w.getBlockAt(lx, ly, lz).setType(Material.LANTERN, false);
            w.getBlockAt(lx, ly + 1, lz).setType(Material.IRON_CHAIN, false);
        }
        for (int x = -14; x <= 14; x += 7) {
            for (int z = -14; z <= 14; z++) {
                w.getBlockAt(x, baseY + 26, z).setType(Material.DARK_OAK_PLANKS, false);
                w.getBlockAt(z, baseY + 26, x).setType(Material.DARK_OAK_PLANKS, false);
            }
        }
    }

    public boolean isAvailable() {
        return castleWorld != null;
    }

    public void dropPlayersIntoCastle(Collection<Player> targets, int durationSeconds, String reasonTitle, boolean fromBoss) {
        if (castleWorld == null || targets.isEmpty()) return;
        int dropHeight = Math.max(10, plugin.getConfig().getInt("infinity-castle.drop-height", 22));

        for (Player p : targets) {
            if (p == null || !p.isOnline()) continue;
            UUID uid = p.getUniqueId();
            if (!savedReturnLocations.containsKey(uid)) {
                savedReturnLocations.put(uid, p.getLocation().clone());
            }
            if (fromBoss) bossCastlePlayers.add(uid);

            Location feet = p.getLocation().clone();
            plugin.getVfx().drawRing(feet, 2.2, 24, Color.fromRGB(255, 55, 45), 1.5f, null);
            plugin.getVfx().spawnSpinningProp(feet.clone().add(0, 0.25, 0), Material.SHROOMLIGHT, "vfx_infinity_door", 2.2f, 28, false);
            feet.getWorld().playSound(feet, Sound.BLOCK_NOTE_BLOCK_GUITAR, 2.0f, 0.45f);
            feet.getWorld().playSound(feet, Sound.ENTITY_ENDERMAN_TELEPORT, 1.4f, 0.6f);

            p.showTitle(Title.title(
                    TextUtil.color("&4&lVÔ HẠN THÀNH"),
                    TextUtil.color("&e" + reasonTitle),
                    Title.Times.times(Duration.ofMillis(200), Duration.ofMillis(1600), Duration.ofMillis(500))
            ));

            cancelTask(pendingDropTasks.remove(uid));
            int dropTid = new BukkitRunnable() {
                @Override
                public void run() {
                    pendingDropTasks.remove(uid);
                    if (!p.isOnline() || castleWorld == null) return;
                    double ox = (Math.random() - 0.5) * 10.0;
                    double oz = (Math.random() - 0.5) * 10.0;
                    Location dropLoc = new Location(castleWorld, ox, 64.0 + dropHeight, oz, p.getLocation().getYaw(), 55f);
                    p.teleport(dropLoc);
                    p.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, 90, 0, false, false));
                    p.playSound(dropLoc, Sound.BLOCK_NOTE_BLOCK_BASS, 2.0f, 0.5f);
                    plugin.getVfx().drawRing(dropLoc, 2.0, 20, Color.fromRGB(255, 195, 70), 1.4f, null);
                }
            }.runTaskLater(plugin, 10L).getTaskId();
            pendingDropTasks.put(uid, dropTid);

            cancelTask(returnTasks.remove(uid));
            int retTid = new BukkitRunnable() {
                @Override
                public void run() {
                    returnPlayer(p);
                }
            }.runTaskLater(plugin, Math.max(5, durationSeconds) * 20L).getTaskId();
            returnTasks.put(uid, retTid);
        }
    }

    public Location getCastleCenter() {
        return castleWorld != null ? new Location(castleWorld, 0.5, 65.0, 0.5) : null;
    }

    public void returnBossPlayersOnly() {
        for (UUID uid : Set.copyOf(bossCastlePlayers)) {
            Player p = Bukkit.getPlayer(uid);
            if (p != null && p.isOnline()) {
                returnPlayer(p);
            } else {
                bossCastlePlayers.remove(uid);
            }
        }
    }

    public void returnPlayer(Player p) {
        if (p == null) return;
        UUID id = p.getUniqueId();
        cancelTask(pendingDropTasks.remove(id));
        cancelTask(returnTasks.remove(id));
        bossCastlePlayers.remove(id);
        Location back = savedReturnLocations.get(id);
        if (back == null) return;
        Location safeBack = resolveSafeWorld(back);
        if (p.isOnline() && p.teleport(safeBack)) {
            savedReturnLocations.remove(id);
            p.playSound(safeBack, Sound.ENTITY_ENDERMAN_TELEPORT, 1.0f, 1.2f);
            TextUtil.sendActionBar(p, "&aĐã rời khỏi &cVô Hạn Thành &avề vị trí cũ!");
        }
    }

    public void returnAllOnShutdown() {
        for (UUID id : Set.copyOf(savedReturnLocations.keySet())) {
            Player p = Bukkit.getPlayer(id);
            if (p != null && p.isOnline()) {
                returnPlayer(p);
            }
        }
        pendingDropTasks.values().forEach(InfinityCastleManager::cancelTask);
        pendingDropTasks.clear();
        returnTasks.values().forEach(InfinityCastleManager::cancelTask);
        returnTasks.clear();
        bossCastlePlayers.clear();
    }

    public Location consumeSavedReturn(UUID id) {
        cancelTask(pendingDropTasks.remove(id));
        cancelTask(returnTasks.remove(id));
        bossCastlePlayers.remove(id);
        Location back = savedReturnLocations.remove(id);
        return back != null ? resolveSafeWorld(back) : null;
    }

    public void rescueIfStrandedOnJoin(Player p) {
        if (p == null || castleWorld == null) return;
        UUID id = p.getUniqueId();
        if (p.getWorld().equals(castleWorld)) {
            Location back = savedReturnLocations.remove(id);
            Location safe = back != null ? resolveSafeWorld(back) : Bukkit.getWorlds().getFirst().getSpawnLocation();
            p.teleport(safe);
            bossCastlePlayers.remove(id);
            cancelTask(pendingDropTasks.remove(id));
            cancelTask(returnTasks.remove(id));
        }
    }

    private Location resolveSafeWorld(Location loc) {
        if (loc.getWorld() != null && Bukkit.getWorld(loc.getWorld().getUID()) != null) {
            return loc;
        }
        return Bukkit.getWorlds().getFirst().getSpawnLocation();
    }

    private static void cancelTask(Integer tid) {
        if (tid != null) Bukkit.getScheduler().cancelTask(tid);
    }

    private static final class VoidChunkGenerator extends ChunkGenerator {
    }
}
