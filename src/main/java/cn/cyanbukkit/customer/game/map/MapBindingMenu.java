package cn.cyanbukkit.customer.game.map;

import cn.cyanbukkit.customer.CustomersBedWars;
import cn.cyanbukkit.customer.game.team.TeamColor;
import cn.cyanbukkit.customer.utils.MessageUtil;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * MapBindingMenu - 绑图菜单系统
 * 通过箱子UI进行地图配置
 */
public class MapBindingMenu {

    private final CustomersBedWars plugin;
    private final Map<Player, MenuSession> openMenus = new HashMap<>();

    public static final String MENU_MAIN = "§6§l绑图菜单";
    public static final String MENU_MAP_SELECT = "§6§l选择地图";
    public static final String MENU_ISLAND_LIST = "§6§l岛屿列表";
    public static final String MENU_ISLAND_BIND = "§e§l绑定岛屿";
    public static final String MENU_RESOURCE_LIST = "§6§l资源点列表";
    public static final String MENU_RESOURCE_BIND = "§e§l绑定资源点";

    public MapBindingMenu(CustomersBedWars plugin) {
        this.plugin = plugin;
    }

    /**
     * 打开主菜单
     */
    public void openMainMenu(Player player) {
        Inventory inv = Bukkit.createInventory(null, 27, MENU_MAIN);

        // 当前地图管理
        setItem(inv, 11, Material.MAP, "§a管理当前地图", "§7绑定岛屿、资源点等");
        // 创建新地图
        setItem(inv, 13, Material.EMERALD_BLOCK, "§a创建新地图", "§7配置新的游戏地图");
        // 资源点管理
        setItem(inv, 15, Material.DIAMOND_ORE, "§a资源点管理", "§7配置铁/金/钻石/绿宝石资源点");
        // 保存配置
        setItem(inv, 22, Material.SLIME_BALL, "§a保存配置", "§7保存所有地图配置到文件");

        player.openInventory(inv);
        openMenus.put(player, new MenuSession(MenuType.MAIN));
    }

    /**
     * 打开地图选择菜单
     */
    public void openMapSelectMenu(Player player) {
        MenuSession session = new MenuSession(MenuType.MAP_SELECT);
        MapBinding currentMap = plugin.getMapManager().getCurrentMap();
        session.setMapBinding(currentMap);
        openMenus.put(player, session);

        Inventory inv = Bukkit.createInventory(null, 36, MENU_MAP_SELECT);

        // 获取已加载的地图
        if (currentMap != null) {
            setItem(inv, 0, Material.FILLED_MAP, "§e" + currentMap.getDisplayName(),
                "§7世界: " + currentMap.getWorldName(),
                "§a当前地图 - 点击编辑");
        } else {
            setItem(inv, 0, Material.BARRIER, "§c无地图", "§7当前未加载任何地图");
        }

        // 返回
        setItem(inv, 35, Material.ARROW, "§c返回", "§7返回主菜单");

        player.openInventory(inv);
        Bukkit.getScheduler().runTask(plugin, () -> openMenus.put(player, session));
    }

    /**
     * 打开岛屿列表菜单
     */
    public void openIslandListMenu(Player player, MapBinding map) {
        MenuSession session = new MenuSession(MenuType.ISLAND_LIST);
        session.setMapBinding(map);
        openMenus.put(player, session);

        Inventory inv = Bukkit.createInventory(null, 54, MENU_ISLAND_LIST);

        // 8个队伍岛屿
        TeamColor[] colors = {TeamColor.RED, TeamColor.BLUE, TeamColor.GREEN, TeamColor.YELLOW,
                             TeamColor.AQUA, TeamColor.WHITE, TeamColor.PINK, TeamColor.GRAY};

        for (int i = 0; i < colors.length; i++) {
            TeamColor color = colors[i];
            IslandData island = map.getIsland(color);

            Material material = color.getWoolMaterial();
            String status = (island != null && island.isValid()) ? "§a已绑定" : "§c未绑定";

            setItem(inv, i, material, color.getChatColor() + color.getName() + " §7岛屿",
                "§7状态: " + status,
                "§e点击编辑岛屿绑定");
        }

        // 返回
        setItem(inv, 49, Material.ARROW, "§c返回", "§7返回上一层");

        player.openInventory(inv);
        Bukkit.getScheduler().runTask(plugin, () -> openMenus.put(player, session));
    }

