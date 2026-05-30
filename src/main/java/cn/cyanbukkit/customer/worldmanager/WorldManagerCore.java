package cn.cyanbukkit.customer.worldmanager;

import cn.cyanbukkit.customer.CustomersBedWars;
import cn.cyanbukkit.customer.utils.MessageUtil;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.command.CommandSender;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.stream.Stream;

/**
 * WorldManagerCore - 世界管理核心 (参考 YCore 重写)
 *
 * 核心功能：
 *   1. load 加载世界
 *   2. save  保存/备份世界
 *   3. autoLoad 启动时从备份恢复并加载世界
 *
 * 目录结构：
 *   服务端根目录/                    - 已加载的世界
 *   plugins/CustomersBedWars/backups/ - 备份存储目录
 */
public class WorldManagerCore {

    private final CustomersBedWars plugin;

    // 备份根目录
    private final File backupRoot;
    // 服务端根目录
    private final File serverRoot;

    public WorldManagerCore(CustomersBedWars plugin) {
        this.plugin = plugin;
        this.serverRoot = plugin.getDataFolder().getParentFile().getParentFile();
        this.backupRoot = new File(plugin.getDataFolder(), "backups");

        if (!backupRoot.exists()) backupRoot.mkdirs();
    }

    // ==================== load 加载世界 ====================

    /**
     * 加载世界到服务器
     * /bw world load <世界名>
     */
    public boolean loadWorld(String worldName, CommandSender sender) {
        if (worldName == null || worldName.trim().isEmpty()) {
            send(sender, "&c世界名不能为空！");
            return false;
        }

        worldName = worldName.trim();

        // 检查是否已加载
        World loadedWorld = Bukkit.getWorld(worldName);
        if (loadedWorld != null) {
            send(sender, "&e世界 &f" + worldName + " &e已加载。");
            return true;
        }

        File worldFolder = new File(serverRoot, worldName);

        // 检查世界文件夹是否存在
        if (!worldFolder.exists() || !worldFolder.isDirectory()) {
            send(sender, "&c世界文件夹不存在: &e" + worldFolder.getAbsolutePath());
            return false;
        }

        // 检查是否是有效的世界文件夹
        if (!new File(worldFolder, "level.dat").exists()) {
            send(sender, "&c世界文件夹无效，缺少 level.dat");
            return false;
        }

        send(sender, "&7正在加载世界 '&e" + worldName + "&7' ...");

        try {
            WorldCreator creator = new WorldCreator(worldName);

            // 读取环境标记
            World.Environment env = readMarkerEnvironment(worldName);
            creator.environment(env);

            World world = creator.createWorld();
            if (world == null) {
                send(sender, "&c加载失败: &e" + worldName);
                return false;
            }

            world.setKeepSpawnInMemory(true);
            world.getChunkAt(world.getSpawnLocation()).load(true);

            // 创建环境标记文件
            createMarkerFile(worldName, world.getEnvironment());

            send(sender, "&a世界 &f" + worldName + " &a加载成功！");
            send(sender, "&7环境: &f" + world.getEnvironment()
                    + " &7| 出生点: &f" + formatLocation(world.getSpawnLocation()));

            return true;
        } catch (Exception e) {
            send(sender, "&c加载世界时发生错误: &e" + e.getMessage());
            plugin.getLogger().severe("加载世界失败: " + worldName);
            e.printStackTrace();
            return false;
        }
    }

    // ==================== save 保存/备份世界 ====================

