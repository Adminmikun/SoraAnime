package com.soramc.anime.hook;

import com.soramc.anime.SoraAnimePlugin;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.RegisteredServiceProvider;

import java.lang.reflect.Method;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Reflection-based soft hooks for PlayerPoints/SoraCoin, Vault, GriefPrevention, and LuckPerms.
 * Audited v1.0.2: fail-closed GriefPrevention check if claim exists and allowAccess lookup fails.
 */
public final class HookManager {

    private static final Pattern SAFE_NAME = Pattern.compile("^[A-Za-z0-9_.\\-]{1,32}$");
    private static final Pattern SAFE_PERM = Pattern.compile("^[a-z0-9._\\-]{3,64}$");

    private final SoraAnimePlugin plugin;
    private Object pointsApi;
    private Object vaultEconomy;
    private Object gpDataStore;

    public HookManager(SoraAnimePlugin plugin) {
        this.plugin = plugin;
        initHooks();
    }

    public void initHooks() {
        Plugin pp = Bukkit.getPluginManager().getPlugin("PlayerPoints");
        if (pp == null) {
            pp = Bukkit.getPluginManager().getPlugin("SoraCoin");
        }
        if (pp != null && pp.isEnabled()) {
            try {
                Method getApi = pp.getClass().getMethod("getAPI");
                this.pointsApi = getApi.invoke(pp);
                plugin.getLogger().info("Đã kết nối điểm Coin qua " + pp.getName());
            } catch (Exception ex) {
                plugin.getLogger().warning("Không thể kết nối API Coin: " + ex.getMessage());
            }
        }

        if (Bukkit.getPluginManager().isPluginEnabled("Vault")) {
            try {
                Class<?> econClass = Class.forName("net.milkbowl.vault.economy.Economy");
                RegisteredServiceProvider<?> rsp = Bukkit.getServicesManager().getRegistration(econClass);
                if (rsp != null) {
                    this.vaultEconomy = rsp.getProvider();
                    plugin.getLogger().info("Đã kết nối kinh tế Vault.");
                }
            } catch (Exception ex) {
                plugin.getLogger().warning("Không thể kết nối Vault: " + ex.getMessage());
            }
        }

        Plugin gp = Bukkit.getPluginManager().getPlugin("GriefPrevention");
        if (gp != null && gp.isEnabled()) {
            try {
                this.gpDataStore = gp.getClass().getField("dataStore").get(gp);
                plugin.getLogger().info("Đã kết nối bảo vệ đất GriefPrevention.");
            } catch (Exception ex) {
                plugin.getLogger().warning("Không thể kết nối GriefPrevention: " + ex.getMessage());
            }
        }
    }

    public boolean hasCoinProvider() {
        return pointsApi != null;
    }

    public int getCoins(UUID uuid) {
        if (pointsApi == null) {
            return 0;
        }
        try {
            Method look = pointsApi.getClass().getMethod("look", UUID.class);
            Object res = look.invoke(pointsApi, uuid);
            return res instanceof Number n ? n.intValue() : 0;
        } catch (Exception ex) {
            return 0;
        }
    }

    public boolean takeCoins(UUID uuid, int amount) {
        if (pointsApi == null || amount <= 0 || getCoins(uuid) < amount) {
            return false;
        }
        try {
            Method take = pointsApi.getClass().getMethod("take", UUID.class, int.class);
            Object res = take.invoke(pointsApi, uuid, amount);
            return Boolean.TRUE.equals(res);
        } catch (Exception ex) {
            return false;
        }
    }

    public boolean hasVault() {
        return vaultEconomy != null;
    }

    public double getVaultBalance(Player player) {
        if (vaultEconomy == null) {
            return 0.0;
        }
        try {
            Method m = vaultEconomy.getClass().getMethod("getBalance", OfflinePlayer.class);
            Object res = m.invoke(vaultEconomy, player);
            return res instanceof Number n ? n.doubleValue() : 0.0;
        } catch (Exception ex) {
            return 0.0;
        }
    }

    public boolean withdrawVault(Player player, double amount) {
        if (vaultEconomy == null || amount <= 0 || getVaultBalance(player) < amount) {
            return false;
        }
        try {
            Method m = vaultEconomy.getClass().getMethod("withdrawPlayer", OfflinePlayer.class, double.class);
            Object resp = m.invoke(vaultEconomy, player, amount);
            if (resp != null) {
                Method ok = resp.getClass().getMethod("transactionSuccess");
                return Boolean.TRUE.equals(ok.invoke(resp));
            }
        } catch (Exception ex) {
            return false;
        }
        return false;
    }

    public boolean isBlockedByClaim(Player caster, Location loc) {
        if (!plugin.getConfig().getBoolean("general.respect-claims", true) || gpDataStore == null || loc == null) {
            return false;
        }
        try {
            Method getClaimAt = gpDataStore.getClass().getMethod("getClaimAt", Location.class, boolean.class, Class.forName("me.ryanhamshire.GriefPrevention.Claim"));
            Object claim = getClaimAt.invoke(gpDataStore, loc, false, null);
            if (claim == null) {
                return false;
            }
            Method getOwnerID = claim.getClass().getMethod("getOwnerID");
            Object ownerId = getOwnerID.invoke(claim);
            if (ownerId != null && ownerId.equals(caster.getUniqueId())) {
                return false;
            }
            try {
                Method allowAccess = claim.getClass().getMethod("allowAccess", Player.class);
                Object denyReason = allowAccess.invoke(claim, caster);
                return denyReason != null;
            } catch (NoSuchMethodException fallback) {
                // Fail closed if another player's/admin claim exists and allowAccess signature differs
                return true;
            }
        } catch (Exception ex) {
            return false;
        }
    }

    public boolean hasLuckPerms() {
        return Bukkit.getPluginManager().isPluginEnabled("LuckPerms");
    }

    public boolean grantTagPermission(Player player, String permission) {
        if (player == null || permission == null || !hasLuckPerms()) {
            return false;
        }
        String name = player.getName();
        if (!SAFE_NAME.matcher(name).matches() || !SAFE_PERM.matcher(permission).matches()) {
            plugin.getLogger().warning("Từ chối cấp quyền không hợp lệ cho " + name + " -> " + permission);
            return false;
        }
        return Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "lp user " + name + " permission set " + permission + " true");
    }
}