    /**
     * 打开岛屿绑定菜单
     */
    public void openIslandBindMenu(Player player, IslandData island, TeamColor color) {
        MenuSession session = new MenuSession(MenuType.ISLAND_BIND);
        session.setIslandData(island);
        session.setTeamColor(color);
        openMenus.put(player, session);

        Inventory inv = Bukkit.createInventory(null, 27, MENU_ISLAND_BIND + " §7- §r" + color.getChatColor() + color.getName());

        // 出生点
        boolean spawnSet = island.getSpawnLocation() != null;
        setItem(inv, 2, Material.BEACON, "§a出生点",
            spawnSet ? "§a已设置 §7(" + formatLoc(island.getSpawnLocation()) + ")" : "§c未设置",
            "§e左键设置当前坐标");

        // 床位置1
        boolean bed1Set = island.getBedLocation1() != null;
        setItem(inv, 4, Material.RED_BED, "§a床位置 (头)",
            bed1Set ? "§a已设置 §7(" + formatLoc(island.getBedLocation1()) + ")" : "§c未设置",
            "§e左键设置床脚位置",
            "§e右键设置为床头位置");

        // 床位置2
        boolean bed2Set = island.getBedLocation2() != null;
        setItem(inv, 6, Material.BLUE_BED, "§a床位置 (脚)",
            bed2Set ? "§a已设置 §7(" + formatLoc(island.getBedLocation2()) + ")" : "§c未设置",
            "§e左键设置床脚位置",
            "§e右键设置为床头位置");

        // 主商店
        boolean shopSet = island.getShopLocation() != null;
        setItem(inv, 20, Material.CHEST, "§a主商店NPC",
            shopSet ? "§a已设置 §7(" + formatLoc(island.getShopLocation()) + ")" : "§c未设置",
            "§e点击设置商店位置");

        // 队伍商店
        boolean teamShopSet = island.getTeamShopLocation() != null;
        setItem(inv, 24, Material.ENDER_CHEST, "§a队伍商店NPC",
            teamShopSet ? "§a已设置 §7(" + formatLoc(island.getTeamShopLocation()) + ")" : "§c未设置",
            "§e点击设置队伍商店位置");

        // 提示信息
        setItem(inv, 13, Material.PAPER, "§e操作提示",
            "§7站在对应位置，点击物品即可绑定",
            "§7床需要设置两个位置（头和脚）");

        // 保存
        setItem(inv, 22, Material.LIME_CONCRETE, "§a保存并关闭", "§7保存当前岛屿配置");

        player.openInventory(inv);
        Bukkit.getScheduler().runTask(plugin, () -> openMenus.put(player, session));
    }

