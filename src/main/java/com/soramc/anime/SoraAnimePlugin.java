package com.soramc.anime;

import com.soramc.anime.boss.BossManager;
import com.soramc.anime.command.SoraAnimeCommand;
import com.soramc.anime.gui.AnimeMenuManager;
import com.soramc.anime.hook.HookManager;
import com.soramc.anime.item.AnimeItemFactory;
import com.soramc.anime.listener.ItemProtectionListener;
import com.soramc.anime.listener.KillAnnouncementListener;
import com.soramc.anime.skill.AuraTask;
import com.soramc.anime.skill.SkillManager;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;

public final class SoraAnimePlugin extends JavaPlugin {

    private HookManager hookManager;
    private AnimeItemFactory itemFactory;
    private BossManager bossManager;
    private KillAnnouncementListener killListener;
    private AnimeMenuManager menuManager;
    private AuraTask auraTask;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        saveBundledTagsFile();

        this.hookManager = new HookManager(this);
        this.itemFactory = new AnimeItemFactory(this);
        this.bossManager = new BossManager(this, itemFactory);
        this.killListener = new KillAnnouncementListener(this, itemFactory);
        this.menuManager = new AnimeMenuManager(this, itemFactory);

        getServer().getPluginManager().registerEvents(new ItemProtectionListener(this, itemFactory), this);
        getServer().getPluginManager().registerEvents(new SkillManager(this, itemFactory), this);
        getServer().getPluginManager().registerEvents(killListener, this);
        getServer().getPluginManager().registerEvents(bossManager, this);
        getServer().getPluginManager().registerEvents(menuManager, this);

        PluginCommand cmd = getCommand("soraanime");
        if (cmd != null) {
            SoraAnimeCommand executor = new SoraAnimeCommand(this);
            cmd.setExecutor(executor);
            cmd.setTabCompleter(executor);
        }

        this.auraTask = new AuraTask(this, itemFactory);
        this.auraTask.runTaskTimer(this, 20L, 4L);
        this.bossManager.startScheduler();

        getLogger().info("SoraAnime v" + getPluginMeta().getVersion() + " đã khởi động thành công.");
    }

    @Override
    public void onDisable() {
        if (auraTask != null) {
            auraTask.cancel();
            auraTask = null;
        }
        if (bossManager != null) {
            bossManager.stopScheduler();
            bossManager.clearActiveBoss(true);
        }
    }

    private void saveBundledTagsFile() {
        File out = new File(getDataFolder(), "deluxetags_soraanime.yml");
        if (!out.exists()) {
            saveResource("deluxetags_soraanime.yml", false);
        }
    }

    public String prefix() {
        return getConfig().getString("general.prefix", "&5[SoraAnime] &r");
    }

    public HookManager getHookManager() {
        return hookManager;
    }

    public AnimeItemFactory getItemFactory() {
        return itemFactory;
    }

    public BossManager getBossManager() {
        return bossManager;
    }

    public KillAnnouncementListener getKillListener() {
        return killListener;
    }

    public AnimeMenuManager getMenuManager() {
        return menuManager;
    }
}
