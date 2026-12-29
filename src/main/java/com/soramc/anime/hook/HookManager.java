package com.soramc.anime.hook;

import com.soramc.anime.SoraAnimePlugin;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.RegisteredServiceProvider;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Reflection-based soft hooks for SoraCoin/PlayerPoints, Vault, GriefPrevention, and LuckPerms.
 * Hardened v1.2.0: caches reflection handles during initHooks(), resets stale hooks on reload,
 * fails closed on GriefPrevention exceptions, and grants LuckPerms permissions by UUID (Bedrock-safe).
 */
public final class HookManager {

    private static final Pattern SAFE_PERM = Pattern.compile("^[a-z0-9._\\-]{1,80}$");

    private final SoraAnimePlugin plugin;
    private Object pointsApi;
    private Object vaultEconomy;
    private Object gpDataStore;
    private Class<?> gpClaimClass;
    private Method gpGetClaimAt;
    private Method gpGetOwnerId;
    private Method gpAllowAccess;

    public HookManager(SoraAnimePlugin plugin) {
        this.plugin = plugin;
        initHooks();
    }

    public void initHooks() {
        // Clear stale references before re-initializing on /anime reload
        this.pointsApi = null;
        this.vaultEconomy = null;
        this.gpDataStore = null;
        this.gpClaimClass = null;
        this.gpGetClaimAt = null;
        this.gpGetOwnerId = null;
        this.gpAllowAccess = null;

        // 1. SoraCoin / PlayerPoints
        try {
            Plugin pp = Bukkit.getPluginManager().getPlugin("PlayerPoints");
            if (pp == null) {
                pp = Bukkit.getPluginManager().getPlugin("SoraCoin");
            }
            if (pp != null && pp.isEnabled()) {
                Method getApi = pp.getClass().getMethod("getAPI");
                this.pointsApi = getApi.invoke(pp);
                plugin.getLogger().info("Đã kết nối ví Coin qua " + pp.getName());
            }
        } catch (Exception ex) {
            plugin.getLogger().warning("Không thể kết nối PlayerPoints/SoraCoin: " + ex.getMessage());
        }

        // 2. Vault Economy
        try {
            if (Bukkit.getPluginManager().isPluginEnabled("Vault")) {
                Class<?> ecoClass = Class.forName("net.milkbowl.vault.economy.Economy");
                RegisteredServiceProvider<?> rsp = Bukkit.getServicesManager().getRegistration(ecoClass);
                if (rsp != null) {
                    this.vaultEconomy = rsp.getProvider();
                    plugin.getLogger().info("Đã kết nối Vault Economy.");
                }
            }
        } catch (Exception ex) {
            plugin.getLogger().warning("Không thể kết nối Vault: " + ex.getMessage());
        }

        // 3. GriefPrevention (cached reflection handles)
        try {
            Plugin gp = Bukkit.getPluginManager().getPlugin("GriefPrevention");
            if (gp != null && gp.isEnabled()) {
                Field dsField = gp.getClass().getField("dataStore");
                this.gpDataStore = dsField.get(gp);
                this.gpClaimClass = Class.forName("me.ryanhamshire.GriefPrevention.Claim");
                if (this.gpDataStore != null) {
                    this.gpGetClaimAt = gpDataStore.getClass().getMethod("getClaimAt", Location.class, boolean.class, gpClaimClass);
                    this.gpGetOwnerId = gpClaimClass.getMethod("getOwnerID");
                    try {
                        this.gpAllowAccess = gpClaimClass.getMethod("allowAccess", Player.class);
                    } catch (NoSuchMethodException ignored) {
                        this.gpAllowAccess = null;
                    }
                    plugin.getLogger().info("Đã kết nối bảo vệ vùng đất GriefPrevention.");
                }
            }
        } catch (Exception ex) {
            plugin.getLogger().warning("Không thể kết nối GriefPrevention: " + ex.getMessage());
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

    public boolean depositVault(Player player, double amount) {
        if (vaultEconomy == null || amount <= 0) {
            return false;
        }
        try {
            Method m = vaultEconomy.getClass().getMethod("depositPlayer", OfflinePlayer.class, double.class);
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
        if (!plugin.getConfig().getBoolean("general.respect-claims", true) || gpDataStore == null || gpGetClaimAt == null || loc == null) {
            return false;
        }
        try {
            Object claim = gpGetClaimAt.invoke(gpDataStore, loc, true, null);
            if (claim == null) {
                return false;
            }
            Object ownerId = gpGetOwnerId.invoke(claim);
            if (ownerId != null && ownerId.equals(caster.getUniqueId())) {
                return false;
            }
            if (gpAllowAccess == null) {
                return true;
            }
            Object denyReason = gpAllowAccess.invoke(claim, caster);
            return denyReason != null;
        } catch (Exception ex) {
            // Fail closed when GriefPrevention is hooked but check throws unexpectedly
            return true;
        }
    }

    public boolean hasLuckPerms() {
        return Bukkit.getPluginManager().isPluginEnabled("LuckPerms");
    }

    public boolean grantTagPermission(Player player, String permission) {
        if (player == null || permission == null || !hasLuckPerms()) {
            return false;
        }
        return grantTagPermission(player.getUniqueId(), permission);
    }

    public boolean grantTagPermission(UUID uuid, String permission) {
        if (uuid == null || permission == null || !hasLuckPerms()) {
            return false;
        }
        if (!SAFE_PERM.matcher(permission).matches()) {
            return false;
        }
        // Grant by UUID so Bedrock/Floodgate players with spaces or prefixes (* / +) always succeed
        return Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "lp user " + uuid + " permission set " + permission + " true");
    }
}