    /**
     * 打开资源点列表菜单
     */
    public void openResourceListMenu(Player player, MapBinding map) {
        MenuSession session = new MenuSession(MenuType.RESOURCE_LIST);
        session.setMapBinding(map);
        openMenus.put(player, session);

        Inventory inv = Bukkit.createInventory(null, 36, MENU_RESOURCE_LIST);

        // === 队伍资源点（铁、金）===
        setItem(inv, 0, Material.IRON_INGOT, "§f铁锭资源点",
            "§7已配置: §e" + map.getIronNodes().size() + " §7个",
            "§e点击管理");

        setItem(inv, 2, Material.GOLD_INGOT, "§6金锭资源点",
            "§7已配置: §e" + map.getGoldNodes().size() + " §7个",
            "§e点击管理");

        // === 特殊资源点（钻石、中间岛）===
        setItem(inv, 4, Material.DIAMOND, "§b钻石岛",
            map.getDiamondIsland() != null ? "§a已配置" : "§c未配置",
            "§e点击管理");

        setItem(inv, 6, Material.EMERALD, "§a中间岛 (绿宝石)",
            map.getCenterIsland() != null ? "§a已配置" : "§c未配置",
            "§e点击管理");

        // 分隔提示
        setItem(inv, 13, Material.GLASS_PANE, "§8───────────",
            "§7队伍资源点: 铁、金",
            "§7特殊资源点: 钻石、中间岛(绿宝石)");

        // === 队伍专属资源点（每个队伍独立）===
        setItem(inv, 20, Material.RED_WOOL, "§c队伍专属铁资源",
            "§7每个队伍有独立的铁资源点",
            "§e点击配置");
        setItem(inv, 22, Material.BLUE_WOOL, "§c队伍专属金资源",
            "§7每个队伍有独立的金资源点",
            "§e点击配置");
        setItem(inv, 24, Material.GREEN_WOOL, "§c队伍专属钻石资源",
            "§7每个队伍有独立的钻石资源点",
            "§e点击配置");

        // 返回
        setItem(inv, 35, Material.ARROW, "§c返回", "§7返回主菜单");

        player.openInventory(inv);
        Bukkit.getScheduler().runTask(plugin, () -> openMenus.put(player, session));
    }

    /**
     * 打开资源点绑定菜单
     */
    public void openResourceBindMenu(Player player, ResourceNode node, String nodeName, ResourceNode.ResourceType type) {
        MenuSession session = new MenuSession(MenuType.RESOURCE_BIND);
        session.setResourceNode(node);
        session.setResourceNodeName(nodeName);
        session.setResourceType(type);
        openMenus.put(player, session);

        Inventory inv = Bukkit.createInventory(null, 27, MENU_RESOURCE_BIND + " §7- §f" + type.name());

        // 中心位置
        boolean centerSet = node != null && node.getCenter() != null;
        setItem(inv, 2, Material.NETHER_STAR, "§a中心位置",
            centerSet ? "§a已设置 §7(" + formatLoc(node.getCenter()) + ")" : "§c未设置",
            "§e点击设置当前坐标为中心");

        // 范围
        int range = node != null ? (int) node.getRange() : 0;
        setItem(inv, 4, Material.CHAINMAIL_HELMET, "§a区域范围",
            "§7当前: §e" + range + " §7格",
            "§70 = 单点模式",
            "§e左键+1 | 右键-1 | Shift+左键+10");

        // 生成间隔
        int interval = node != null ? node.getInterval() : 30;
        setItem(inv, 6, Material.CLOCK, "§a生成间隔",
            "§7当前: §e" + interval + " §7秒",
            "§e左键+5 | 右键-5 | Shift+左键+30");

        // 最少数量
        int minAmount = node != null ? node.getMinAmount() : 1;
        setItem(inv, 20, Material.APPLE, "§a最少数量",
            "§7当前: §e" + minAmount,
            "§e左键+1 | 右键-1");

        // 最多数量
        int maxAmount = node != null ? node.getMaxAmount() : 3;
        setItem(inv, 24, Material.GOLDEN_APPLE, "§a最多数量",
            "§7当前: §e" + maxAmount,
            "§e左键+1 | 右键-1");

        // 提示
        setItem(inv, 13, Material.PAPER, "§e操作提示",
            "§7设置中心位置后，区域内玩家越多",
            "§7人均资源越少，鼓励争抢");

        // 保存
        setItem(inv, 22, Material.LIME_CONCRETE, "§a保存并关闭", "§7保存资源点配置");

        player.openInventory(inv);
        Bukkit.getScheduler().runTask(plugin, () -> openMenus.put(player, session));
    }

