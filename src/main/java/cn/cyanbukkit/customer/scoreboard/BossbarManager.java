package cn.cyanbukkit.customer.scoreboard;

import cn.cyanbukkit.customer.CustomersBedWars;
import cn.cyanbukkit.customer.game.room.GameRoom;
import cn.cyanbukkit.customer.game.room.RoomStatus;
import cn.cyanbukkit.customer.game.team.GameTeam;
import cn.cyanbukkit.customer.utils.MessageUtil;
import org.bukkit.Bukkit;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarFlag;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * BossbarManager - Boss条管理器
 * 为游戏中的玩家显示Boss条，展示游戏状态和队伍信息
 */
public class BossbarManager {

    private final CustomersBedWars plugin;
    private final Map<UUID, BossBar> playerBossbars = new HashMap<>();

    public BossbarManager(CustomersBedWars plugin) {
        this.plugin = plugin;
    }

    /**
     * 为玩家更新Boss条
     */
    public void updateBossbar(Player player) {
        GameRoom room = plugin.getGameManager().findRoomByPlayer(player);
        if (room == null) {
            removeBossbar(player);
            return;
        }

        updateRoomBossbar(player, room);
    }

    /**
     * 更新房间Boss条
     */
    private void updateRoomBossbar(Player player, GameRoom room) {
        UUID uuid = player.getUniqueId();

        BossBar bossbar = playerBossbars.get(uuid);
        if (bossbar == null) {
            bossbar = Bukkit.createBossBar(
                MessageUtil.color("&6&l起床战争"),
                BarColor.RED,
                BarStyle.SEGMENTED_20,
                BarFlag.PLAY_BOSS_MUSIC
            );
            playerBossbars.put(uuid, bossbar);
        }

        // 更新Boss条内容
        String title = buildBossbarTitle(player, room);
        bossbar.setTitle(MessageUtil.color(title));

        // 设置进度
        double progress = calculateProgress(room);
        bossbar.setProgress(Math.max(0, Math.min(1, progress)));

        // 设置颜色（根据游戏状态）
        BarColor color = getBossbarColor(room);
        bossbar.setColor(color);

        // 添加玩家
        if (!bossbar.getPlayers().contains(player)) {
            bossbar.addPlayer(player);
        }
    }

    /**
     * 构建Boss条标题
     */
    private String buildBossbarTitle(Player player, GameRoom room) {
        RoomStatus status = room.getStatus();

        switch (status) {
            case IDLE:
            case WAITING:
                return buildWaitingTitle(room);
            case COUNTDOWN:
                return buildCountdownTitle(room);
            case PLAYING:
                return buildPlayingTitle(player, room);
            case ENDING:
                return buildEndingTitle(room);
            default:
                return "&6&l起床战争";
        }
    }

    /**
     * 构建等待状态Boss条
     */
    private String buildWaitingTitle(GameRoom room) {
        return "&6&l起床战争 &7- &e等待玩家 &7[" + room.getPlayerCount() + "/" + room.getMaxPlayers() + "]";
    }

    /**
     * 构建倒计时状态Boss条
     */
    private String buildCountdownTitle(GameRoom room) {
        return "&6&l起床战争 &7- &c倒计时 &f" + room.getCountdownRemaining() + "s &7开始!";
    }

    /**
     * 构建游戏中状态Boss条（显示所有队伍床状态）
     */
    private String buildPlayingTitle(Player player, GameRoom room) {
        StringBuilder sb = new StringBuilder();
        sb.append("&6&l起床战争 &7| &f").append(formatTime(room.getGameTimeRemaining())).append(" &7| ");

        // 显示各队伍床状态
        for (GameTeam team : room.getTeams()) {
            if (team.isActive()) {
                String bedIcon = team.hasBed() ? "&a●" : "&c●";
                sb.append(team.getColor().getChatColor()).append(bedIcon).append("&7 ");
            }
        }

        return sb.toString();
    }

    /**
     * 构建结束状态Boss条
     */
    private String buildEndingTitle(GameRoom room) {
        GameTeam winner = findWinner(room);
        if (winner != null) {
            return "&6&l起床战争 &7- &e" + winner.getColor().getDisplayName() + " &a获胜!";
        }
        return "&6&l起床战争 &7- &e游戏结束 &7- &f平局";
    }

    /**
     * 计算Boss条进度
     */
    private double calculateProgress(GameRoom room) {
        RoomStatus status = room.getStatus();

        switch (status) {
            case WAITING:
            case IDLE:
                return (double) room.getPlayerCount() / room.getMaxPlayers();
            case COUNTDOWN:
                return (double) room.getCountdownRemaining() / room.getWaitTime();
            case PLAYING:
                return (double) room.getGameTimeRemaining() / room.getGameTime();
            case ENDING:
                return 1.0;
            default:
                return 1.0;
        }
    }

    /**
     * 获取Boss条颜色
     */
    private BarColor getBossbarColor(GameRoom room) {
        switch (room.getStatus()) {
            case WAITING:
            case IDLE:
                return BarColor.BLUE;
            case COUNTDOWN:
                return BarColor.YELLOW;
            case PLAYING:
                // 检查是否有队伍床被破坏
                for (GameTeam team : room.getTeams()) {
                    if (team.isActive() && !team.hasBed()) {
                        return BarColor.RED;
                    }
                }
                return BarColor.GREEN;
            case ENDING:
                return BarColor.PURPLE;
            default:
                return BarColor.RED;
        }
    }

    /**
     * 查找获胜队伍
     */
    private GameTeam findWinner(GameRoom room) {
        for (GameTeam team : room.getTeams()) {
            if (team.isActive() && team.hasAliveMembers()) {
                return team;
            }
        }
        return null;
    }

    /**
     * 移除玩家Boss条
     */
    public void removeBossbar(Player player) {
        UUID uuid = player.getUniqueId();
        BossBar bossbar = playerBossbars.remove(uuid);
        if (bossbar != null) {
            bossbar.removePlayer(player);
        }
    }

    /**
     * 格式化时间
     */
    private String formatTime(int seconds) {
        int minutes = seconds / 60;
        int secs = seconds % 60;
        return String.format("%02d:%02d", minutes, secs);
    }

    /**
     * 移除所有玩家的Boss条引用
     */
    public void clearAll() {
        for (UUID uuid : new HashMap<>(playerBossbars).keySet()) {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null) {
                removeBossbar(player);
            }
        }
        playerBossbars.clear();
    }
}