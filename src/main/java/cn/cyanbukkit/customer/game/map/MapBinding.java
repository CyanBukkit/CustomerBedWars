package cn.cyanbukkit.customer.game.map;

import cn.cyanbukkit.customer.CustomersBedWars;
import cn.cyanbukkit.customer.game.team.TeamColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;

import java.util.*;

/**
 * MapBinding - 地图绑定数据
 * 管理单个地图的所有岛屿和资源点配置
 */
public class MapBinding {

    private final String mapId;
    private final String worldName;
    private final String displayName;
    private final Map<TeamColor, IslandData> islands = new EnumMap<>(TeamColor.class);
    private final List<ResourceNode> resourceNodes = new ArrayList<>();
    private ResourceNode centerIsland;
    private ResourceNode diamondIsland;
    private ResourceNode emeraldIsland;
    private boolean loaded = false;

    public MapBinding(String mapId, String worldName, String displayName) {
        this.mapId = mapId;
        this.worldName = worldName;
        this.displayName = displayName;
    }

    // ==================== Getters ====================

    public String getMapId() { return mapId; }
    public String getWorldName() { return worldName; }
    public String getDisplayName() { return displayName; }
    public Map<TeamColor, IslandData> getIslands() { return islands; }
    public List<ResourceNode> getResourceNodes() { return resourceNodes; }
    public ResourceNode getCenterIsland() { return centerIsland; }
    public ResourceNode getDiamondIsland() { return diamondIsland; }
    public ResourceNode getEmeraldIsland() { return emeraldIsland; }
    public boolean isLoaded() { return loaded; }

    /**
     * 从配置加载地图绑定数据
     */
    public static MapBinding loadFromConfig(CustomersBedWars plugin, String mapId, ConfigurationSection section) {
        String worldName = section.getString("world", mapId);
        String displayName = section.getString("display-name", mapId);

        MapBinding binding = new MapBinding(mapId, worldName, displayName);

        // 加载队伍岛屿配置
        ConfigurationSection teamsSection = section.getConfigurationSection("teams");
        if (teamsSection != null) {
            for (String teamKey : teamsSection.getKeys(false)) {
                TeamColor teamColor = TeamColor.valueOf(teamKey.toUpperCase());
                ConfigurationSection teamSection = teamsSection.getConfigurationSection(teamKey);
                if (teamSection != null) {
                    IslandData island = binding.loadIslandData(teamColor, teamSection);
                    binding.islands.put(teamColor, island);
                }
            }
        } else {
            // 如果没有配置，创建默认空岛屿（后续可通过指令绑定）
            for (TeamColor color : TeamColor.values()) {
                binding.islands.put(color, new IslandData(color));
            }
        }

        // 加载资源节点配置
        ConfigurationSection resourcesSection = section.getConfigurationSection("resources");
        if (resourcesSection != null) {
            binding.loadResourceNodes(resourcesSection);
        }

        return binding;
    }

    /**
     * 加载队伍岛屿数据
     */
    private IslandData loadIslandData(TeamColor color, ConfigurationSection section) {
        IslandData island = new IslandData(color);

        // 加载出生点
        ConfigurationSection spawnSection = section.getConfigurationSection("spawn");
        if (spawnSection != null) {
            Location spawn = new Location(
                Bukkit.getWorld(worldName),
                spawnSection.getDouble("x"),
                spawnSection.getDouble("y"),
                spawnSection.getDouble("z"),
                (float) spawnSection.getDouble("yaw", 0),
                (float) spawnSection.getDouble("pitch", 0)
            );
            island.setSpawnLocation(spawn);
        }

        // 加载床位置
        ConfigurationSection bedSection = section.getConfigurationSection("bed");
        if (bedSection != null) {
            Location bed1 = new Location(
                Bukkit.getWorld(worldName),
                bedSection.getDouble("x1"),
                bedSection.getDouble("y1"),
                bedSection.getDouble("z1")
            );
            Location bed2 = new Location(
                Bukkit.getWorld(worldName),
                bedSection.getDouble("x2"),
                bedSection.getDouble("y2"),
                bedSection.getDouble("z2")
            );
            island.setBedLocation(bed1, bed2);
        }

        // 加载商店位置
        ConfigurationSection shopSection = section.getConfigurationSection("shop");
        if (shopSection != null) {
            Location shopLoc = new Location(
                Bukkit.getWorld(worldName),
                shopSection.getDouble("x"),
                shopSection.getDouble("y"),
                shopSection.getDouble("z")
            );
            island.setShopLocation(shopLoc);
        }

        // 加载队伍商店位置
        ConfigurationSection teamShopSection = section.getConfigurationSection("team-shop");
        if (teamShopSection != null) {
            Location teamShopLoc = new Location(
                Bukkit.getWorld(worldName),
                teamShopSection.getDouble("x"),
                teamShopSection.getDouble("y"),
                teamShopSection.getDouble("z")
            );
            island.setTeamShopLocation(teamShopLoc);
        }

        return island;
    }