    /**
     * 创建新的资源节点
     */
    public void createResourceNode(Player player, ResourceNode.ResourceType type) {
        Location loc = player.getLocation();
        ResourceNode node = new ResourceNode(
            type.name().toLowerCase() + "_" + System.currentTimeMillis(),
            type, loc, 0, 30, 1, 3
        );

        MenuSession session = new MenuSession(MenuType.RESOURCE_BIND);
        session.setResourceNode(node);
        session.setResourceType(type);
        session.setResourceNodeName(type.name().toLowerCase());
        openMenus.put(player, session);

        player.sendMessage(MessageUtil.color("§a新资源节点已创建，请设置位置和参数"));
        openResourceBindMenu(player, node, type.name().toLowerCase(), type);
    }

    /**
     * 处理玩家点击
     */
    public void handleClick(Player player, int slot, boolean isRightClick, boolean isShiftClick) {
        MenuSession session = openMenus.get(player);
        MenuType type = session != null ? session.getType() : null;

        // 如果会话不存在，创建一个MAP_SELECT会话用于处理点击
        if (session == null) {
            // 根据菜单标题确定类型
            Inventory inv = player.getOpenInventory().getTopInventory();
            if (inv != null) {
                String title = player.getOpenInventory().getTitle();
                if (title.contains("选择地图")) {
                    type = MenuType.MAP_SELECT;
                    session = new MenuSession(MenuType.MAP_SELECT);
                    session.setMapBinding(plugin.getMapManager().getCurrentMap());
                    openMenus.put(player, session);
                }
            }
        }

        if (session == null || type == null) return;

        switch (type) {
            case MAIN -> handleMainMenuClick(player, slot);
            case MAP_SELECT -> handleMapSelectClick(player, slot);
            case ISLAND_LIST -> handleIslandListClick(player, slot, session);
            case ISLAND_BIND -> handleIslandBindClick(player, slot, isRightClick, isShiftClick, session);
            case RESOURCE_LIST -> handleResourceListClick(player, slot, session);
            case RESOURCE_BIND -> handleResourceBindClick(player, slot, isRightClick, isShiftClick, session);
        }
    }

    private void handleMainMenuClick(Player player, int slot) {
        switch (slot) {
            case 11 -> openMapSelectMenu(player);
            case 13 -> {
                player.sendMessage(MessageUtil.color("§e请输入新地图ID: /bw create <地图ID>"));
                player.closeInventory();
            }
            case 15 -> {
                MapBinding map = plugin.getMapManager().getCurrentMap();
                if (map != null) {
                    openResourceListMenu(player, map);
                } else {
                    player.sendMessage(MessageUtil.color("§c请先创建或加载地图"));
                }
            }
            case 22 -> {
                plugin.getMapManager().saveAll();
                player.sendMessage(MessageUtil.color("§a配置已保存！"));
                player.closeInventory();
            }
        }
    }

    private void handleMapSelectClick(Player player, int slot) {
        // 获取或创建会话
        MenuSession session = openMenus.computeIfAbsent(player, k -> new MenuSession(MenuType.MAP_SELECT));
        MapBinding map = session.getMapBinding();

        // 如果会话没有地图，尝试获取当前地图
        if (map == null) {
            map = plugin.getMapManager().getCurrentMap();
            session.setMapBinding(map);
        }

        switch (slot) {
            case 0 -> {
                if (map != null) {
                    openIslandListMenu(player, map);
                } else {
                    player.sendMessage(MessageUtil.color("&c没有可用的地图！请先创建地图"));
                }
            }
            case 35 -> openMainMenu(player);
        }
    }

    private void handleIslandListClick(Player player, int slot, MenuSession session) {
        if (slot == 49) {
            openMapSelectMenu(player);
            return;
        }

        if (slot >= 0 && slot < 8 && session.getMapBinding() != null) {
            MapBinding map = session.getMapBinding();
            TeamColor[] colors = {TeamColor.RED, TeamColor.BLUE, TeamColor.GREEN, TeamColor.YELLOW,
                                 TeamColor.AQUA, TeamColor.WHITE, TeamColor.PINK, TeamColor.GRAY};
            TeamColor color = colors[slot];
            IslandData island = map.getIsland(color);
            if (island == null) {
                island = new IslandData(color);
                map.getIslands().put(color, island);
            }
            openIslandBindMenu(player, island, color);
        }
    }

