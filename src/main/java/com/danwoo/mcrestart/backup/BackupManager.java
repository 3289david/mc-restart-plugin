package com.danwoo.mcrestart.backup;

import com.danwoo.mcrestart.McRestartPlugin;
import com.danwoo.mcrestart.discord.EmbedFactory;
import org.bukkit.Bukkit;
import org.bukkit.World;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/** Zips the worlds/plugins/config into a single dated archive, before restarts or on demand. */
public class BackupManager {

    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");

    private final McRestartPlugin plugin;

    public BackupManager(McRestartPlugin plugin) {
        this.plugin = plugin;
    }

    /** Saves all worlds/players on the main thread, then zips asynchronously. onComplete always runs. */
    public void performBackup(Runnable onComplete) {
        if (!plugin.configs().backupEnabled()) {
            onComplete.run();
            return;
        }
        Bukkit.getServer().savePlayers();
        for (World world : Bukkit.getWorlds()) {
            world.save();
        }
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                File zip = createZip();
                plugin.getDiscordManager().sendEmbed("announcements",
                        EmbedFactory.backupComplete(zip.getName(), zip.length()));
                pruneOldBackups();
            } catch (IOException ex) {
                plugin.getLogger().severe("Backup failed: " + ex.getMessage());
            } finally {
                onComplete.run();
            }
        });
    }

    private File createZip() throws IOException {
        File serverRoot = new File(".").getCanonicalFile();
        File backupDir = new File(serverRoot, plugin.configs().backupFolder());
        if (!backupDir.exists() && !backupDir.mkdirs()) {
            throw new IOException("Could not create backup folder: " + backupDir);
        }
        String name = "backup_" + java.time.LocalDateTime.now().format(STAMP) + ".zip";
        File zipFile = new File(backupDir, name);

        try (ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(zipFile))) {
            for (String include : plugin.configs().backupIncludes()) {
                File source = new File(serverRoot, include);
                if (!source.exists()) {
                    continue;
                }
                Path basePath = serverRoot.toPath();
                if (source.isDirectory()) {
                    try (Stream<Path> walk = Files.walk(source.toPath())) {
                        List<Path> files = walk.filter(Files::isRegularFile).collect(java.util.stream.Collectors.toList());
                        for (Path path : files) {
                            addToZip(zos, path, basePath.relativize(path).toString());
                        }
                    }
                } else {
                    addToZip(zos, source.toPath(), include);
                }
            }
        }
        return zipFile;
    }

    private void addToZip(ZipOutputStream zos, Path file, String entryName) throws IOException {
        ZipEntry entry = new ZipEntry(entryName.replace(File.separatorChar, '/'));
        zos.putNextEntry(entry);
        try (FileInputStream fis = new FileInputStream(file.toFile())) {
            fis.transferTo(zos);
        }
        zos.closeEntry();
    }

    private void pruneOldBackups() {
        int maxKept = plugin.configs().maxKeptBackups();
        if (maxKept <= 0) {
            return;
        }
        File serverRoot = new File(".").getAbsoluteFile();
        File backupDir = new File(serverRoot, plugin.configs().backupFolder());
        File[] files = backupDir.listFiles((dir, n) -> n.startsWith("backup_") && n.endsWith(".zip"));
        if (files == null || files.length <= maxKept) {
            return;
        }
        Arrays.sort(files, Comparator.comparingLong(File::lastModified));
        int toDelete = files.length - maxKept;
        for (int i = 0; i < toDelete; i++) {
            //noinspection ResultOfMethodCallIgnored
            files[i].delete();
        }
    }
}
