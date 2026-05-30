package cn.cyanbukkit.customer.command;

import cn.cyanbukkit.customer.CustomersBedWars;
import cn.cyanbukkit.customer.utils.MessageUtil;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * BedWarsCommand - 起床战争主指令处理器
 *
 * 指令结构：
 *   /bw                    - 显示帮助
 *   /bw world ...          - 世界管理子指令（委托给 WorldSubCommand）
 *   /bw join [房间名]       - 加入游戏房间
 *   /bw leave              - 离开当前房间
 *   /bw reload             - 重载配置
 *
 * 权限节点：
 *   bedwars.user           - 普通玩家权限（join, leave）
 *   bedwars.admin          - 管理员权限（world, reload）
 *   bedwars.*              - 所有权限
 */
public class BedWarsCommand implements CommandExecutor, TabCompleter {

    private final CustomersBedWars plugin;
    private final WorldSubCommand worldSubCommand;

    public BedWarsCommand(CustomersBedWars plugin) {
        this.plugin = plugin;
        this.worldSubCommand = new WorldSubCommand(plugin);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        // 无参数，显示主帮助
        if (args.length == 0) {
            sendMainHelp(sender);
            return true;
        }

        String sub = args[0].toLowerCase();

        switch (sub) {
            case "world":
                // 需要管理员权限
                if (!sender.hasPermission("bedwars.admin")) {
                    sender.sendMessage(MessageUtil.color("&c你没有权限使用世界管理指令！"));
                    return true;
                }
                // 将剩余参数传递给世界子指令
                String[] worldArgs = Arrays.copyOfRange(args, 1, args.length);
                worldSubCommand.execute(sender, worldArgs);
                break;

            case "create":
                if (!sender.hasPermission("bedwars.admin")) {
                    sender.sendMessage(MessageUtil.color("&c你没有权限！"));
                    return true;
                }
                if (args.length < 2) {
                    sender.sendMessage(MessageUtil.color("&c用法: /bw create <地图名字>"));
                    return true;
                }
                handleCreate(sender, args[1]);
                break;

            case "mapmenu":
            case "map":
                if (!sender.hasPermission("bedwars.admin")) {
                    sender.sendMessage(MessageUtil.color("&c你没有权限！"));
                    return true;
                }
                handleMapMenu(sender);
                break;

            case "join":
                if (!sender.hasPermission("bedwars.user")) {
                    sender.sendMessage(MessageUtil.color("&c你没有权限！"));
                    return true;
                }
                // TODO: 实现加入房间逻辑
                if (args.length < 2) {
                    sender.sendMessage(MessageUtil.color("&c用法: /bw join <房间名>"));
                    return true;
                }
                handleJoin(sender, args[1]);
                break;

            case "leave":
                if (!sender.hasPermission("bedwars.user")) {
                    sender.sendMessage(MessageUtil.color("&c你没有权限！"));
                    return true;
                }
                handleLeave(sender);
                break;

            case "reload":
                if (!sender.hasPermission("bedwars.admin")) {
                    sender.sendMessage(MessageUtil.color("&c你没有权限！"));
                    return true;
                }
                plugin.getGameConfig().reload();
                plugin.getGameManager().getRooms().clear();
                plugin.getGameManager().loadRooms();
                sender.sendMessage(MessageUtil.color("&a配置已重载！"));
                break;

            case "help":
            case "?":
                sendMainHelp(sender);
                break;

            default:
                sender.sendMessage(MessageUtil.color("&c未知子指令 '&e" + sub + "&c'。使用 /bw help 查看帮助。"));
                break;
        }

        return true;
    }

    /**
     * 处理创建地图（进入绑图模式）
     */
    private void handleCreate(CommandSender sender, String mapName) {
        if (!(sender instanceof org.bukkit.entity.Player)) {
            sender.sendMessage(MessageUtil.color("&c只有玩家可以创建地图！"));
            return;
        }
        org.bukkit.entity.Player player = (org.bukkit.entity.Player) sender;

        // 检查地图是否已存在
        if (plugin.getMapManager().getMap(mapName) != null) {
            player.sendMessage(MessageUtil.color("&c地图 '&e" + mapName + "&c' 已存在！请使用其他名称。"));
            return;
        }

        // 创建新地图（使用当前世界作为地图世界）
        String worldName = player.getWorld().getName();
        cn.cyanbukkit.customer.game.map.MapBinding map = plugin.getMapManager().createMap(mapName, worldName, mapName);
        plugin.getMapManager().setCurrentMap(map);

        // 打开绑图菜单
        plugin.getMapManager().getMenu().openIslandListMenu(player, map);

        player.sendMessage(MessageUtil.color("&a地图 '&e" + mapName + "&a' 创建成功！"));
        player.sendMessage(MessageUtil.color("&e当前世界: &f" + worldName));
        player.sendMessage(MessageUtil.color("&e请在菜单中选择岛屿进行绑定。"));
    }