    private void handleIslandBindClick(Player player, int slot, boolean isRightClick, boolean isShiftClick, MenuSession session) {
        IslandData island = session.getIslandData();
        Location loc = player.getLocation();

        switch (slot) {
            case 2 -> {
                island.setSpawnLocation(loc);
                player.sendMessage(MessageUtil.color("§a出生点已设置为: " + formatLoc(loc)));
            }
            case 4 -> {
                if (isRightClick) {
                    island.setBedLocation(island.getBedLocation1() != null ? island.getBedLocation2() : loc, loc);
                } else {
                    island.setBedLocation(loc, island.getBedLocation2() != null ? island.getBedLocation2() : loc);
                }
                player.sendMessage(MessageUtil.color("§a床位置1已设置"));
            }
            case 6 -> {
                if (isRightClick) {
                    island.setBedLocation(island.getBedLocation1() != null ? island.getBedLocation1() : loc, loc);
                } else {
                    island.setBedLocation(island.getBedLocation1() != null ? island.getBedLocation1() : loc, loc);
                }
                player.sendMessage(MessageUtil.color("§a床位置2已设置"));
            }
            case 20 -> island.setShopLocation(loc);
            case 24 -> island.setTeamShopLocation(loc);
            case 22 -> {
                player.sendMessage(MessageUtil.color("§a岛屿配置已保存！"));
                MapBinding map = session.getMapBinding();
                if (map != null) {
                    openIslandListMenu(player, map);
                } else {
                    player.closeInventory();
                }
            }
        }

        // 刷新菜单
        openIslandBindMenu(player, island, session.getTeamColor());
    }

    private void handleResourceListClick(Player player, int slot, MenuSession session) {
        if (slot == 35) {
            openMainMenu(player);
            return;
        }

        MapBinding map = session.getMapBinding();
        if (map == null) return;

        switch (slot) {
            case 0 -> {
                if (map.getIronNodes().isEmpty()) {
                    createResourceNode(player, ResourceNode.ResourceType.IRON);
                } else {
                    ResourceNode node = map.getIronNodes().get(0);
                    openResourceBindMenu(player, node, "iron", ResourceNode.ResourceType.IRON);
                }
            }
            case 2 -> {
                if (map.getGoldNodes().isEmpty()) {
                    createResourceNode(player, ResourceNode.ResourceType.GOLD);
                } else {
                    ResourceNode node = map.getGoldNodes().get(0);
                    openResourceBindMenu(player, node, "gold", ResourceNode.ResourceType.GOLD);
                }
            }
            case 4 -> openResourceBindMenu(player, map.getDiamondIsland(), "diamond", ResourceNode.ResourceType.DIAMOND);
            case 6 -> openResourceBindMenu(player, map.getCenterIsland(), "center", ResourceNode.ResourceType.EMERALD);
        }
    }

    private void handleResourceBindClick(Player player, int slot, boolean isRightClick, boolean isShiftClick, MenuSession session) {
        ResourceNode node = session.getResourceNode();
        if (node == null) {
            // 创建新节点
            if (slot == 2) {
                createResourceNode(player, session.getResourceType());
            }
            return;
        }

        int delta = isShiftClick ? 10 : 1;
        if (isRightClick) delta = -delta;

        switch (slot) {
            case 2 -> {
                // 位置已在上方创建节点时设置
                player.sendMessage(MessageUtil.color("§a中心位置已设置为当前坐标"));
            }
            case 4 -> {
                // 范围调整需要反射或重新创建节点，暂时提示
                player.sendMessage(MessageUtil.color("§e范围调整功能开发中"));
            }
            case 6 -> {
                player.sendMessage(MessageUtil.color("§e间隔调整功能开发中"));
            }
            case 22 -> {
                player.sendMessage(MessageUtil.color("§a资源点配置已保存！"));
                MapBinding map = session.getMapBinding();
                if (map != null) {
                    openResourceListMenu(player, map);
                } else {
                    player.closeInventory();
                }
            }
        }

        // 刷新
        openResourceBindMenu(player, node, session.getResourceNodeName(), session.getResourceType());
    }

