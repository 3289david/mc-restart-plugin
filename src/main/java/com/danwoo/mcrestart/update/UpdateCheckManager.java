package com.danwoo.mcrestart.update;

import com.danwoo.mcrestart.McRestartPlugin;
import com.danwoo.mcrestart.config.ConfigManager;
import com.danwoo.mcrestart.discord.EmbedFactory;
import org.bukkit.Bukkit;
import org.bukkit.scheduler.BukkitTask;
import org.json.JSONObject;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Polls the public PaperMC / PurpurMC / SpigotMC APIs and reports available updates to Discord. */
public class UpdateCheckManager {

    private final McRestartPlugin plugin;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    private BukkitTask task;

    private static final Pattern BUILD_PATTERN = Pattern.compile("(\\d+)(?!.*\\d)");

    public UpdateCheckManager(McRestartPlugin plugin) {
        this.plugin = plugin;
    }

    public void start() {
        if (!plugin.configs().updateCheckEnabled()) {
            return;
        }
        long ticks = Math.max(300, plugin.configs().updateCheckIntervalSeconds()) * 20L;
        task = Bukkit.getScheduler().runTaskTimerAsynchronously(plugin, this::checkAll, 200L, ticks);
    }

    public void stop() {
        if (task != null) {
            task.cancel();
        }
    }

    private void checkAll() {
        if (plugin.configs().updateCheckPaper()) {
            checkPaper();
        }
        if (plugin.configs().updateCheckPurpur()) {
            checkPurpur();
        }
        for (ConfigManager.SpigotPluginEntry entry : plugin.configs().spigotPlugins()) {
            checkSpigotPlugin(entry);
        }
    }

    private String currentMcVersion() {
        String bukkitVersion = Bukkit.getBukkitVersion();
        int dash = bukkitVersion.indexOf('-');
        return dash > 0 ? bukkitVersion.substring(0, dash) : bukkitVersion;
    }

    private int currentBuildNumber() {
        Matcher matcher = BUILD_PATTERN.matcher(Bukkit.getVersion());
        return matcher.find() ? Integer.parseInt(matcher.group(1)) : -1;
    }

    private void checkPaper() {
        try {
            String version = currentMcVersion();
            HttpResponse<String> response = get("https://api.papermc.io/v3/projects/paper/versions/" + version + "/builds/latest");
            if (response.statusCode() != 200) {
                return;
            }
            JSONObject json = new JSONObject(response.body());
            int latestBuild = json.optInt("build", -1);
            int current = currentBuildNumber();
            if (latestBuild > 0 && current > 0 && latestBuild > current) {
                notify("Paper", String.valueOf(current), String.valueOf(latestBuild),
                        "https://papermc.io/downloads/paper");
            }
        } catch (Exception ex) {
            plugin.getLogger().fine("Paper update check skipped: " + ex.getMessage());
        }
    }

    private void checkPurpur() {
        try {
            String version = currentMcVersion();
            HttpResponse<String> response = get("https://api.purpurmc.org/v2/purpur/" + version);
            if (response.statusCode() != 200) {
                return;
            }
            JSONObject json = new JSONObject(response.body());
            String latest = json.getJSONObject("builds").optString("latest", "");
            int current = currentBuildNumber();
            if (!latest.isBlank()) {
                try {
                    int latestNum = Integer.parseInt(latest);
                    if (current > 0 && latestNum > current) {
                        notify("Purpur", String.valueOf(current), latest, "https://purpurmc.org/downloads");
                    }
                } catch (NumberFormatException ignored) {
                    // Purpur occasionally returns non-numeric build ids; skip comparison.
                }
            }
        } catch (Exception ex) {
            plugin.getLogger().fine("Purpur update check skipped: " + ex.getMessage());
        }
    }

    private void checkSpigotPlugin(ConfigManager.SpigotPluginEntry entry) {
        try {
            HttpResponse<String> response = get("https://api.spigotmc.org/legacy/update.php?resource=" + entry.resourceId());
            if (response.statusCode() != 200) {
                return;
            }
            String latest = response.body().trim();
            org.bukkit.plugin.Plugin installed = Bukkit.getPluginManager().getPlugin(entry.name());
            String current = installed != null ? installed.getDescription().getVersion() : null;
            if (current != null && !current.equalsIgnoreCase(latest) && !latest.isBlank()) {
                notify(entry.name(), current, latest, "https://www.spigotmc.org/resources/" + entry.resourceId());
            }
        } catch (Exception ex) {
            plugin.getLogger().fine("Spigot update check skipped for " + entry.name() + ": " + ex.getMessage());
        }
    }

    private HttpResponse<String> get(String url) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(10))
                .header("User-Agent", plugin.configs().updateCheckerUserAgent())
                .GET()
                .build();
        return http.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private void notify(String product, String current, String latest, String url) {
        Bukkit.getScheduler().runTask(plugin, () ->
                plugin.getDiscordManager().sendEmbed("github", EmbedFactory.updateAvailable(product, current, latest, url)));
    }
}
