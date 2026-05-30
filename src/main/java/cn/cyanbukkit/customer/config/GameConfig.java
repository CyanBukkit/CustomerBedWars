package cn.cyanbukkit.customer.config;

import cn.cyanbukkit.customer.CustomersBedWars;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.file.FileConfiguration;

/**
 * GameConfig - 游戏配置管理
 * 封装 config.yml 的读取与解析，提供类型安全的配置访问
 */
public class GameConfig {

    private final CustomersBedWars plugin;
    private FileConfiguration config;

    // 全局配置项
    private String lobbyWorld;      // 大厅世界名
    private Location lobbySpawn;    // 大厅出生点

    public GameConfig(CustomersBedWars plugin) {
        this.plugin = plugin;
    }

    /**
     * 加载配置文件
     */
    public void load() {
        this.config = plugin.getConfig();

        // 读取全局配置
        this.lobbyWorld = config.getString("lobby.world", "world");

        // 解析大厅出生点
        if (config.contains("lobby.spawn")) {
            World world = org.bukkit.Bukkit.getWorld(lobbyWorld);
            if (world != null) {
                double x = config.getDouble("lobby.spawn.x");
                double y = config.getDouble("lobby.spawn.y");
                double z = config.getDouble("lobby.spawn.z");
                float yaw = (float) config.getDouble("lobby.spawn.yaw", 0);
                float pitch = (float) config.getDouble("lobby.spawn.pitch", 0);
                this.lobbySpawn = new Location(world, x, y, z, yaw, pitch);
            }
        }

        plugin.getLogger().info("配置加载完成，大厅世界: " + lobbyWorld);
    }

    /**
     * 重载配置
     */
    public void reload() {
        plugin.reloadConfig();
        load();
    }

    // ==================== Getter ====================

    public String getLobbyWorld() {
        return lobbyWorld;
    }

    public Location getLobbySpawn() {
        return lobbySpawn;
    }

    public FileConfiguration getRawConfig() {
        return config;
    }
}