    /**
     * 处理打开绑图菜单
     */
    private void handleMapMenu(CommandSender sender) {
        if (!(sender instanceof org.bukkit.entity.Player)) {
            sender.sendMessage(MessageUtil.color("&c只有玩家可以打开绑图菜单！"));
            return;
        }
        org.bukkit.entity.Player player = (org.bukkit.entity.Player) sender;

        cn.cyanbukkit.customer.game.map.MapBinding currentMap = plugin.getMapManager().getCurrentMap();
        if (currentMap == null) {
            player.sendMessage(MessageUtil.color("&c当前没有选中的地图！请先使用 &e/bw create <地图名> &c创建地图。"));
            return;
        }

        plugin.getMapManager().getMenu().openMainMenu(player);
    }

    /**
     * 处理加入房间
     */
    private void handleJoin(CommandSender sender, String roomId) {
        if (!(sender instanceof org.bukkit.entity.Player)) {
            sender.sendMessage(MessageUtil.color("&c只有玩家可以加入房间！"));
            return;
        }
        org.bukkit.entity.Player player = (org.bukkit.entity.Player) sender;
        var room = plugin.getGameManager().getRoom(roomId);
        if (room == null) {
            player.sendMessage(MessageUtil.color("&c房间 '&e" + roomId + "&c' 不存在！"));
            return;
        }
        room.join(player);
    }

    /**
     * 处理离开房间
     */
    private void handleLeave(CommandSender sender) {
        if (!(sender instanceof org.bukkit.entity.Player)) {
            sender.sendMessage(MessageUtil.color("&c只有玩家可以离开房间！"));
            return;
        }
        org.bukkit.entity.Player player = (org.bukkit.entity.Player) sender;
        for (var room : plugin.getGameManager().getRooms().values()) {
            if (room.isInRoom(player)) {
                room.leave(player);
                return;
            }
        }
        player.sendMessage(MessageUtil.color("&c你不在任何房间中！"));
    }

    /**
     * 发送主帮助信息
     */
    private void sendMainHelp(CommandSender sender) {
        sender.sendMessage(MessageUtil.color(""));
        sender.sendMessage(MessageUtil.color("&6&l=== CustomersBedWars 起床战争 ==="));
        sender.sendMessage(MessageUtil.color("&e/bw join <房间名> &7- 加入指定游戏房间"));
        sender.sendMessage(MessageUtil.color("&e/bw leave &7- 离开当前游戏房间"));
        if (sender.hasPermission("bedwars.admin")) {
            sender.sendMessage(MessageUtil.color("&e/bw load <世界> &7- 加载游戏世界"));
            sender.sendMessage(MessageUtil.color("&e/bw create <地图名> &7- 创建地图并绑定"));
            sender.sendMessage(MessageUtil.color("&e/bw bind <房间> <世界> &7- 绑定地图并备份"));
            sender.sendMessage(MessageUtil.color("&e/bw reload &7- 重载插件配置"));
        }
        sender.sendMessage(MessageUtil.color("&e/bw help &7- 显示此帮助"));
        sender.sendMessage(MessageUtil.color(""));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> results = new ArrayList<>();

        if (args.length == 1) {
            results.add("join");
            results.add("leave");
            results.add("help");
            if (sender.hasPermission("bedwars.admin")) {
                results.add("world");
                results.add("create");
                results.add("mapmenu");
                results.add("map");
                results.add("reload");
            }
            return filter(results, args[0]);
        }

        if (args.length >= 2 && args[0].equalsIgnoreCase("world") && sender.hasPermission("bedwars.admin")) {
            String[] worldArgs = Arrays.copyOfRange(args, 1, args.length);
            return worldSubCommand.onTabComplete(sender, worldArgs);
        }

        if (args.length == 2 && args[0].equalsIgnoreCase("join")) {
            results.addAll(plugin.getGameManager().getRooms().keySet());
            return filter(results, args[1]);
        }

        if (args.length == 2 && args[0].equalsIgnoreCase("create")) {
            return filter(new java.util.ArrayList<>(plugin.getMapManager().getAllMaps().keySet()), args[1]);
        }

        return results;
    }

    private boolean isSimpleWorldCommand(String sub) {
        return sub.equalsIgnoreCase("load")
                || sub.equalsIgnoreCase("tp")
                || sub.equalsIgnoreCase("where")
                || sub.equalsIgnoreCase("worlds")
                || sub.equalsIgnoreCase("bind");
    }

    /**
     * 过滤补全列表
     */
    private List<String> filter(List<String> list, String prefix) {
        if (prefix == null || prefix.isEmpty()) return list;
        List<String> filtered = new ArrayList<>();
        for (String s : list) {
            if (s.toLowerCase().startsWith(prefix.toLowerCase())) {
                filtered.add(s);
            }
        }
        return filtered;
    }
}