    /**
     * 加载资源节点配置
     */
    private void loadResourceNodes(ConfigurationSection section) {
        // 铁资源点
        List<?> ironList = section.getList("iron", Collections.emptyList());
        for (Object obj : ironList) {
            if (obj instanceof Map) {
                @SuppressWarnings("unchecked")
                Map<String, Object> ironMap = (Map<String, Object>) obj;
                ResourceNode node = createResourceNode("iron", ResourceNode.ResourceType.IRON, ironMap);
                if (node != null) resourceNodes.add(node);
            }
        }

        // 金资源点
        List<?> goldList = section.getList("gold", Collections.emptyList());
        for (Object obj : goldList) {
            if (obj instanceof Map) {
                @SuppressWarnings("unchecked")
                Map<String, Object> goldMap = (Map<String, Object>) obj;
                ResourceNode node = createResourceNode("gold", ResourceNode.ResourceType.GOLD, goldMap);
                if (node != null) resourceNodes.add(node);
            }
        }

        // 钻石岛
        ConfigurationSection diamondSection = section.getConfigurationSection("diamond");
        if (diamondSection != null) {
            diamondIsland = createResourceNodeFromSection("diamond", ResourceNode.ResourceType.DIAMOND, diamondSection);
        }

        // 绿宝石岛（中间岛）
        ConfigurationSection emeraldSection = section.getConfigurationSection("emerald");
        if (emeraldSection != null) {
            emeraldIsland = createResourceNodeFromSection("emerald", ResourceNode.ResourceType.EMERALD, emeraldSection);
        }

        // 中间岛（别名）
        ConfigurationSection centerSection = section.getConfigurationSection("center");
        if (centerSection != null) {
            centerIsland = createResourceNodeFromSection("center", ResourceNode.ResourceType.EMERALD, centerSection);
        }
    }

    private ResourceNode createResourceNode(String prefix, ResourceNode.ResourceType type, Map<String, Object> map) {
        String nodeId = prefix + "_" + map.hashCode();

        Location center = new Location(
            Bukkit.getWorld(worldName),
            ((Number) map.get("x")).doubleValue(),
            ((Number) map.get("y")).doubleValue(),
            ((Number) map.get("z")).doubleValue()
        );

        double range = map.containsKey("range") ? ((Number) map.get("range")).doubleValue() : 0;
        int interval = map.containsKey("interval") ? ((Number) map.get("interval")).intValue() : 30;
        int minAmount = map.containsKey("min-amount") ? ((Number) map.get("min-amount")).intValue() : 1;
        int maxAmount = map.containsKey("max-amount") ? ((Number) map.get("max-amount")).intValue() : 3;

        return new ResourceNode(nodeId, type, center, range, interval, minAmount, maxAmount);
    }

    private ResourceNode createResourceNodeFromSection(String nodeId, ResourceNode.ResourceType type, ConfigurationSection section) {
        Location center = new Location(
            Bukkit.getWorld(worldName),
            section.getDouble("x"),
            section.getDouble("y"),
            section.getDouble("z")
        );

        double range = section.getDouble("range", 0);
        int interval = section.getInt("interval", 30);
        int minAmount = section.getInt("min-amount", 1);
        int maxAmount = section.getInt("max-amount", 3);

        return new ResourceNode(nodeId, type, center, range, interval, minAmount, maxAmount);
    }

    /**
     * 根据颜色获取岛屿
     */
    public IslandData getIsland(TeamColor color) {
        return islands.get(color);
    }

    /**
     * 验证地图是否完整
     */
    public boolean validate() {
        if (Bukkit.getWorld(worldName) == null) {
            return false;
        }

        // 检查所有队伍岛屿是否有床
        for (IslandData island : islands.values()) {
            if (!island.isValid()) {
                return false;
            }
        }

        loaded = true;
        return true;
    }

    /**
     * 获取所有铁/金资源点
     */
    public List<ResourceNode> getIronNodes() {
        List<ResourceNode> result = new ArrayList<>();
        for (ResourceNode node : resourceNodes) {
            if (node.getResourceType() == ResourceNode.ResourceType.IRON) {
                result.add(node);
            }
        }
        return result;
    }

    public List<ResourceNode> getGoldNodes() {
        List<ResourceNode> result = new ArrayList<>();
        for (ResourceNode node : resourceNodes) {
            if (node.getResourceType() == ResourceNode.ResourceType.GOLD) {
                result.add(node);
            }
        }
        return result;
    }
}