package com.soramc.anime.hook;

import com.soramc.anime.SoraAnimePlugin;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.RegisteredServiceProvider;

import java.lang.reflect.Method;
import java.util.UUID;
import java.util.function.Supplier;

public final class HookManager {

    private final SoraAnimePlugin plugin;
    private Object vaultEco;
    private Method vaultGetBalance;
    private Method vaultWithdraw;
    private Object playerPointsApi;
    private Method ppLook;
    private Method ppTake;
    private Object gpDataStore;
    private Method gpGetClaimAt;
    private Method gpAllowPvp;
    private Method gpAllowBuild;

    public HookManager(SoraAnimePlugin plugin) {
        this.plugin = plugin;
        setupVault();
        setupPlayerPoints();
        setupGriefPrevention();
    }

    private void setupVault() {
        try {
            Class<?> ecoClass = Class.forName("net.milkbowl.vault.economy.Economy");
            RegisteredServiceProvider<?> rsp = Bukkit.getServicesManager().getRegistration(ecoClass);
            if (rsp != null) {
                vaultEco = rsp.getProvider();
                vaultGetBalance = ecoClass.getMethod("getBalance", org.bukkit.OfflinePlayer.class);
                vaultWithdraw = ecoClass.getMethod("withdrawPlayer", org.bukkit.OfflinePlayer.class, double.class);
            }
        } catch (Throwable ignored) {
        }
    }

    private void setupPlayerPoints() {
        try {
            Plugin pp = Bukkit.getPluginManager().getPlugin("PlayerPoints");
            if (pp != null && pp.isEnabled()) {
                playerPointsApi = pp.getClass().getMethod("getAPI").invoke(pp);
                ppLook = playerPointsApi.getClass().getMethod("look", UUID.class);
                ppTake = playerPointsApi.getClass().getMethod("take", UUID.class, int.class);
            }
        } catch (Throwable ignored) {
        }
    }

    private void setupGriefPrevention() {
        try {
            Plugin gp = Bukkit.getPluginManager().getPlugin("GriefPrevention");
            if (gp != null && gp.isEnabled()) {
                gpDataStore = gp.getClass().getField("dataStore").get(gp);
                gpGetClaimAt = gpDataStore.getClass().getMethod("getClaimAt", Location.class, boolean.class, Class.forName("me.ryanhamshire.GriefPrevention.Claim"));
                Class<?> claimCls = Class.forName("me.ryanhamshire.GriefPrevention.Claim");
                gpAllowPvp = claimCls.getMethod("allowAccess", Player.class);
                gpAllowBuild = claimCls.getMethod("allowBuild", Player.class, org.bukkit.Material.class);
            }
        } catch (Throwable ignored) {
        }
    }

    public boolean hasVault() { return vaultEco != null; }
    public boolean hasCoins() { return playerPointsApi != null; }

    public double getVaultBalance(Player p) {
        if (vaultEco == null || vaultGetBalance == null) return 0.0;
        try {
            return ((Number) vaultGetBalance.invoke(vaultEco, p)).doubleValue();
        } catch (Throwable t) {
            return 0.0;
        }
    }

    public boolean withdrawVault(Player p, double amount) {
        if (vaultEco == null || vaultWithdraw == null) return false;
        if (getVaultBalance(p) < amount) return false;
        try {
            Object resp = vaultWithdraw.invoke(vaultEco, p, amount);
            Method ok = resp.getClass().getMethod("transactionSuccess");
            return Boolean.TRUE.equals(ok.invoke(resp));
        } catch (Throwable t) {
            return false;
        }
    }

    public int getCoins(Player p) {
        if (playerPointsApi == null || ppLook == null) return 0;
        try {
            return ((Number) ppLook.invoke(playerPointsApi, p.getUniqueId())).intValue();
        } catch (Throwable t) {
            return 0;
        }
    }

    public boolean takeCoins(Player p, int amount) {
        if (playerPointsApi == null || ppTake == null) return false;
        if (getCoins(p) < amount) return false;
        try {
            return Boolean.TRUE.equals(ppTake.invoke(playerPointsApi, p.getUniqueId(), amount));
        } catch (Throwable t) {
            return false;
        }
    }

    /** Safe GriefPrevention check: OP bypasses, AdminClaim (ownerId == null) allows PvE, Supplier<String> unwrapped. */
    public boolean isBlockedByClaim(Player caster, Entity target) {
        if (!plugin.getConfig().getBoolean("general.respect-claims", true)) return false;
        if (caster.isOp() || caster.hasPermission("soraanime.admin")) return false;
        if (gpDataStore == null || gpGetClaimAt == null || target == null) return false;
        try {
            Object claim = gpGetClaimAt.invoke(gpDataStore, target.getLocation(), false, null);
            if (claim == null) return false;
            UUID ownerId = (UUID) claim.getClass().getField("ownerID").get(claim);
            // Allow fighting mobs/bosses inside AdminClaims (ownerID == null)
            if (ownerId == null && !(target instanceof Player)) return false;
            if (ownerId != null && ownerId.equals(caster.getUniqueId())) return false;
            Object deny = (target instanceof Player ? gpAllowPvp : gpAllowBuild).invoke(
                    claim,
                    target instanceof Player ? new Object[]{caster} : new Object[]{caster, org.bukkit.Material.STONE}
            );
            if (deny instanceof Supplier<?> sup) deny = sup.get();
            return deny != null;
        } catch (Throwable t) {
            return false;
        }
    }
}
