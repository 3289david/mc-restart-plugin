package com.danwoo.mcrestart;

import com.danwoo.mcrestart.adminlog.AdminLogManager;
import com.danwoo.mcrestart.announce.AnnounceManager;
import com.danwoo.mcrestart.backup.BackupManager;
import com.danwoo.mcrestart.commands.AnnounceCommand;
import com.danwoo.mcrestart.commands.GithubCommand;
import com.danwoo.mcrestart.commands.MaintenanceCommand;
import com.danwoo.mcrestart.commands.McRestartAdminCommand;
import com.danwoo.mcrestart.commands.RestartCommand;
import com.danwoo.mcrestart.commands.StatusCommand;
import com.danwoo.mcrestart.config.ConfigManager;
import com.danwoo.mcrestart.crash.CrashRecoveryManager;
import com.danwoo.mcrestart.discord.DiscordManager;
import com.danwoo.mcrestart.discord.EmbedFactory;
import com.danwoo.mcrestart.github.GithubManager;
import com.danwoo.mcrestart.listeners.PanelStopListener;
import com.danwoo.mcrestart.listeners.PlayerActivityListener;
import com.danwoo.mcrestart.maintenance.MaintenanceManager;
import com.danwoo.mcrestart.monitor.MonitorManager;
import com.danwoo.mcrestart.restart.RestartManager;
import com.danwoo.mcrestart.update.UpdateCheckManager;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

public class McRestartPlugin extends JavaPlugin {

    private ConfigManager configManager;
    private DiscordManager discordManager;
    private AnnounceManager announceManager;
    private RestartManager restartManager;
    private MaintenanceManager maintenanceManager;
    private MonitorManager monitorManager;
    private BackupManager backupManager;
    private GithubManager githubManager;
    private UpdateCheckManager updateCheckManager;
    private CrashRecoveryManager crashRecoveryManager;
    private AdminLogManager adminLogManager;

    private long startTimeMillis;
    private boolean shutdownAnnounced = false;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        startTimeMillis = System.currentTimeMillis();

        configManager = new ConfigManager(this);
        crashRecoveryManager = new CrashRecoveryManager(this);
        discordManager = new DiscordManager(this);
        announceManager = new AnnounceManager(this);
        restartManager = new RestartManager(this);
        maintenanceManager = new MaintenanceManager(this);
        monitorManager = new MonitorManager(this);
        backupManager = new BackupManager(this);
        githubManager = new GithubManager(this);
        updateCheckManager = new UpdateCheckManager(this);
        adminLogManager = new AdminLogManager(this);

        crashRecoveryManager.checkForCrash();
        maintenanceManager.loadIcon();

        getServer().getPluginManager().registerEvents(maintenanceManager, this);
        getServer().getPluginManager().registerEvents(adminLogManager, this);
        getServer().getPluginManager().registerEvents(new PlayerActivityListener(this), this);
        getServer().getPluginManager().registerEvents(new PanelStopListener(this), this);

        registerCommand("restart", new RestartCommand(this));
        registerCommand("announce", new AnnounceCommand(this));
        registerCommand("maintenance", new MaintenanceCommand(this));
        getCommand("status").setExecutor(new StatusCommand(this));
        registerCommand("github", new GithubCommand(this));
        registerCommand("mcrestart", new McRestartAdminCommand(this));

        discordManager.connect();
        restartManager.start();
        monitorManager.start();
        githubManager.start();
        updateCheckManager.start();

        // Give the Discord bot a few seconds to finish logging in before the first message.
        Bukkit.getScheduler().runTaskLater(this, () -> {
            String version = Bukkit.getVersion();
            String tps = String.format("%.1f", Bukkit.getServer().getTPS()[0]);
            discordManager.sendEmbed("server-lifecycle",
                    EmbedFactory.serverStart(version, tps, Bukkit.getOnlinePlayers().size()));
        }, 60L);

        getLogger().info("MCRestartSuite enabled.");
    }

    @Override
    public void onDisable() {
        if (!shutdownAnnounced) {
            discordManager.sendEmbedBlocking("server-lifecycle", EmbedFactory.serverStop("서버 종료", "-"));
        }
        if (restartManager != null) {
            restartManager.stop();
        }
        if (monitorManager != null) {
            monitorManager.stop();
        }
        if (githubManager != null) {
            githubManager.stop();
        }
        if (updateCheckManager != null) {
            updateCheckManager.stop();
        }
        if (announceManager != null) {
            announceManager.shutdown();
        }
        if (discordManager != null) {
            discordManager.shutdown();
        }
        if (crashRecoveryManager != null) {
            crashRecoveryManager.markCleanShutdown();
        }
        getLogger().info("MCRestartSuite disabled.");
    }

    private void registerCommand(String name, Object executor) {
        var command = getCommand(name);
        if (command == null) {
            return;
        }
        if (executor instanceof org.bukkit.command.CommandExecutor ce) {
            command.setExecutor(ce);
        }
        if (executor instanceof org.bukkit.command.TabCompleter tc) {
            command.setTabCompleter(tc);
        }
    }

    public ConfigManager configs() {
        return configManager;
    }

    public DiscordManager getDiscordManager() {
        return discordManager;
    }

    public AnnounceManager getAnnounceManager() {
        return announceManager;
    }

    public RestartManager getRestartManager() {
        return restartManager;
    }

    public MaintenanceManager getMaintenanceManager() {
        return maintenanceManager;
    }

    public MonitorManager getMonitorManager() {
        return monitorManager;
    }

    public BackupManager getBackupManager() {
        return backupManager;
    }

    public GithubManager getGithubManager() {
        return githubManager;
    }

    public UpdateCheckManager getUpdateCheckManager() {
        return updateCheckManager;
    }

    public long getStartTimeMillis() {
        return startTimeMillis;
    }

    public void setShutdownAnnounced(boolean value) {
        this.shutdownAnnounced = value;
    }
}
