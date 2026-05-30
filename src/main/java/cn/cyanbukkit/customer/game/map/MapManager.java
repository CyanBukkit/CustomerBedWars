package cn.cyanbukkit.customer.game.map;

import cn.cyanbukkit.customer.CustomersBedWars;
import cn.cyanbukkit.customer.utils.MessageUtil;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * MapManager - 地图管理器
 * 管理所有地图配置和绑图菜单
 */
public class MapManager {

    private final CustomersBedWars plugin;
    private final Map<String, MapBinding> maps = new HashMap<>();
    private MapBinding currentMap;
    private MapBindingMenu menu;

    public MapManager(CustomersBedWars plugin) {
        this.plugin = plugin;
        this.menu = new MapBindingMenu(plugin);
    }

    /**
     * 加载地图配置
     */
    public void loadMaps() {
        File mapConfigFile = new File(plugin.getDataFolder(), "maps.yml");
        if (!mapConfigFile.exists()) {
            // 创建默认配置
            createDefaultMapConfig(mapConfigFile);
        }

        FileConfiguration config = YamlConfiguration.loadConfiguration(mapConfigFile);
        ConfigurationSection mapsSection = config.getConfigurationSection("maps");
        if (mapsSection != null) {
            for (String mapId : mapsSection.getKeys(false)) {
                ConfigurationSection mapSection = mapsSection.getConfigurationSection(mapId);
                if (mapSection != null) {
                    MapBinding binding = MapBinding.loadFromConfig(plugin, mapId, mapSection);
                    maps.put(mapId, binding);

                    // 设置当前地图（第一个或标记的）
                    if (maps.size() == 1 || mapSection.getBoolean("is-current", false)) {
                        currentMap = binding;
                    }
                }
            }
        }

        plugin.getLogger().info("已加载 " + maps.size() + " 个地图配置");
    }

    /**
     * 保存所有地图配置
     */
    public void saveAll() {
        File mapConfigFile = new File(plugin.getDataFolder(), "maps.yml");
        FileConfiguration config = new YamlConfiguration();

        for (Map.Entry<String, MapBinding> entry : maps.entrySet()) {
            String mapId = entry.getKey();
            MapBinding binding = entry.getValue();

            ConfigurationSection mapSection = config.createSection("maps." + mapId);
            mapSection.set("world", binding.getWorldName());
            mapSection.set("display-name", binding.getDisplayName());
            mapSection.set("is-current", binding == currentMap);

            // 保存岛屿配置
            for (Map.Entry<cn.cyanbukkit.customer.game.team.TeamColor, IslandData> islandEntry : binding.getIslands().entrySet()) {
                String teamKey = islandEntry.getKey().name().toLowerCase();
                IslandData island = islandEntry.getValue();
                ConfigurationSection teamSection = mapSection.createSection("teams." + teamKey);

                if (island.getSpawnLocation() != null) {
                    teamSection.set("spawn.x", island.getSpawnLocation().getX());
                    teamSection.set("spawn.y", island.getSpawnLocation().getY());
                    teamSection.set("spawn.z", island.getSpawnLocation().getZ());
                    teamSection.set("spawn.yaw", island.getSpawnLocation().getYaw());
                    teamSection.set("spawn.pitch", island.getSpawnLocation().getPitch());
                }

                if (island.getBedLocation1() != null) {
                    teamSection.set("bed.x1", island.getBedLocation1().getX());
                    teamSection.set("bed.y1", island.getBedLocation1().getY());
                    teamSection.set("bed.z1", island.getBedLocation1().getZ());
                }
                if (island.getBedLocation2() != null) {
                    teamSection.set("bed.x2", island.getBedLocation2().getX());
                    teamSection.set("bed.y2", island.getBedLocation2().getY());
                    teamSection.set("bed.z2", island.getBedLocation2().getZ());
                }

                if (island.getShopLocation() != null) {
                    teamSection.set("shop.x", island.getShopLocation().getX());
                    teamSection.set("shop.y", island.getShopLocation().getY());
                    teamSection.set("shop.z", island.getShopLocation().getZ());
                }

                if (island.getTeamShopLocation() != null) {
                    teamSection.set("team-shop.x", island.getTeamShopLocation().getX());
                    teamSection.set("team-shop.y", island.getTeamShopLocation().getY());
                    teamSection.set("team-shop.z", island.getTeamShopLocation().getZ());
                }
            }

            // 保存资源点
            ConfigurationSection resourcesSection = mapSection.createSection("resources");

            // 铁资源点
            for (ResourceNode node : binding.getIronNodes()) {
                saveResourceNode(resourcesSection, "iron", node);
            }

            // 金资源点
            for (ResourceNode node : binding.getGoldNodes()) {
                saveResourceNode(resourcesSection, "gold", node);
            }

            // 钻石岛
            if (binding.getDiamondIsland() != null) {
                saveResourceNode(resourcesSection, "diamond", binding.getDiamondIsland());
            }

            // 绿宝石岛
            if (binding.getCenterIsland() != null) {
                saveResourceNode(resourcesSection, "emerald", binding.getCenterIsland());
            }
        }

        try {
            config.save(mapConfigFile);
            plugin.getLogger().info("地图配置已保存到 maps.yml");
        } catch (IOException e) {
            plugin.getLogger().severe("保存地图配置失败: " + e.getMessage());
        }
    }

