package cn.cyanbukkit.customer.scoreboard;

import cn.cyanbukkit.customer.CustomersBedWars;
import cn.cyanbukkit.customer.game.player.GamePlayer;
import cn.cyanbukkit.customer.game.room.GameRoom;
import cn.cyanbukkit.customer.game.room.RoomStatus;
import cn.cyanbukkit.customer.game.team.GameTeam;
import cn.cyanbukkit.customer.game.team.TeamColor;
import cn.cyanbukkit.customer.utils.MessageUtil;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.*;

import java.util.*;

/**
 * ScoreboardManager - 计分板管理器
 * 管理所有游戏房间的计分板显示
 */
public class ScoreboardManager {

    private final CustomersBedWars plugin;
    private final Map<UUID, Scoreboard> playerScoreboards = new HashMap<>();

    public ScoreboardManager(CustomersBedWars plugin) {
        this.plugin = plugin;
    }

    /**
     * 为玩家创建或更新计分板
     */
    public void updateScoreboard(Player player) {
        GameRoom room = plugin.getGameManager().findRoomByPlayer(player);
        if (room == null) {
            clearScoreboard(player);
            return;
        }

        Scoreboard scoreboard = playerScoreboards.computeIfAbsent(player.getUniqueId(),
            k -> Bukkit.getScoreboardManager().getNewScoreboard());

        updateRoomScoreboard(player, room, scoreboard);
        player.setScoreboard(scoreboard);
    }

    /**
     * 更新房间计分板
     */
    private void updateRoomScoreboard(Player player, GameRoom room, Scoreboard scoreboard) {
        RoomStatus status = room.getStatus();

        // 清除旧目标
        for (Objective objective : scoreboard.getObjectives()) {
            objective.unregister();
        }
        for (String entry : scoreboard.getEntries()) {
            scoreboard.resetScores(entry);
        }

        // 创建新目标
        String title = getTitleForStatus(status);
        Objective objective = scoreboard.registerNewObjective("bedwars", Criteria.DUMMY,
            MessageUtil.color(title));
        objective.setDisplaySlot(DisplaySlot.SIDEBAR);

        int score = getScoreboardContent(player, room, scoreboard, objective);

        // 更新所有玩家的计分板（保持同步）
        for (Player online : room.getOnlinePlayers()) {
            if (online.isOnline() && !online.equals(player)) {
                updatePlayerScoreboard(online, room);
            }
        }
    }

    /**
     * 更新单个玩家的计分板内容
     */
    private void updatePlayerScoreboard(Player player, GameRoom room) {
        UUID uuid = player.getUniqueId();
        Scoreboard scoreboard = playerScoreboards.computeIfAbsent(uuid,
            k -> Bukkit.getScoreboardManager().getNewScoreboard());

        RoomStatus status = room.getStatus();

        // 清除旧目标
        for (Objective objective : scoreboard.getObjectives()) {
            objective.unregister();
        }
        for (String entry : scoreboard.getEntries()) {
            scoreboard.resetScores(entry);
        }

        String title = getTitleForStatus(status);
        Objective objective = scoreboard.registerNewObjective("bedwars", Criteria.DUMMY,
            MessageUtil.color(title));
        objective.setDisplaySlot(DisplaySlot.SIDEBAR);

        getScoreboardContent(player, room, scoreboard, objective);

        if (player.isOnline()) {
            player.setScoreboard(scoreboard);
        }
    }

    /**
     * 根据状态获取标题
     */
    private String getTitleForStatus(RoomStatus status) {
        switch (status) {
            case IDLE:
                return "&6&l起床战争 &7- &f等待中";
            case WAITING:
                return "&6&l起床战争 &7- &e等待玩家";
            case COUNTDOWN:
                return "&6&l起床战争 &7- &c即将开始";
            case PLAYING:
                return "&6&l起床战争 &7- &a游戏中";
            case ENDING:
                return "&6&l起床战争 &7- &c游戏结束";
            case RESETTING:
                return "&6&l起床战争 &7- &e重置中";
            default:
                return "&6&l起床战争";
        }
    }

