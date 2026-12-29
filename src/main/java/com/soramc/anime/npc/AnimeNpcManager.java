package com.soramc.anime.npc;

import com.soramc.anime.SoraAnimePlugin;
import com.soramc.anime.model.AnimeSetType;
import com.soramc.anime.model.KunaiType;
import com.soramc.anime.model.MaterialType;
import com.soramc.anime.model.SkillItemType;
import com.soramc.anime.util.TextUtil;
import com.soramc.anime.vfx.AnimeVfxEngine;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Merchant;
import org.bukkit.inventory.MerchantRecipe;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.EulerAngle;
import org.bukkit.util.Vector;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Self-spawned stationary invincible Villager NPC holding the 3D Demon Slayer sword
 * (via hidden ArmorStand placed safely on the Villager's right side for Java + Bedrock!).
 * Automatically respawns on ChunkLoadEvent if the saved chunk reloads.
 * Right-click opens vanilla Merchant Trade UI for all free-grind trading.
 */
public final class AnimeNpcManager implements Listener {

    private final SoraAnimePlugin plugin;
    private final NamespacedKey npcKey;
    private final File npcFile;
    private Location savedLocation;
    private Villager villager;
    private ArmorStand swordStand;

    public AnimeNpcManager(SoraAnimePlugin plugin) {
        this.plugin = plugin;
        this.npcKey = new NamespacedKey(plugin, "anime_trade_npc");
        this.npcFile = new File(plugin.getDataFolder(), "npc.yml");
    }

    public void loadFromDisk() {
        removeLiveEntities();
        savedLocation = null;
        if (!npcFile.exists()) return;
        YamlConfiguration y = YamlConfiguration.loadConfiguration(npcFile);
        String worldName = y.getString("world");
        if (worldName == null) return;
        World w = Bukkit.getWorld(worldName);
        if (w == null) return;
        Location loc = new Location(w, y.getDouble("x"), y.getDouble("y"), y.getDouble("z"),
                (float) y.getDouble("yaw"), 0f);
        this.savedLocation = loc.clone();
        spawnAt(loc, false);
    }

    public void spawnAt(Location loc, boolean save) {
        removeLiveEntities();
        World w = loc.getWorld();
        if (w == null) return;
        // Clean any orphaned tagged NPCs nearby from prior crashes
        for (Entity e : w.getNearbyEntities(loc, 4, 4, 4)) {
            if (isNpcEntity(e)) e.remove();
        }
        String name = plugin.getConfig().getString("npc.name", "&c&lThợ Rèn &e&lDiệt Quỷ &7(Đổi Đồ)");

        this.villager = w.spawn(loc, Villager.class, v -> {
            v.setAI(false);
            v.setInvulnerable(true);
            v.setSilent(true);
            v.setGravity(false);
            v.setCollidable(false);
            v.setRemoveWhenFarAway(false);
            v.setPersistent(false);
            v.setProfession(Villager.Profession.WEAPONSMITH);
            v.setVillagerType(Villager.Type.TAIGA);
            v.customName(TextUtil.color(name));
            v.setCustomNameVisible(true);
            v.getPersistentDataContainer().set(npcKey, PersistentDataType.BYTE, (byte) 1);
        });

        // Hidden ArmorStand posed to hold the 3D Demon Slayer Sword on the Villager's RIGHT side (safe against vertical pitch)
        Vector forward = AnimeVfxEngine.safeNorm(loc.getDirection().setY(0), new Vector(0, 0, 1));
        Vector right = AnimeVfxEngine.safeNorm(forward.clone().crossProduct(new Vector(0, 1, 0)), new Vector(1, 0, 0));
        Location standLoc = loc.clone().add(right.multiply(0.30)).add(forward.multiply(0.14));
        standLoc.setYaw(loc.getYaw());
        this.swordStand = w.spawn(standLoc, ArmorStand.class, a -> {
            a.setInvisible(true);
            a.setGravity(false);
            a.setInvulnerable(true);
            a.setSmall(false);
            a.setArms(true);
            a.setBasePlate(false);
            a.setMarker(true);
            a.setPersistent(false);
            a.setRightArmPose(new EulerAngle(Math.toRadians(-35), Math.toRadians(12), Math.toRadians(-10)));
            a.getEquipment().setItemInMainHand(plugin.getItemFactory().createSkillItem(SkillItemType.NHAT_LUAN_DAO));
            a.getPersistentDataContainer().set(npcKey, PersistentDataType.BYTE, (byte) 2);
        });

        if (save) {
            this.savedLocation = loc.clone();
            saveLocation(loc);
        }
    }

    public boolean moveNpc(Location newLoc) {
        spawnAt(newLoc, true);
        return villager != null;
    }

    public void removeNpc() {
        savedLocation = null;
        removeLiveEntities();
        if (npcFile.exists()) {
            npcFile.delete();
        }
    }

    public void removeLiveEntities() {
        if (swordStand != null && swordStand.isValid()) swordStand.remove();
        swordStand = null;
        if (villager != null && villager.isValid()) villager.remove();
        villager = null;
    }

    public boolean isNpcEntity(Entity e) {
        return e != null && e.getPersistentDataContainer().has(npcKey, PersistentDataType.BYTE);
    }

    private void saveLocation(Location loc) {
        try {
            if (!plugin.getDataFolder().exists()) plugin.getDataFolder().mkdirs();
            YamlConfiguration y = new YamlConfiguration();
            y.set("world", loc.getWorld().getName());
            y.set("x", loc.getX());
            y.set("y", loc.getY());
            y.set("z", loc.getZ());
            y.set("yaw", loc.getYaw());
            y.save(npcFile);
        } catch (IOException e) {
            plugin.getLogger().warning("Khong the luu npc.yml: " + e.getMessage());
        }
    }

    @EventHandler
    public void onChunkLoad(ChunkLoadEvent event) {
        if (savedLocation == null || savedLocation.getWorld() == null) return;
        if (villager != null && villager.isValid()) return;
        Chunk c = event.getChunk();
        if (!c.getWorld().equals(savedLocation.getWorld())) return;
        if (c.getX() == (savedLocation.getBlockX() >> 4) && c.getZ() == (savedLocation.getBlockZ() >> 4)) {
            spawnAt(savedLocation, false);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = false)
    public void onNpcInteract(PlayerInteractEntityEvent event) {
        if (!isNpcEntity(event.getRightClicked())) return;
        event.setCancelled(true);
        if (event.getHand() != EquipmentSlot.HAND) return;
        Player p = event.getPlayer();
        openTradeMenu(p);
    }

    @EventHandler(ignoreCancelled = true)
    public void onNpcDamage(EntityDamageEvent event) {
        if (isNpcEntity(event.getEntity())) {
            event.setCancelled(true);
        }
    }

    public void openTradeMenu(Player player) {
        Merchant merchant = Bukkit.createMerchant(TextUtil.color("&c&lThợ Rèn Diệt Quỷ &8• &eĐổi Đồ Cày Chay"));
        List<MerchantRecipe> recipes = new ArrayList<>();

        // 1) Craft 16 Mảnh Linh Lực -> 1 Tinh Thạch Chú Thuật
        MerchantRecipe craftCrystal = new MerchantRecipe(plugin.getItemFactory().createMaterial(MaterialType.CRYSTAL, 1), 9999);
        craftCrystal.addIngredient(plugin.getItemFactory().createMaterial(MaterialType.SHARD, 16));
        recipes.add(craftCrystal);

        // 2) Exchange 6 Tinh Thạch -> 1 Huy Hiệu Anime
        MerchantRecipe craftEmblem = new MerchantRecipe(plugin.getItemFactory().createMaterial(MaterialType.EMBLEM, 1), 9999);
        craftEmblem.addIngredient(plugin.getItemFactory().createMaterial(MaterialType.CRYSTAL, 6));
        recipes.add(craftEmblem);

        // 3) Free Kunai trades (cày chay)
        MerchantRecipe rThuong = new MerchantRecipe(plugin.getItemFactory().createKunai(KunaiType.THUONG, 8), 9999);
        rThuong.addIngredient(plugin.getItemFactory().createMaterial(MaterialType.SHARD, 12));
        recipes.add(rThuong);

        MerchantRecipe rKhoi = new MerchantRecipe(plugin.getItemFactory().createKunai(KunaiType.KHOI_MU, 8), 9999);
        rKhoi.addIngredient(plugin.getItemFactory().createMaterial(MaterialType.CRYSTAL, 2));
        recipes.add(rKhoi);

        MerchantRecipe rBuaNo = new MerchantRecipe(plugin.getItemFactory().createKunai(KunaiType.BUA_NO, 8), 9999);
        rBuaNo.addIngredient(plugin.getItemFactory().createMaterial(MaterialType.CRYSTAL, 4));
        recipes.add(rBuaNo);

        // 4) Free-tier Armor pieces for all 11 user-modeled sets
        for (AnimeSetType set : AnimeSetType.values()) {
            if (!set.hasUserModel()) continue;
            for (EquipmentSlot slot : set.getSlots()) {
                MerchantRecipe r = new MerchantRecipe(plugin.getItemFactory().createArmorPiece(set, slot, false), 9999);
                switch (slot) {
                    case HEAD, FEET -> {
                        r.addIngredient(plugin.getItemFactory().createMaterial(MaterialType.SHARD, 64));
                        r.addIngredient(plugin.getItemFactory().createMaterial(MaterialType.CRYSTAL, 3));
                    }
                    case LEGS -> {
                        r.addIngredient(plugin.getItemFactory().createMaterial(MaterialType.CRYSTAL, 5));
                        r.addIngredient(plugin.getItemFactory().createMaterial(MaterialType.EMBLEM, 1));
                    }
                    case CHEST -> {
                        r.addIngredient(plugin.getItemFactory().createMaterial(MaterialType.CRYSTAL, 7));
                        r.addIngredient(plugin.getItemFactory().createMaterial(MaterialType.EMBLEM, 2));
                    }
                    default -> {
                    }
                }
                recipes.add(r);
            }
        }

        merchant.setRecipes(recipes);
        player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_TRADE, 1.0f, 1.0f);
        player.openMerchant(merchant, true);
    }
}
