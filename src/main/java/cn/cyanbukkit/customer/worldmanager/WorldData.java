package cn.cyanbukkit.customer.worldmanager;

import org.bukkit.configuration.serialization.ConfigurationSerializable;
import org.bukkit.configuration.serialization.SerializableAs;

import java.util.HashMap;
import java.util.Map;

/**
 * WorldData - 世界数据配置类
 * 存储单个世界的配置信息，支持序列化保存到 config.yml
 *
 * 字段说明：
 *   worldName          - 世界文件夹名称
 *   displayName        - 显示名称（给玩家看的）
 *   autoLoad           - 是否在服务器启动时自动加载
 *   isGameMap          - 是否是游戏地图（用于自动重置 RestoreMAP）
 *   sourcePath         - 世界来源路径（相对于服务器根目录，如 "world_templates/bedwars_map1"）
 *   backupEnabled      - 是否允许备份
 *   description        - 世界描述
 *   generatorName      - 世界生成器名称（如 "VoidWorld"、"CleanroomGenerator"），留空则让 Bukkit 自动读取 level.dat
 *   generatorSettings  - 生成器参数/设置（平坦世界预设等）
 *   worldType          - 世界类型（NORMAL, FLAT, LARGE_BIOMES, AMPLIFIED），留空则自动读取
 */
@SerializableAs("WorldData")
public class WorldData implements ConfigurationSerializable {

    private String worldName;
    private String displayName;
    private boolean autoLoad;
    private boolean isGameMap;
    private String sourcePath;
    private boolean backupEnabled;
    private String description;
    private String generatorName;      // 生成器名称（如 "VoidWorld"）
    private String generatorSettings;  // 生成器参数
    private String worldType;          // 世界类型（NORMAL, FLAT, LARGE_BIOMES, AMPLIFIED）

    // 运行时状态（不序列化）
    private transient boolean loaded = false;

    public WorldData(String worldName) {
        this.worldName = worldName;
        this.displayName = worldName;
        this.autoLoad = false;
        this.isGameMap = false;
        this.sourcePath = "";
        this.backupEnabled = true;
        this.description = "";
        this.generatorName = "";
        this.generatorSettings = "";
        this.worldType = "";
    }

    public WorldData(String worldName, String displayName, boolean autoLoad,
                     boolean isGameMap, String sourcePath, boolean backupEnabled, String description,
                     String generatorName, String generatorSettings, String worldType) {
        this.worldName = worldName;
        this.displayName = displayName;
        this.autoLoad = autoLoad;
        this.isGameMap = isGameMap;
        this.sourcePath = sourcePath;
        this.backupEnabled = backupEnabled;
        this.description = description;
        this.generatorName = generatorName;
        this.generatorSettings = generatorSettings;
        this.worldType = worldType;
    }

    /**
     * 从 Map 反序列化（Bukkit ConfigurationSerializable 接口要求）
     */
    @SuppressWarnings("unused")
    public static WorldData deserialize(Map<String, Object> map) {
        String worldName = (String) map.getOrDefault("worldName", "unknown");
        String displayName = (String) map.getOrDefault("displayName", worldName);
        boolean autoLoad = (boolean) map.getOrDefault("autoLoad", false);
        boolean isGameMap = (boolean) map.getOrDefault("isGameMap", false);
        String sourcePath = (String) map.getOrDefault("sourcePath", "");
        boolean backupEnabled = (boolean) map.getOrDefault("backupEnabled", true);
        String description = (String) map.getOrDefault("description", "");
        String generatorName = (String) map.getOrDefault("generatorName", "");
        String generatorSettings = (String) map.getOrDefault("generatorSettings", "");
        String worldType = (String) map.getOrDefault("worldType", "");
        return new WorldData(worldName, displayName, autoLoad, isGameMap, sourcePath, backupEnabled, description,
                generatorName, generatorSettings, worldType);
    }

    /**
     * 序列化为 Map（Bukkit ConfigurationSerializable 接口要求）
     */
    @Override
    public Map<String, Object> serialize() {
        Map<String, Object> map = new HashMap<>();
        map.put("worldName", worldName);
        map.put("displayName", displayName);
        map.put("autoLoad", autoLoad);
        map.put("isGameMap", isGameMap);
        map.put("sourcePath", sourcePath);
        map.put("backupEnabled", backupEnabled);
        map.put("description", description);
        map.put("generatorName", generatorName);
        map.put("generatorSettings", generatorSettings);
        map.put("worldType", worldType);
        return map;
    }

    // ==================== Getter & Setter ====================

    public String getWorldName() { return worldName; }
    public void setWorldName(String worldName) { this.worldName = worldName; }

    public String getDisplayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }

    public boolean isAutoLoad() { return autoLoad; }
    public void setAutoLoad(boolean autoLoad) { this.autoLoad = autoLoad; }

    public boolean isGameMap() { return isGameMap; }
    public void setGameMap(boolean gameMap) { isGameMap = gameMap; }

    public String getSourcePath() { return sourcePath; }
    public void setSourcePath(String sourcePath) { this.sourcePath = sourcePath; }

    public boolean isBackupEnabled() { return backupEnabled; }
    public void setBackupEnabled(boolean backupEnabled) { this.backupEnabled = backupEnabled; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getGeneratorName() { return generatorName; }
    public void setGeneratorName(String generatorName) { this.generatorName = generatorName; }

    public String getGeneratorSettings() { return generatorSettings; }
    public void setGeneratorSettings(String generatorSettings) { this.generatorSettings = generatorSettings; }

    public String getWorldType() { return worldType; }
    public void setWorldType(String worldType) { this.worldType = worldType; }

    public boolean isLoaded() { return loaded; }
    public void setLoaded(boolean loaded) { this.loaded = loaded; }
}