    /**
     * 保存并备份世界
     * /bw world save <世界名>
     *
     * 逻辑：
     *   1. 如果世界已加载，先卸载（保存）
     *   2. 复制世界文件夹到备份目录
     */
    public boolean saveWorld(String worldName, CommandSender sender) {
        if (worldName == null || worldName.trim().isEmpty()) {
            send(sender, "&c世界名不能为空！");
            return false;
        }

        final String trimmedName = worldName.trim();
        File worldFolder = new File(serverRoot, trimmedName);

        // 检查世界文件夹是否存在
        if (!worldFolder.exists() || !isValidWorldFolder(worldFolder)) {
            send(sender, "&c世界文件夹不存在: &e" + worldFolder.getAbsolutePath());
            return false;
        }

        // 如果世界已加载，先检查是否有玩家
        World world = Bukkit.getWorld(trimmedName);
        if (world != null && !world.getPlayers().isEmpty()) {
            send(sender, "&c世界内还有玩家，请先让他们离开！");
            return false;
        }

        // 如果世界已加载，先卸载（保存）
        if (world != null) {
            send(sender, "&7正在保存并卸载世界...");
            boolean unloaded = Bukkit.unloadWorld(world, true);
            if (!unloaded) {
                send(sender, "&c卸载世界失败！");
                return false;
            }
            // 等待文件释放
            try {
                Thread.sleep(500);
            } catch (InterruptedException ignored) {}
        }

        // 创建备份
        String timestamp = new SimpleDateFormat("yyyy-MM-dd_HH-mm-ss").format(new Date());
        File backupDir = new File(backupRoot, trimmedName + "/" + timestamp);

        send(sender, "&7正在备份世界 '&e" + trimmedName + "&7' ...");

        // 异步执行备份
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                copyDirectory(worldFolder.toPath(), backupDir.toPath());

                // 写备份信息文件
                File infoFile = new File(backupDir, "_backup_info.txt");
                try (FileWriter writer = new FileWriter(infoFile)) {
                    writer.write("World: " + trimmedName + "\n");
                    writer.write("Backup Time: " + timestamp + "\n");
                    writer.write("Backup By: " + (sender != null ? sender.getName() : "Console") + "\n");
                }

                Bukkit.getScheduler().runTask(plugin, () -> {
                    send(sender, "&a世界 &f" + trimmedName + " &a备份成功！");
                    send(sender, "&7备份位置: &f" + backupDir.getAbsolutePath());
                });
            } catch (IOException e) {
                Bukkit.getScheduler().runTask(plugin, () -> {
                    send(sender, "&c备份失败: &e" + e.getMessage());
                });
                plugin.getLogger().severe("备份世界失败: " + trimmedName);
                e.printStackTrace();
            }
        });

        return true;
    }

    // ==================== autoLoad 启动时自动从备份恢复并加载 ====================

    /**
     * 自动恢复并加载所有世界（启动时调用）
     */
    public void autoLoadAll() {
        autoLoadAll(null);
    }

    /**
     * 服务器启动时自动从备份恢复并加载所有世界
     */
    public void autoLoadAll(CommandSender sender) {
        plugin.getLogger().info("正在自动恢复并加载世界...");

        if (!backupRoot.exists() || !backupRoot.isDirectory()) {
            plugin.getLogger().info("无备份目录，跳过自动恢复");
            return;
        }

        File[] worldBackups = backupRoot.listFiles(File::isDirectory);
        if (worldBackups == null || worldBackups.length == 0) {
            plugin.getLogger().info("无世界备份，跳过自动恢复");
            return;
        }

        int count = 0;
        for (File worldBackupDir : worldBackups) {
            String worldName = worldBackupDir.getName();

            // 跳过非世界文件夹
            if (!isValidWorldFolder(worldBackupDir)) {
                // 检查是否有子备份文件夹
                File[] backups = worldBackupDir.listFiles(File::isDirectory);
                if (backups == null || backups.length == 0) continue;

                // 选择最新的备份
                Arrays.sort(backups, Comparator.comparing(File::getName));
                File latestBackup = backups[backups.length - 1];

                // 检查是否已加载
                if (Bukkit.getWorld(worldName) != null) {
                    plugin.getLogger().info("世界已加载，跳过: " + worldName);
                    continue;
                }

                plugin.getLogger().info("正在恢复世界: " + worldName + " -> " + latestBackup.getName());

                File worldFolder = new File(serverRoot, worldName);

                // 删除旧的世界文件夹并复制备份（不自动加载）
                try {
                    if (worldFolder.exists()) {
                        deleteDirectory(worldFolder.toPath());
                    }
                    copyDirectory(latestBackup.toPath(), worldFolder.toPath());

                    // 清理备份信息文件
                    File infoFile = new File(worldFolder, "_backup_info.txt");
                    if (infoFile.exists()) infoFile.delete();

                    // 清理环境标记文件
                    File markerFile = new File(worldFolder, "WaiGameWorldLoad.er");
                    if (markerFile.exists()) markerFile.delete();

                    plugin.getLogger().info("世界恢复完成: " + worldName + "（请手动加载）");
                    count++;
                } catch (IOException e) {
                    plugin.getLogger().warning("恢复世界失败: " + worldName + " - " + e.getMessage());
                }
            }
        }

        plugin.getLogger().info("自动恢复完成，共加载 " + count + " 个世界");
        if (sender != null) {
            send(sender, "&a自动恢复完成，共加载 &e" + count + " &a个世界");
        }
    }

    /**
     * 恢复指定世界（从备份）
     */
    public boolean restoreWorld(String worldName, CommandSender sender) {
        if (worldName == null || worldName.trim().isEmpty()) {
            send(sender, "&c世界名不能为空！");
            return false;
        }

        final String trimmedName = worldName.trim();
        File worldBackupDir = new File(backupRoot, trimmedName);

        if (!worldBackupDir.exists()) {
            send(sender, "&c世界 '&e" + trimmedName + "&c' 没有备份记录！");
            return false;
        }

        File[] backups = worldBackupDir.listFiles(File::isDirectory);
        if (backups == null || backups.length == 0) {
            send(sender, "&c世界 '&e" + trimmedName + "&c' 没有可用备份！");
            return false;
        }

        // 选择最新的备份
        Arrays.sort(backups, Comparator.comparing(File::getName));
        File latestBackup = backups[backups.length - 1];

        // 如果世界已加载，先卸载
        World existingWorld = Bukkit.getWorld(trimmedName);
        if (existingWorld != null) {
            if (!existingWorld.getPlayers().isEmpty()) {
                send(sender, "&c世界内还有玩家，请先让他们离开！");
                return false;
            }
            Bukkit.unloadWorld(existingWorld, true);
            try {
                Thread.sleep(500);
            } catch (InterruptedException ignored) {}
        }

        send(sender, "&7正在从备份 '&e" + latestBackup.getName() + "&7' 恢复世界...");

        final File worldFolder = new File(serverRoot, trimmedName);

        // 异步执行恢复
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                // 删除旧的世界文件夹
                if (worldFolder.exists()) {
                    deleteDirectory(worldFolder.toPath());
                }

                // 复制备份
                copyDirectory(latestBackup.toPath(), worldFolder.toPath());

                // 清理备份信息文件
                File infoFile = new File(worldFolder, "_backup_info.txt");
                if (infoFile.exists()) infoFile.delete();

                Bukkit.getScheduler().runTask(plugin, () -> {
                    // 重新加载世界
                    loadWorld(trimmedName, sender);
                    send(sender, "&a世界 '&e" + trimmedName + "&a' 已从备份恢复并重新加载！");
                });
            } catch (IOException e) {
                Bukkit.getScheduler().runTask(plugin, () -> {
                    send(sender, "&c恢复世界时发生错误: &e" + e.getMessage());
                });
                plugin.getLogger().severe("恢复世界失败: " + trimmedName);
                e.printStackTrace();
            }
        });

        return true;
    }

    /**
     * 自动恢复游戏地图（游戏结束后调用）
     */
    public void autoRestoreGameMap(String worldName) {
        restoreWorld(worldName, Bukkit.getConsoleSender());
    }

    // ==================== 辅助方法 ====================

    /**
     * 写入世界环境标记文件
     */
    private void createMarkerFile(String worldName, World.Environment environment) {
        try {
            File marker = new File(new File(serverRoot, worldName), "WaiGameWorldLoad.er");
            try (FileWriter writer = new FileWriter(marker)) {
                writer.write(environment.name());
            }
        } catch (IOException e) {
            plugin.getLogger().warning("写入世界环境标记失败: " + worldName);
        }
    }

    /**
     * 读取世界环境标记，默认 NORMAL
     */
    private World.Environment readMarkerEnvironment(String worldName) {
        File marker = new File(new File(serverRoot, worldName), "WaiGameWorldLoad.er");
        if (!marker.exists()) {
            return World.Environment.NORMAL;
        }
        try {
            String value = Files.readString(marker.toPath()).trim();
            if (!value.isEmpty()) {
                return World.Environment.valueOf(value);
            }
        } catch (Exception e) {
            plugin.getLogger().warning("读取世界环境标记失败: " + worldName);
        }
        return World.Environment.NORMAL;
    }

    /**
     * 检查是否是有效的世界文件夹
     */
    private boolean isValidWorldFolder(File folder) {
        return folder.isDirectory() && new File(folder, "level.dat").exists();
    }

    /**
     * 递归复制目录
     */
    private void copyDirectory(Path source, Path target) throws IOException {
        if (!target.toFile().exists()) {
            target.toFile().mkdirs();
        }
        try (Stream<Path> stream = Files.walk(source)) {
            stream.forEach(src -> {
                try {
                    Path dest = target.resolve(source.relativize(src));
                    if (shouldSkipWorldRuntimeFile(src)) {
                        return;
                    }
                    if (Files.isDirectory(src)) {
                        if (!Files.exists(dest)) {
                            Files.createDirectory(dest);
                        }
                    } else {
                        Files.copy(src, dest, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                    }
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            });
        }
    }

    /**
     * 跳过运行时锁文件
     */
    private boolean shouldSkipWorldRuntimeFile(Path path) {
        String fileName = path.getFileName() != null ? path.getFileName().toString() : "";
        return fileName.equalsIgnoreCase("session.lock")
                || fileName.equalsIgnoreCase("uid.dat");
    }

    /**
     * 递归删除目录
     */
    private void deleteDirectory(Path path) throws IOException {
        if (!Files.exists(path)) return;
        try (Stream<Path> stream = Files.walk(path)) {
            stream.sorted(Comparator.reverseOrder())
                    .forEach(p -> {
                        try {
                            Files.delete(p);
                        } catch (IOException e) {
                            plugin.getLogger().warning("删除文件失败: " + p);
                        }
                    });
        }
    }

    /**
     * 获取世界的备份列表
     */
    public List<String> getBackupList(String worldName) {
        List<String> list = new ArrayList<>();
        File dir = new File(backupRoot, worldName);
        if (!dir.exists()) return list;
        File[] backups = dir.listFiles(File::isDirectory);
        if (backups == null) return list;
        for (File b : backups) {
            list.add(b.getName());
        }
        Collections.sort(list);
        return list;
    }

    /**
     * 格式化坐标
     */
    private String formatLocation(Location loc) {
        if (loc == null) return "null";
        return String.format("%.1f, %.1f, %.1f", loc.getX(), loc.getY(), loc.getZ());
    }

    /**
     * 发送消息
     */
    private void send(CommandSender sender, String message) {
        if (sender != null) {
            sender.sendMessage(MessageUtil.color(message));
        }
    }

    // ==================== Getter ====================

    public File getBackupRoot() { return backupRoot; }
    public File getServerRoot() { return serverRoot; }
}