    /**
     * 生成计分板内容并返回下一行分数
     */
    private int getScoreboardContent(Player player, GameRoom room, Scoreboard scoreboard, Objective objective) {
        RoomStatus status = room.getStatus();
        int score = 0;

        switch (status) {
            case IDLE:
            case WAITING:
            case COUNTDOWN:
                score = buildWaitingScoreboard(room, score, objective);
                break;
            case PLAYING:
                score = buildPlayingScoreboard(player, room, score, objective);
                break;
            case ENDING:
            case RESETTING:
                score = buildEndingScoreboard(room, score, objective);
                break;
        }

        return score;
    }

    /**
     * 等待/等待开始状态的计分板
     */
    private int buildWaitingScoreboard(GameRoom room, int score, Objective objective) {
        // 房间信息
        addScore(objective, score++, "&7房间: &f" + room.getRoomId());
        addScore(objective, score++, "&7世界: &f" + room.getWorldName());
        addScore(objective, score++, " ");
        addScore(objective, score++, "&e玩家 &7(" + room.getPlayerCount() + "/" + room.getMaxPlayers() + ")");

        // 等待中的玩家列表
        for (Player p : room.getOnlinePlayers()) {
            addScore(objective, score++, "&7  " + p.getName());
        }

        addScore(objective, score++, " ");

        // 状态提示
        if (room.getStatus() == RoomStatus.COUNTDOWN) {
            addScore(objective, score++, "&c游戏即将开始!");
            addScore(objective, score++, "&e倒计时: &f" + room.getCountdownRemaining() + "s");
        } else {
            addScore(objective, score++, "&7等待更多玩家...");
            addScore(objective, score++, "&7最低需要: &f" + room.getMinPlayers() + " &7人");
        }

        return score;
    }

    /**
     * 游戏进行中状态的计分板
     */
    private int buildPlayingScoreboard(Player player, GameRoom room, int score, Objective objective) {
        GamePlayer gp = room.getGamePlayer(player);
        GameTeam playerTeam = gp != null ? gp.getTeam() : null;

        // 房间信息
        addScore(objective, score++, "&6&l游戏进行中");
        addScore(objective, score++, "&7房间: &f" + room.getRoomId());
        addScore(objective, score++, "&7时间: &f" + formatTime(room.getGameTimeRemaining()));
        addScore(objective, score++, " ");

        // ===== 队伍状态 =====
        addScore(objective, score++, "&e&l队伍状态");

        for (GameTeam team : room.getTeams()) {
            if (!team.isActive()) continue;

            String bedStatus = team.hasBed() ? "&a✔" : "&c✖";
            String aliveCount = String.valueOf(team.getAliveMemberCount());

            // 获取该队伍的成员列表
            StringBuilder members = new StringBuilder();
            for (GamePlayer member : team.getMembers()) {
                members.append(member.getName()).append("&7, ");
            }
            String memberList = members.length() > 0 ? members.substring(0, members.length() - 4) : "";

            // 队伍行
            addScore(objective, score++, "  " + team.getColor().getChatColor() + team.getColor().getName() +
                " &7[" + bedStatus + "&7] &f" + aliveCount + " &7存活");

            // 该队伍成员（高亮玩家自己所在队伍）
            String memberLine = "    &8" + (memberList.isEmpty() ? "无成员" : memberList);
            if (team.equals(playerTeam)) {
                // 突出显示玩家自己的队伍成员
                for (GamePlayer member : team.getMembers()) {
                    String marker = member.getPlayer() != null && member.getPlayer().equals(player) ? "&f" : "&7";
                    addScore(objective, score++, "    " + marker + "  " + member.getName());
                }
            }
        }

        addScore(objective, score++, " ");

        // ===== 玩家个人状态 =====
        if (playerTeam != null) {
            addScore(objective, score++, "&e&l个人状态");
            addScore(objective, score++, "&7队伍: " + playerTeam.getColor().getChatColor() + playerTeam.getColor().getName());
            addScore(objective, score++, "&7床: " + (playerTeam.hasBed() ? "&a完好" : "&c已破坏"));

            if (gp != null) {
                String aliveStatus = gp.isAlive() ? "&a存活" : "&c死亡";
                addScore(objective, score++, "&7状态: " + aliveStatus);

                if (!gp.isAlive() && gp.canRespawn()) {
                    addScore(objective, score++, "&e等待复活...");
                } else if (!gp.isAlive()) {
                    addScore(objective, score++, "&c无法复活!");
                }

                addScore(objective, score++, " ");
                addScore(objective, score++, "&7击杀: &f" + gp.getKills());
                addScore(objective, score++, "&7最终击杀: &f" + gp.getFinalKills());
                addScore(objective, score++, "&7床破坏: &f" + gp.getBedsDestroyed());

                addScore(objective, score++, " ");
                addScore(objective, score++, "&7铁: &f" + gp.getIronCollected());
                addScore(objective, score++, "&7金: &f" + gp.getGoldCollected());
                addScore(objective, score++, "&7钻石: &f" + gp.getDiamondCollected());
                addScore(objective, score++, "&7绿宝石: &f" + gp.getEmeraldCollected());
            }
        }

        addScore(objective, score++, " ");
        addScore(objective, score++, "&7玩家: &f" + room.getPlayerCount() + "/" + room.getMaxPlayers());

        return score;
    }