    private void saveResourceNode(ConfigurationSection parent, String key, ResourceNode node) {
        ConfigurationSection section = parent.createSection(key);
        section.set("x", node.getCenter().getX());
        section.set("y", node.getCenter().getY());
        section.set("z", node.getCenter().getZ());
        section.set("range", node.getRange());
        section.set("interval", node.getInterval());
        section.set("min-amount", node.getMinAmount());
        section.set("max-amount", node.getMaxAmount());
    }

    /**
     * 创建默认地图配置
     */
    private void createDefaultMapConfig(File file) {
        FileConfiguration config = new YamlConfiguration();

        // 创建示例8v8地图配置
        ConfigurationSection mapSection = config.createSection("maps.bw_8v8");
        mapSection.set("world", "bw_8v8");
        mapSection.set("display-name", "8v8 经典地图");
        mapSection.set("is-current", true);

        // 队伍配置示例
        String[] teams = {"red", "blue", "green", "yellow", "aqua", "white", "pink", "gray"};
        int[] xPositions = {100, -100, 100, -100, 100, -100, 100, -100};
        int[] zPositions = {100, 100, -100, -100, 100, -100, -100, -100};

        for (int i = 0; i < teams.length; i++) {
            ConfigurationSection teamSection = mapSection.createSection("teams." + teams[i]);
            teamSection.set("spawn.x", xPositions[i]);
            teamSection.set("spawn.y", 64);
            teamSection.set("spawn.z", zPositions[i]);
            teamSection.set("spawn.yaw", i < 4 ? 0 : 180);
            teamSection.set("bed.x1", xPositions[i] + 2);
            teamSection.set("bed.y1", 64);
            teamSection.set("bed.z1", zPositions[i]);
            teamSection.set("shop.x", xPositions[i] + 5);
            teamSection.set("shop.y", 64);
            teamSection.set("shop.z", zPositions[i]);
        }

        // 资源点示例
        ConfigurationSection resources = mapSection.createSection("resources");
        resources.set("iron", java.util.Arrays.asList(
            java.util.Map.of("x", 50, "y", 64, "z", 50, "range", 5, "interval", 30, "min-amount", 1, "max-amount", 3),
            java.util.Map.of("x", -50, "y", 64, "z", 50, "range", 5, "interval", 30, "min-amount", 1, "max-amount", 3)
        ));
        resources.set("gold", java.util.Arrays.asList(
            java.util.Map.of("x", 50, "y", 64, "z", -50, "range", 5, "interval", 45, "min-amount", 1, "max-amount", 2),
            java.util.Map.of("x", -50, "y", 64, "z", -50, "range", 5, "interval", 45, "min-amount", 1, "max-amount", 2)
        ));
        resources.set("diamond.x", 0);
        resources.set("diamond.y", 70);
        resources.set("diamond.z", 0);
        resources.set("diamond.range", 10);
        resources.set("diamond.interval", 60);
        resources.set("diamond.min-amount", 1);
        resources.set("diamond.max-amount", 2);
        resources.set("emerald.x", 0);
        resources.set("emerald.y", 65);
        resources.set("emerald.z", 0);
        resources.set("emerald.range", 15);
        resources.set("emerald.interval", 45);
        resources.set("emerald.min-amount", 1);
        resources.set("emerald.max-amount", 2);

        try {
            config.save(file);
            plugin.getLogger().info("已创建默认地图配置文件: " + file.getName());
        } catch (IOException e) {
            plugin.getLogger().severe("创建默认地图配置失败: " + e.getMessage());
        }
    }

    /**
     * 创建新地图
     */
    public MapBinding createMap(String mapId, String worldName, String displayName) {
        MapBinding binding = new MapBinding(mapId, worldName, displayName);
        maps.put(mapId, binding);
        currentMap = binding;
        return binding;
    }

    /**
     * 获取地图
     */
    public MapBinding getMap(String mapId) {
        return maps.get(mapId);
    }

    public MapBinding getCurrentMap() {
        return currentMap;
    }

    public void setCurrentMap(MapBinding map) {
        this.currentMap = map;
    }

    public Map<String, MapBinding> getAllMaps() {
        return maps;
    }

    public MapBindingMenu getMenu() {
        return menu;
    }
}