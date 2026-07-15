package com.danwoo.mcrestart.discord;

import com.danwoo.mcrestart.McRestartPlugin;
import com.danwoo.mcrestart.util.ColorUtil;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.JDABuilder;
import net.dv8tion.jda.api.entities.Activity;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.entities.channel.unions.MessageChannelUnion;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import net.dv8tion.jda.api.requests.GatewayIntent;
import org.bukkit.Bukkit;

/**
 * Owns the JDA bot connection and every Discord <-> Minecraft bridging call.
 * All Bukkit API access triggered from JDA callbacks is hopped back onto the
 * main server thread since JDA delivers events on its own gateway threads.
 */
public class DiscordManager extends ListenerAdapter {

    private final McRestartPlugin plugin;
    private JDA jda;

    public DiscordManager(McRestartPlugin plugin) {
        this.plugin = plugin;
    }

    public boolean isReady() {
        return jda != null && jda.getStatus() == JDA.Status.CONNECTED;
    }

    public void connect() {
        if (!plugin.configs().discordEnabled()) {
            return;
        }
        String token = plugin.configs().discordToken();
        if (token == null || token.isBlank() || token.equals("YOUR_BOT_TOKEN_HERE")) {
            plugin.getLogger().warning("discord.enabled=true but no bot-token configured; Discord bridge disabled.");
            return;
        }
        try {
            jda = JDABuilder.createDefault(token,
                            GatewayIntent.GUILD_MESSAGES, GatewayIntent.MESSAGE_CONTENT, GatewayIntent.GUILD_MEMBERS)
                    .addEventListeners(this)
                    .setActivity(Activity.playing("starting..."))
                    .build();
            plugin.getLogger().info("Discord bot is logging in...");
        } catch (Exception ex) {
            plugin.getLogger().severe("Unexpected error starting Discord bot: " + ex.getMessage());
            jda = null;
        }
    }

    public void shutdown() {
        if (jda != null) {
            jda.shutdownNow();
            jda = null;
        }
    }

    public void updatePresence(String text) {
        if (isReady()) {
            jda.getPresence().setActivity(Activity.playing(text));
        }
    }

    public void sendEmbed(String channelKey, MessageEmbed embed) {
        MessageChannel channel = resolveChannel(channelKey);
        if (channel != null) {
            channel.sendMessageEmbeds(embed).queue(s -> {
            }, err -> plugin.getLogger().warning("Discord send failed on " + channelKey + ": " + err.getMessage()));
        }
    }

    /** Blocks (briefly) until the message is actually sent. Only for the final shutdown notice. */
    public void sendEmbedBlocking(String channelKey, MessageEmbed embed) {
        MessageChannel channel = resolveChannel(channelKey);
        if (channel == null) {
            return;
        }
        try {
            channel.sendMessageEmbeds(embed).complete();
        } catch (Exception ex) {
            plugin.getLogger().warning("Discord final message failed on " + channelKey + ": " + ex.getMessage());
        }
    }

    public void sendPlain(String channelKey, String text) {
        MessageChannel channel = resolveChannel(channelKey);
        if (channel != null) {
            channel.sendMessage(text).queue(s -> {
            }, err -> plugin.getLogger().warning("Discord send failed on " + channelKey + ": " + err.getMessage()));
        }
    }

    private MessageChannel resolveChannel(String key) {
        if (!isReady()) {
            return null;
        }
        String id = plugin.configs().discordChannel(key);
        if (id == null || id.isBlank() || id.equals("0")) {
            return null;
        }
        return jda.getTextChannelById(id.trim());
    }

    @Override
    public void onMessageReceived(MessageReceivedEvent event) {
        if (event.getAuthor().isBot() || event.getAuthor().isSystem()) {
            return;
        }
        String content = event.getMessage().getContentDisplay();
        if (content == null || content.isBlank()) {
            return;
        }
        MessageChannelUnion channel = event.getChannel();
        String announceChannelId = plugin.configs().discordChannel("announcements");
        String prefix = plugin.configs().discordCommandPrefix();

        if (content.startsWith(prefix)) {
            handleDiscordCommand(event, content.substring(prefix.length()).trim());
            return;
        }

        if (plugin.configs().mirrorDiscordAnnouncementsToMinecraft()
                && announceChannelId != null
                && !announceChannelId.equals("0")
                && channel.getId().equals(announceChannelId)) {
            String author = event.getMember() != null
                    ? event.getMember().getEffectiveName()
                    : event.getAuthor().getName();
            Bukkit.getScheduler().runTask(plugin, () ->
                    plugin.getAnnounceManager().broadcastFromDiscord(author, content));
        }
    }

    private void handleDiscordCommand(MessageReceivedEvent event, String command) {
        String lower = command.toLowerCase();
        if (lower.equals("status")) {
            Bukkit.getScheduler().runTask(plugin, () ->
                    event.getChannel().sendMessageEmbeds(plugin.getMonitorManager().buildStatusEmbed()).queue());
        } else if (lower.equals("github")) {
            Bukkit.getScheduler().runTask(plugin, () -> plugin.getGithubManager().forceCheck());
        } else if (lower.startsWith("announce ")) {
            String message = ColorUtil.stripColor(command.substring("announce ".length()).trim());
            String author = event.getMember() != null
                    ? event.getMember().getEffectiveName()
                    : event.getAuthor().getName();
            Bukkit.getScheduler().runTask(plugin, () ->
                    plugin.getAnnounceManager().broadcastFromDiscord(author, message));
        }
    }
}