    /**
     * 游戏结束状态的计分板
     */
    private int buildEndingScoreboard(GameRoom room, int score, Objective objective) {
        addScore(objective, score++, "&6&l游戏结束");

        GameTeam winner = findWinner(room);
        if (winner != null) {
            addScore(objective, score++, " ");
            addScore(objective, score++, "&e获胜队伍:");
            addScore(objective, score++, winner.getColor().getChatColor() + winner.getColor().getName());
        } else {
            addScore(objective, score++, " ");
            addScore(objective, score++, "&7平局!");
        }

        addScore(objective, score++, " ");

        // 结算统计
        addScore(objective, score++, "&e&l统计数据");

        for (GameTeam team : room.getTeams()) {
            if (!team.isActive()) continue;
            int alive = team.getAliveMemberCount();
            addScore(objective, score++, "  " + team.getColor().getChatColor() + team.getColor().getName() +
                "&7: &f" + alive + " &7存活");
        }

        addScore(objective, score++, " ");
        addScore(objective, score++, "&7房间重置中...");

        return score;
    }

    /**
     * 查找获胜队伍
     */
    private GameTeam findWinner(GameRoom room) {
        List<GameTeam> aliveTeams = new ArrayList<>();
        for (GameTeam team : room.getTeams()) {
            if (team.isActive() && team.hasAliveMembers()) {
                aliveTeams.add(team);
            }
        }
        return aliveTeams.size() == 1 ? aliveTeams.get(0) : null;
    }

    /**
     * 清除玩家计分板
     */
    public void clearScoreboard(Player player) {
        playerScoreboards.remove(player.getUniqueId());
        player.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard());
    }

    /**
     * 添加计分板行
     */
    private void addScore(Objective objective, int score, String text) {
        objective.getScore(MessageUtil.color(text)).setScore(score);
    }

    /**
     * 格式化时间 (MM:SS)
     */
    private String formatTime(int seconds) {
        int minutes = seconds / 60;
        int secs = seconds % 60;
        return String.format("%02d:%02d", minutes, secs);
    }

    /**
     * 移除玩家的计分板引用
     */
    public void removePlayer(UUID uuid) {
        playerScoreboards.remove(uuid);
    }
}