    // ==================== 工具方法 ====================

    private void setItem(Inventory inv, int slot, Material material, String name, String... lore) {
        ItemStack item = new ItemStack(material, 1);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(name);
        if (lore.length > 0) {
            meta.setLore(Arrays.asList(lore));
        }
        item.setItemMeta(meta);
        inv.setItem(slot, item);
    }

    private String formatLoc(Location loc) {
        if (loc == null) return "未设置";
        return String.format("%.0f, %.0f, %.0f", loc.getX(), loc.getY(), loc.getZ());
    }

    public void closeMenu(Player player) {
        openMenus.remove(player);
        // 不要调用 player.closeInventory()，会触发递归
    }

    public void removeSession(Player player) {
        openMenus.remove(player);
    }

    /**
     * 刷新指定槽位的物品（防止物品被拿走后菜单错乱）
     */
    public void refreshSlot(Player player, int slot) {
        MenuSession session = openMenus.get(player);
        if (session == null) return;

        Inventory inv = player.getOpenInventory().getTopInventory();
        if (inv == null) return;

        // 根据菜单类型和槽位刷新物品
        MenuType type = session.getType();
        switch (type) {
            case MAP_SELECT -> {
                if (slot == 35) {
                    setItem(inv, 35, Material.ARROW, "§c返回", "§7返回主菜单");
                } else if (slot == 0) {
                    MapBinding map = session.getMapBinding();
                    if (map != null) {
                        setItem(inv, 0, Material.FILLED_MAP, "§e" + map.getDisplayName(),
                            "§7世界: " + map.getWorldName(),
                            "§a当前地图 - 点击编辑");
                    } else {
                        setItem(inv, 0, Material.BARRIER, "§c无地图", "§7当前未加载任何地图");
                    }
                }
            }
            case ISLAND_LIST -> {
                if (slot == 49) {
                    setItem(inv, 49, Material.ARROW, "§c返回", "§7返回上一层");
                }
            }
            default -> {}
        }
    }

    // ==================== 菜单会话 ====================

    public enum MenuType {
        MAIN, MAP_SELECT, ISLAND_LIST, ISLAND_BIND, RESOURCE_LIST, RESOURCE_BIND
    }

    public static class MenuSession {
        private final MenuType type;
        private MapBinding mapBinding;
        private IslandData islandData;
        private TeamColor teamColor;
        private ResourceNode resourceNode;
        private String resourceNodeName;
        private ResourceNode.ResourceType resourceType;

        public MenuSession(MenuType type) {
            this.type = type;
        }

        public MenuType getType() { return type; }
        public MapBinding getMapBinding() { return mapBinding; }
        public void setMapBinding(MapBinding map) { this.mapBinding = map; }
        public IslandData getIslandData() { return islandData; }
        public void setIslandData(IslandData data) { this.islandData = data; }
        public TeamColor getTeamColor() { return teamColor; }
        public void setTeamColor(TeamColor color) { this.teamColor = color; }
        public ResourceNode getResourceNode() { return resourceNode; }
        public void setResourceNode(ResourceNode node) { this.resourceNode = node; }
        public String getResourceNodeName() { return resourceNodeName; }
        public void setResourceNodeName(String name) { this.resourceNodeName = name; }
        public ResourceNode.ResourceType getResourceType() { return resourceType; }
        public void setResourceType(ResourceNode.ResourceType type) { this.resourceType = type; }
    }
}