package com.danwoo.mcrestart.github;

import com.danwoo.mcrestart.McRestartPlugin;
import com.danwoo.mcrestart.announce.AnnounceTarget;
import com.danwoo.mcrestart.discord.EmbedFactory;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.scheduler.BukkitTask;
import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Set;

/** Polls the configured GitHub repository for new releases/commits (no inbound webhook needed). */
public class GithubManager {

    private final McRestartPlugin plugin;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    private final File stateFile;
    private YamlConfiguration state;
    private BukkitTask task;

    private String lastRelease = "?";
    private String lastCommitsSummary = "?";

    public GithubManager(McRestartPlugin plugin) {
        this.plugin = plugin;
        this.stateFile = new File(plugin.getDataFolder(), "github-state.yml");
        this.state = YamlConfiguration.loadConfiguration(stateFile);
    }

    public void start() {
        if (!plugin.configs().githubEnabled() || plugin.configs().githubRepo().isBlank()) {
            return;
        }
        long ticks = Math.max(60, plugin.configs().githubPollIntervalSeconds()) * 20L;
        task = Bukkit.getScheduler().runTaskTimerAsynchronously(plugin, this::checkOnce, 100L, ticks);
    }

    public void stop() {
        if (task != null) {
            task.cancel();
        }
    }

    public void forceCheck() {
        Bukkit.getScheduler().runTaskAsynchronously(plugin, this::checkOnce);
    }

    public String lastReleaseSummary() {
        return lastRelease;
    }

    public String lastCommitsSummary() {
        return lastCommitsSummary;
    }

    private HttpRequest.Builder baseRequest(String url) {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(10))
                .header("Accept", "application/vnd.github+json")
                .header("X-GitHub-Api-Version", "2022-11-28")
                .header("User-Agent", plugin.configs().updateCheckerUserAgent());
        String token = plugin.configs().githubApiToken();
        if (token != null && !token.isBlank()) {
            builder.header("Authorization", "Bearer " + token);
        }
        return builder;
    }

    private void checkOnce() {
        String repo = plugin.configs().githubRepo();
        if (repo == null || repo.isBlank()) {
            return;
        }
        if (plugin.configs().githubWatchReleases()) {
            checkRelease(repo);
        }
        if (plugin.configs().githubWatchCommits()) {
            checkCommits(repo, plugin.configs().githubBranch());
        }
    }

    private void checkRelease(String repo) {
        try {
            HttpResponse<String> response = http.send(
                    baseRequest("https://api.github.com/repos/" + repo + "/releases/latest").GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                return;
            }
            JSONObject json = new JSONObject(response.body());
            String tag = json.optString("tag_name", "");
            String url = json.optString("html_url", "https://github.com/" + repo);
            String author = json.optJSONObject("author") != null
                    ? json.getJSONObject("author").optString("login", "unknown")
                    : "unknown";
            if (tag.isBlank()) {
                return;
            }
            lastRelease = tag;
            String stored = state.getString("last-release", null);
            state.set("last-release", tag);
            saveState();
            if (stored == null) {
                return; // first run: seed silently, don't spam an announcement for history
            }
            if (!stored.equals(tag)) {
                notifyRelease(repo, tag, url, author);
            }
        } catch (IOException | InterruptedException ex) {
            plugin.getLogger().warning("GitHub release check failed: " + ex.getMessage());
            Thread.currentThread().interrupt();
        } catch (Exception ex) {
            plugin.getLogger().warning("GitHub release check failed: " + ex.getMessage());
        }
    }

    private void checkCommits(String repo, String branch) {
        try {
            HttpResponse<String> response = http.send(
                    baseRequest("https://api.github.com/repos/" + repo + "/commits?sha=" + branch + "&per_page=10").GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                return;
            }
            JSONArray commits = new JSONArray(response.body());
            if (commits.isEmpty()) {
                return;
            }
            String latestSha = commits.getJSONObject(0).optString("sha", "");
            String stored = state.getString("last-commit", null);
            state.set("last-commit", latestSha);
            saveState();
            if (stored == null) {
                return; // seed silently on first run
            }
            if (stored.equals(latestSha)) {
                return;
            }
            int newCount = commits.length();
            for (int i = 0; i < commits.length(); i++) {
                if (commits.getJSONObject(i).optString("sha", "").equals(stored)) {
                    newCount = i;
                    break;
                }
            }
            if (newCount == 0) {
                return;
            }
            StringBuilder summary = new StringBuilder();
            for (int i = 0; i < newCount; i++) {
                JSONObject commit = commits.getJSONObject(i).getJSONObject("commit");
                String msg = commit.optString("message", "").split("\n")[0];
                summary.append("- ").append(msg).append("\n");
            }
            lastCommitsSummary = summary.toString().trim();
            notifyCommits(repo, branch, newCount, lastCommitsSummary,
                    "https://github.com/" + repo + "/commits/" + branch);
        } catch (IOException | InterruptedException ex) {
            plugin.getLogger().warning("GitHub commit check failed: " + ex.getMessage());
            Thread.currentThread().interrupt();
        } catch (Exception ex) {
            plugin.getLogger().warning("GitHub commit check failed: " + ex.getMessage());
        }
    }

    private void saveState() {
        try {
            state.save(stateFile);
        } catch (IOException ex) {
            plugin.getLogger().warning("Could not persist github-state.yml: " + ex.getMessage());
        }
    }

    private void notifyRelease(String repo, String tag, String url, String author) {
        Bukkit.getScheduler().runTask(plugin, () -> {
            plugin.getDiscordManager().sendEmbed("github", EmbedFactory.githubRelease(repo, tag, url, author));
            plugin.getAnnounceManager().publish("새로운 업데이트가 출시되었습니다. " + tag, Set.of(AnnounceTarget.CHAT));
        });
    }

    private void notifyCommits(String repo, String branch, int count, String summary, String url) {
        Bukkit.getScheduler().runTask(plugin, () ->
                plugin.getDiscordManager().sendEmbed("github", EmbedFactory.githubCommits(repo, branch, count, summary, url)));
    }
}
