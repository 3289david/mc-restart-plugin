<div align="center">

# 🔁 MCRestartSuite

**All-in-one restart scheduler, panel-safe shutdown, Discord ⇄ Minecraft bridge, GitHub watcher, monitor, backups and admin logging — for Paper.**

[![Paper](https://img.shields.io/badge/Paper-26.1.2-1793D1?style=for-the-badge&logo=minecraft&logoColor=white)](https://papermc.io)
[![Java](https://img.shields.io/badge/Java-17%2B-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)](https://adoptium.net)
[![JDA](https://img.shields.io/badge/Discord-JDA%206-5865F2?style=for-the-badge&logo=discord&logoColor=white)](https://github.com/discord-jda/JDA)
[![License](https://img.shields.io/badge/build-Maven-C71A36?style=for-the-badge&logo=apachemaven&logoColor=white)](pom.xml)

[Download the latest release](../../releases/latest) · [Report an issue](../../issues)

</div>

---

## Why this exists

Hosting-panel "Restart" buttons kill the process the instant you click them — no warning to players, no save-safe window, no record of what happened. MCRestartSuite sits between the panel and the server: it intercepts the stop signal, runs a real countdown with real announcements, backs up your worlds, *then* lets the shutdown happen. Everything else in this plugin — the Discord bridge, the GitHub watcher, the monitor, the admin log — grew out of the same idea: **the server should tell you what's happening to it, in real time, wherever you're actually watching.**

No mocked data, no fake embeds — every number and every message in this plugin comes from a real Bukkit/Paper API call, a real HTTP response, or a real Discord event.

## Table of contents

- [Feature tour](#feature-tour)
- [Requirements](#requirements)
- [Installation](#installation)
- [Setting up the Discord bot](#setting-up-the-discord-bot)
- [Setting up GitHub watching](#setting-up-github-watching)
- [Commands & permissions](#commands--permissions)
- [Configuration reference](#configuration-reference)
- [How the panel-safe restart actually works](#how-the-panel-safe-restart-actually-works)
- [Building from source](#building-from-source)
- [Project layout](#project-layout)
- [Troubleshooting](#troubleshooting)

---

## Feature tour

<table>
<tr><td width="50%" valign="top">

### 🔁 Restart scheduling
- `/restart <time> [reason]`, `reschedule`, `cancel`
- Duplicate-schedule guard with cooldown
- Countdown announcements at every interval you configure (30m → 10s)
- Broadcasts to **chat, action bar, title, Discord, and the admin log** — pick any combination
- Daily automatic restarts at fixed clock times (`04:00`, `12:00`, `20:00`, …)

### 🛡️ Panel-safe shutdown
- Hooks the console `stop`/`restart` command a hosting panel sends
- Cancels the instant kill, starts a real countdown instead
- Backs up, saves, announces — *then* actually stops
- Press the panel button again mid-countdown to force an immediate stop

### 💬 Discord ⇄ Minecraft bridge
- Real JDA bot connection (gateway, not just webhooks)
- Discord messages in your announcements channel mirror into chat
- `/announce` mirrors the other way, into Discord
- `!status` / `!github` typed in Discord get answered live

### 📦 GitHub watcher
- Polls the real GitHub REST API — no public webhook/port needed
- New releases *and* new commits, both detected
- Posts to Discord **and** broadcasts in-game
- `/github [check]` to inspect or force a check

</td><td width="50%" valign="top">

### 🚧 Maintenance mode
- `/maintenance on|off|status`
- Blocks new joins with a custom kick message (OP bypass optional)
- Overrides MOTD, server-list icon, and tab header/footer while active
- Flips the Discord presence text too

### 📊 Live monitor
- Real TPS, RAM, CPU (JMX), player count and ping — sampled on an interval
- Discord alerts when thresholds are crossed, with cooldowns so it doesn't spam
- Auto-optimizes by trimming excess dropped-item entities under critical TPS
- `/status` in-game or `!status` in Discord

### 💾 Automatic backups
- Zips worlds/plugins/config into one dated archive before every restart
- Prunes old backups beyond a configured count
- `/mcrestart backup` for an on-demand backup, with a Discord confirmation

### 🩹 Crash recovery + update checks
- Marker-file crash detection: reports "server crashed" + "recovered" on the next boot
- Polls the real PaperMC / PurpurMC / SpigotMC APIs for available updates

### 📋 Admin action logging
- Real events (kicks, gamemode changes) *and* command-pattern interception (ban, op, whitelist, time, …)
- Everything lands in a dedicated Discord admin-log channel
- Join/leave events post to Discord with a live headcount

</td></tr>
</table>

---

## Requirements

| | |
|---|---|
| **Server software** | [Paper](https://papermc.io) `26.1.2` (or compatible — see [Building from source](#building-from-source) to retarget) |
| **Java** | 17 or newer |
| **Discord bot** *(optional feature)* | Only needed if you turn on `discord.enabled` |
| **GitHub repo** *(optional feature)* | Only needed if you turn on `github.enabled` — public repos work with no token |

## Installation

1. Grab `mc-restart-plugin-1.0.0.jar` from **[Releases](../../releases/latest)** (or [build it yourself](#building-from-source)).
2. Drop it into your server's `plugins/` folder.
3. Start the server once — this generates `plugins/MCRestartSuite/config.yml`.
4. Stop the server (or `/mcrestart reload` if it's already running fine) and edit the config — see the sections below.
5. Start it back up. Everything works with `discord.enabled: false` and `github.enabled: false` too — the restart scheduler, maintenance mode, monitor, and backups all work standalone with zero external setup.

## Setting up the Discord bot

1. Go to the **[Discord Developer Portal](https://discord.com/developers/applications)** → **New Application**.
2. Open the **Bot** tab → **Reset Token** → copy it. This is your `discord.bot-token`.
   > ⚠️ This is the **Bot Token**, not the Application ID (Client ID) and not the Public Key. The Public Key is only used for HTTP-based slash-command interactions — this plugin talks to Discord over the gateway (via JDA), so it never needs it.
3. On the same **Bot** tab, scroll to **Privileged Gateway Intents** and enable **Message Content Intent**. Without this, the bot receives messages with empty content and the Discord→Minecraft chat mirror won't work.
4. Under **OAuth2 → URL Generator**, check the `bot` scope and grant it `Send Messages`, `Embed Links`, and `Read Message History` in the **Bot Permissions** panel, then open the generated URL to invite it to your server.
5. Turn on Developer Mode in Discord (User Settings → Advanced), right-click each channel you want to use, **Copy Channel ID**, and paste the IDs into `discord.channels.*` in `config.yml`.
6. Set `discord.enabled: true` and restart / `/mcrestart reload`.

| Config channel key | Used for |
|---|---|
| `announcements` | `/announce`, restart warnings, backup/maintenance notices |
| `admin-log` | Ban/op/whitelist/kick/gamemode logs, restart schedule changes |
| `github` | New release/commit/update-available embeds |
| `status` | Reserved for status-related posts |
| `join-leave` | Player connect/disconnect notices |
| `server-lifecycle` | Start/stop embeds, crash detection/recovery |
| `monitor-alerts` | TPS/RAM/CPU threshold alerts, auto-optimize notices |

You can point several keys at the same channel ID if you don't want to create seven separate channels.

## Setting up GitHub watching

No inbound webhook or open port required — the plugin polls the public GitHub REST API on an interval.

```yaml
github:
  enabled: true
  repo: "owner/repo"     # NOT a full URL — just "owner/repo"
  api-token: ""          # optional: a GitHub PAT raises your rate limit
  poll-interval-seconds: 300
  watch-releases: true
  watch-commits: true
  branch: "main"
```

The very first check after enabling only **seeds** its "last seen" state silently, so you don't get a flood of announcements for your entire release history — only releases/commits that land *after* that first check get announced.

## Commands & permissions

| Command | Permission | Default | Description |
|---|---|---|---|
| `/restart <time\|cancel\|reschedule <time>> [reason]` | `mcrestart.restart` | op | Schedule, change, or cancel a restart |
| `/announce <msg>` · `schedule <time> <msg>` · `cancel <id>` · `list` | `mcrestart.announce` | op | Send or schedule an announcement |
| `/maintenance <on\|off\|status>` | `mcrestart.maintenance` | op | Toggle maintenance mode |
| `/status` | `mcrestart.status` | op | Live TPS/RAM/CPU/player snapshot |
| `/github [check]` | `mcrestart.github` | op | Show or force-check the latest GitHub state |
| `/mcrestart <reload\|backup>` | `mcrestart.admin` | op | Reload config / trigger a manual backup |

Every permission defaults to **op**, works from **console**, and can be granted individually through any permissions plugin (`mcrestart.*` grants everything). Time arguments accept a bare number of seconds or shorthand like `90`, `5m`, `1h30m`.

## Configuration reference

The generated `config.yml` is heavily commented, but here's the map of what lives where:

| Section | Controls |
|---|---|
| `discord` | Bot token, guild/channel IDs, presence text, Discord↔MC mirroring toggles |
| `restart` | Warning intervals, which targets get announcements, daily auto-restart times (your "auto-shutdown schedule"), duplicate-guard cooldown |
| `panel-restart-interception` | Which console commands get intercepted, and how long the safe countdown runs |
| `maintenance` | MOTD, kick message, OP bypass, server icon path, tab header/footer |
| `monitor` | Check interval, TPS/RAM/CPU thresholds, alert cooldown, auto-optimize behavior |
| `backup` | What gets zipped, where, and how many archives to keep |
| `github` | Repo (`owner/repo`), poll interval, release/commit watching, branch |
| `update-check` | Paper/Purpur/Spigot-plugin update polling |
| `crash-recovery` | Marker-file crash detection toggle |
| `admin-log` | Which events/commands get logged to Discord |
| `player-activity` | Join/leave Discord notices |

All of it reloads live with `/mcrestart reload` — no restart required for config changes.

## How the panel-safe restart actually works

Hosting panels like Pterodactyl send a plain console command (usually `stop`) when you click their Restart/Stop button — there's no special "panel restart" signal to hook. So the plugin listens for that exact command via Paper's `ServerCommandEvent`, **cancels it**, and schedules its own safe countdown instead:

```
Panel "Restart" clicked
        │
        ▼
console runs "stop"  ──▶  MCRestartSuite cancels the event
        │
        ▼
countdown starts (default 300s, configurable)
        │
        ├─▶ Discord + in-game announcements at each warning interval
        │
        ▼
world save + backup (if enabled)
        │
        ▼
Bukkit.shutdown() — a real, clean stop
        │
        ▼
panel sees the process exit and completes its restart
```

If you (or the panel) send the stop command again while the countdown is already running, the plugin treats it as "no really, stop now" and shuts down immediately instead of waiting out the timer.

## Building from source

```bash
git clone https://github.com/3289david/mc-restart-plugin.git
cd mc-restart-plugin
mvn package
```

The shaded jar lands at `target/mc-restart-plugin-1.0.0.jar`. It bundles and relocates JDA, okhttp, Jackson and org.json so it can't collide with any other plugin's copies of the same libraries — you only need to drop the one jar in.

To target a different Paper version, change `paper.version` in `pom.xml`. You can find the exact artifact string for your version with:

```bash
curl -s https://repo.papermc.io/repository/maven-public/io/papermc/paper/paper-api/maven-metadata.xml
```

## Project layout

```
src/main/java/com/danwoo/mcrestart/
├── McRestartPlugin.java     entry point, wires every manager together
├── config/                  typed config.yml accessors
├── restart/                 scheduling, countdowns, daily auto-restart
├── announce/                chat/actionbar/title/Discord broadcasting
├── discord/                 JDA bot connection + embed templates
├── maintenance/              join-blocking, MOTD/icon/tab overrides
├── monitor/                  TPS/RAM/CPU sampling, alerts, auto-optimize
├── backup/                   world/plugin/config zipping
├── github/                   release + commit polling
├── update/                   Paper/Purpur/Spigot update checks
├── crash/                    marker-file crash detection
├── adminlog/                 event + command-pattern admin logging
├── listeners/                panel-stop interception, join/leave
├── commands/                  every /command executor + tab completer
└── util/                     duration parsing, color/component helpers
```

## Troubleshooting

<details>
<summary><strong>Discord bot logs in but the chat bridge doesn't do anything</strong></summary>

Almost always the **Message Content Intent** toggle in the Developer Portal's Bot tab. It's off by default for new applications; the bot receives messages with blank content until it's enabled.
</details>

<details>
<summary><strong>Nothing posts to a specific Discord channel</strong></summary>

Check that the channel ID in `config.yml` isn't still `"0"`, and that the bot has `Send Messages` + `Embed Links` permission in that specific channel (channel-level overwrites can block a bot even if it has the permission server-wide).
</details>

<details>
<summary><strong>GitHub checks never announce anything</strong></summary>

The first poll after enabling always seeds silently by design — it won't announce your existing latest release/commit, only ones that land afterward. Use `/github check` to force a poll, then push a new commit/release to confirm it's working.
</details>

<details>
<summary><strong>Paper update check never fires</strong></summary>

It compares your running build number (parsed from `Bukkit.getVersion()`) against the PaperMC API for your exact Minecraft version string. If Paper changes its version-string format again in the future, this parsing may need a small update in `UpdateCheckManager`.
</details>

<details>
<summary><strong>The plugin won't load on my Paper version</strong></summary>

It's compiled against Paper `26.1.2`. Paper API is generally compatible within the same major line, but if your server is on a different major version, see [Building from source](#building-from-source) to retarget `pom.xml` and rebuild.
</details>

---

<div align="center">

Built for real server operators who want their server to actually tell them what's happening — not simulate it.

</div>
