package cn.cyanbukkit.customer.command;

import cn.cyanbukkit.customer.CustomersBedWars;
import cn.cyanbukkit.customer.utils.MessageUtil;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * WorldSubCommand - 世界管理子指令处理器 (简化版)
 *
 * 指令格式：/bw world <子指令> [参数...]
 *
 * 可用子指令：
 *   tp <世界名> [玩家名]  - 传送自己或指定玩家到世界出生点
 *   load <世界名>         - 加载世界
 *   save <世界名>        - 保存并备份世界
 *   where [玩家名]       - 查看当前所在世界
 *   help                 - 显示帮助
 */
public class WorldSubCommand {

    private final CustomersBedWars plugin;

    public WorldSubCommand(CustomersBedWars plugin) {
        this.plugin = plugin;
    }

    public void execute(CommandSender sender, String[] args) {
        // 无参数，显示帮助
        if (args.length == 0) {
            sendHelp(sender);
            return;
        }

        String sub = args[0].toLowerCase();

        switch (sub) {
            case "tp":
                cmdTeleport(sender, args);
                break;
            case "load":
                cmdLoad(sender, args);
                break;
            case "save":
                cmdSave(sender, args);
                break;
            case "where":
                cmdWhere(sender, args);
                break;
            case "help":
            case "?":
                sendHelp(sender);
                break;
            default:
                sender.sendMessage(MessageUtil.color("&c未知指令 '&e" + sub + "&c'。使用 &f/bw world help &c查看帮助。"));
                break;
        }
    }

    // ==================== tp 传送 ====================

    /**
     * tp <世界名> [玩家名]
     * 传送自己或指定玩家到目标世界的出生点
     */
    private void cmdTeleport(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(MessageUtil.color("&c用法: /bw world tp <世界名>"));
            return;
        }

        if (!(sender instanceof Player)) {
            sender.sendMessage(MessageUtil.color("&c控制台不能使用此指令！"));
            return;
        }

        String worldName = args[1];
        World targetWorld = Bukkit.getWorld(worldName);

        if (targetWorld == null) {
            sender.sendMessage(MessageUtil.color("&c世界 '&e" + worldName + "&c' 未加载！"));
            return;
        }

        Player player = (Player) sender;
        player.teleport(targetWorld.getSpawnLocation());
        player.sendMessage(MessageUtil.color("&a已传送到世界: &e" + worldName));
    }

    // ==================== load 加载世界 ====================

    /**
     * load <世界名>
     * 加载世界到服务器
     */
    private void cmdLoad(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(MessageUtil.color("&c用法: /bw world load <世界名>"));
            return;
        }
        plugin.getWorldManagerCore().loadWorld(args[1], sender);
    }

    // ==================== save 保存/备份 ====================

    /**
     * save <世界名>
     * 保存并备份世界
     */
    private void cmdSave(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(MessageUtil.color("&c用法: /bw world save <世界名>"));
            return;
        }
        plugin.getWorldManagerCore().saveWorld(args[1], sender);
    }

    // ==================== where 查看位置 ====================

    /**
     * where [玩家名]
     * 查看自己或指定玩家当前所在世界
     */
    private void cmdWhere(CommandSender sender, String[] args) {
        Player targetPlayer;

        if (args.length >= 2) {
            targetPlayer = Bukkit.getPlayerExact(args[1]);
            if (targetPlayer == null || !targetPlayer.isOnline()) {
                sender.sendMessage(MessageUtil.color("&c玩家 '&e" + args[1] + "&c' 不在线！"));
                return;
            }
        } else {
            if (!(sender instanceof Player)) {
                sender.sendMessage(MessageUtil.color("&c用法: /bw world where <玩家名>"));
                return;
            }
            targetPlayer = (Player) sender;
        }

        Location loc = targetPlayer.getLocation();
        String worldName = loc.getWorld().getName();

        sender.sendMessage(MessageUtil.color("&a玩家 &e" + targetPlayer.getName() + " &a当前世界: &e" + worldName));
        sender.sendMessage(MessageUtil.color("&7位置: &f" + formatLocation(loc)));
    }

    // ==================== help 帮助 ====================

    private void sendHelp(CommandSender sender) {
        sender.sendMessage(MessageUtil.color(""));
        sender.sendMessage(MessageUtil.color("&6&l=== 世界管理帮助 ==="));
        sender.sendMessage(MessageUtil.color("&f/bw world load <世界>   &7- 加载世界到服务器"));
        sender.sendMessage(MessageUtil.color("&f/bw world save <世界>   &7- 保存并备份世界（地图重置用）"));
        sender.sendMessage(MessageUtil.color("&f/bw world tp <世界> [玩家] &7- 传送到世界出生点"));
        sender.sendMessage(MessageUtil.color("&f/bw world where [玩家]  &7- 查看当前所在世界"));
        sender.sendMessage(MessageUtil.color("&f/bw world help         &7- 显示帮助"));
        sender.sendMessage(MessageUtil.color(""));
        sender.sendMessage(MessageUtil.color("&7&o开服时会自动从备份恢复所有游戏地图并加载。"));
        sender.sendMessage(MessageUtil.color(""));
    }

    // ==================== Tab 补全 ====================

    public List<String> onTabComplete(CommandSender sender, String[] args) {
        List<String> results = new ArrayList<>();

        if (args.length == 1) {
            results.addAll(Arrays.asList("tp", "load", "save", "where", "help"));
            return filter(results, args[0]);
        }

        String sub = args[0].toLowerCase();

        // load / save / tp 的第二个参数是世界名
        if (args.length == 2 && Arrays.asList("load", "save", "tp").contains(sub)) {
            // 已加载的世界
            for (World w : Bukkit.getWorlds()) {
                results.add(w.getName());
            }
            return filter(results, args[1]);
        }

        // where 的第二个参数是玩家名
        if (args.length == 2 && sub.equals("where")) {
            for (Player p : Bukkit.getOnlinePlayers()) {
                results.add(p.getName());
            }
            return filter(results, args[1]);
        }

        // tp 的第三个参数是玩家名（第二个是世界名）
        if (args.length == 3 && sub.equals("tp")) {
            World w = Bukkit.getWorld(args[1]);
            if (w != null) {
                for (Player p : Bukkit.getOnlinePlayers()) {
                    results.add(p.getName());
                }
            }
            return filter(results, args[2]);
        }

        return results;
    }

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

    private String formatLocation(Location loc) {
        if (loc == null) return "null";
        return String.format("%.1f, %.1f, %.1f", loc.getX(), loc.getY(), loc.getZ());
    }
}