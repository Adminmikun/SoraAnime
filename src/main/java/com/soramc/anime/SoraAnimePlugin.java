package com.soramc.anime;

import com.soramc.anime.armor.ArmorEffectTask;
import com.soramc.anime.boss.BossManager;
import com.soramc.anime.castle.InfinityCastleManager;
import com.soramc.anime.command.SoraAnimeCommand;
import com.soramc.anime.gui.AnimeMenuManager;
import com.soramc.anime.hook.HookManager;
import com.soramc.anime.item.AnimeItemFactory;
import com.soramc.anime.listener.ProtectionAndKillListener;
import com.soramc.anime.npc.AnimeNpcManager;
import com.soramc.anime.skill.SkillManager;
import com.soramc.anime.vfx.AnimeVfxEngine;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

public final class SoraAnimePlugin extends JavaPlugin {

    private HookManager hookManager;
    private AnimeItemFactory itemFactory;
    private AnimeVfxEngine vfx;
    private InfinityCastleManager castleManager;
    private AnimeNpcManager npcManager;
    private BossManager bossManager;
    private ArmorEffectTask armorEffectTask;
    private SkillManager skillManager;
    private AnimeMenuManager menuManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        this.hookManager = new HookManager(this);
        this.itemFactory = new AnimeItemFactory(this);
        this.vfx = new AnimeVfxEngine(this);
        this.castleManager = new InfinityCastleManager(this);
        this.npcManager = new AnimeNpcManager(this);
        this.bossManager = new BossManager(this);
        this.skillManager = new SkillManager(this);
        this.menuManager = new AnimeMenuManager(this);
        this.armorEffectTask = new ArmorEffectTask(this);

        // Initialize real Infinity Castle dimension & reload saved Villager NPC
        this.castleManager.initialize();
        this.npcManager.loadFromDisk();

        // Register listeners
        var pm = getServer().getPluginManager();
        pm.registerEvents(this.npcManager, this);
        pm.registerEvents(this.skillManager, this);
        pm.registerEvents(this.bossManager, this);
        pm.registerEvents(this.menuManager, this);
        pm.registerEvents(new ProtectionAndKillListener(this), this);

        // Register /anime command
        PluginCommand cmd = getCommand("anime");
        if (cmd != null) {
            SoraAnimeCommand handler = new SoraAnimeCommand(this);
            cmd.setExecutor(handler);
            cmd.setTabCompleter(handler);
        }

        this.armorEffectTask.runTaskTimer(this, 10L, 10L);
        this.bossManager.startAutoScheduler();
        getLogger().info("SoraAnime v2.0.2 da khoi dong (Paper 26.2 • Java 25 • 16 bo giap • 10 Kunai • 7 Boss • Vo Han Thanh that).");
    }

    @Override
    public void onDisable() {
        if (this.bossManager != null) {
            this.bossManager.stopAutoScheduler();
            this.bossManager.killActiveBoss(false);
        }
        if (this.armorEffectTask != null) {
            try { this.armorEffectTask.cancel(); } catch (IllegalStateException ignored) {}
            this.armorEffectTask.cleanupAll();
        }
        if (this.vfx != null) this.vfx.cleanupAll();
        if (this.castleManager != null) this.castleManager.returnAllOnShutdown();
        if (this.npcManager != null) this.npcManager.removeLiveEntities();
    }

    public HookManager getHookManager() { return hookManager; }
    public AnimeItemFactory getItemFactory() { return itemFactory; }
    public AnimeVfxEngine getVfx() { return vfx; }
    public InfinityCastleManager getCastleManager() { return castleManager; }
    public AnimeNpcManager getNpcManager() { return npcManager; }
    public BossManager getBossManager() { return bossManager; }
    public ArmorEffectTask getArmorEffectTask() { return armorEffectTask; }
    public SkillManager getSkillManager() { return skillManager; }
    public AnimeMenuManager getMenuManager() { return menuManager; }
}
