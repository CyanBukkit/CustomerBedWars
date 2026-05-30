package cn.cyanbukkit.customer.game.room;

import cn.cyanbukkit.customer.CustomersBedWars;
import cn.cyanbukkit.customer.game.player.GamePlayer;
import cn.cyanbukkit.customer.game.team.GameTeam;
import cn.cyanbukkit.customer.game.team.TeamColor;
import cn.cyanbukkit.customer.utils.MessageUtil;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.util.*;

/**
 * GameRoom - 游戏房间（核心类）
 * 代表一局起床战争游戏，管理玩家、队伍、游戏状态与生命周期
 */
public class GameRoom {

    private final CustomersBedWars plugin;
    private final String roomId;          // 房间唯一标识
    private final String worldName;       // 对应的游戏世界名
    private final int minPlayers;         // 最少玩家数（满足后才开始倒计时）
    private final int maxPlayers;         // 最大玩家数
    private final int waitTime;           // 倒计时时间（秒）
    private final int gameTime;           // 游戏总时长（秒）

    // 房间当前状态
    private RoomStatus status = RoomStatus.IDLE;

    // 玩家数据：UUID -> GamePlayer
    private final Map<UUID, GamePlayer> players = new HashMap<>();

    // 队伍列表
    private final List<GameTeam> teams = new ArrayList<>();

    // 倒计时任务引用（用于取消）
    private BukkitTask countdownTask = null;
    private int countdownRemaining = 0;

    // 游戏进行中的任务引用
    private BukkitTask gameTask = null;
    private int gameTimeRemaining = 0;

    // 等待大厅出生点（从配置加载，若未配置则使用世界出生点）
    private Location lobbySpawn;

    // ==================== 构造 ====================

    public GameRoom(CustomersBedWars plugin, String roomId, String worldName,
                    int minPlayers, int maxPlayers, int waitTime, int gameTime) {
        this.plugin = plugin;
        this.roomId = roomId;
        this.worldName = worldName;
        this.minPlayers = minPlayers;
        this.maxPlayers = maxPlayers;
        this.waitTime = waitTime;
        this.gameTime = gameTime;

        // 初始化4支默认队伍（红、蓝、绿、黄）
        initTeams();

        // 初始化等待大厅出生点
        World world = Bukkit.getWorld(worldName);
        if (world != null) {
            this.lobbySpawn = world.getSpawnLocation();
        }
    }

    /**
     * 初始化4支默认队伍，每个队伍容纳 maxPlayers/4 人
     */
    private void initTeams() {
        TeamColor[] colors = {TeamColor.RED, TeamColor.BLUE, TeamColor.GREEN, TeamColor.YELLOW};
        int teamSize = Math.max(1, maxPlayers / colors.length);
        for (TeamColor color : colors) {
            teams.add(new GameTeam(color, teamSize));
        }
    }

    // ==================== 玩家管理 ====================

    /**
     * 玩家加入房间
     * 返回是否成功加入
     */
    public boolean join(Player player) {
        UUID uuid = player.getUniqueId();

        // 检查是否已在房间中
        if (players.containsKey(uuid)) {
            player.sendMessage(MessageUtil.color("&c你已经在该房间中了！"));
            return false;
        }

        // 检查房间是否已满
        if (players.size() >= maxPlayers) {
            player.sendMessage(MessageUtil.color("&c该房间已满员！"));
            return false;
        }

        // 检查房间状态是否允许加入
        if (!canJoin()) {
            player.sendMessage(MessageUtil.color("&c该房间已开始游戏，无法加入！"));
            return false;
        }

        // 创建玩家数据并加入
        GamePlayer gamePlayer = new GamePlayer(player);
        players.put(uuid, gamePlayer);

        // 传送玩家到等待大厅
        teleportToLobby(player);

        // 设置玩家状态
        player.setGameMode(GameMode.ADVENTURE);
        player.setHealth(20);
        player.setFoodLevel(20);
        player.getInventory().clear();

        // 广播加入消息
        broadcast("&a[&e+&a] &f" + player.getName() + " &7加入了游戏 (&e" + players.size() + "/" + maxPlayers + "&7)");

        // 状态转换逻辑
        handleStateChange();

        return true;
    }

    /**
     * 玩家离开房间
     */
    public void leave(Player player) {
        UUID uuid = player.getUniqueId();
        GamePlayer gamePlayer = players.remove(uuid);
        if (gamePlayer == null) return;

        // 如果玩家属于某个队伍，从队伍中移除
        if (gamePlayer.getTeam() != null) {
            gamePlayer.getTeam().removeMember(gamePlayer);
        }

        broadcast("&c[&e-&c] &f" + player.getName() + " &7离开了游戏 (&e" + players.size() + "/" + maxPlayers + "&7)");

        // 检查游戏是否还能继续
        if (status == RoomStatus.PLAYING) {
            checkWinCondition();
        }

        // 状态转换逻辑
        handleStateChange();
    }

    /**
     * 判断玩家是否在该房间中
     */
    public boolean isInRoom(Player player) {
        return players.containsKey(player.getUniqueId());
    }

    /**
     * 获取玩家的 GamePlayer 数据
     */
    public GamePlayer getGamePlayer(Player player) {
        return players.get(player.getUniqueId());
    }

    // ==================== 状态控制 ====================

    /**
     * 处理状态转换的核心方法
     * 根据当前玩家数量和状态决定下一步动作
     */
    private void handleStateChange() {
        int playerCount = players.size();

        switch (status) {
            case IDLE:
            case WAITING:
                if (playerCount >= minPlayers) {
                    // 人数达到最低要求，开始倒计时
                    startCountdown();
                } else {
                    status = RoomStatus.WAITING;
                    broadcast("&7等待更多玩家加入... (&e" + playerCount + "/" + minPlayers + "&7)");
                }
                break;

            case COUNTDOWN:
                if (playerCount < minPlayers) {
                    // 人数不足，取消倒计时
                    cancelCountdown();
                    status = RoomStatus.WAITING;
                    broadcast("&c倒计时取消！玩家数量不足。");
                }
                break;

            case PLAYING:
                // 游戏中人数变化由 checkWinCondition 处理
                break;

            default:
                break;
        }
    }

    /**
     * 开始倒计时
     */
    private void startCountdown() {
        if (countdownTask != null) {
            countdownTask.cancel();
        }

        status = RoomStatus.COUNTDOWN;
        countdownRemaining = waitTime;

        broadcast("&a人数已满，游戏将在 &e" + waitTime + " &a秒后开始！");

        countdownTask = new BukkitRunnable() {
            @Override
            public void run() {
                if (countdownRemaining <= 0) {
                    cancel();
                    startGame();
                    return;
                }

                // 每5秒和最后3秒广播倒计时
                if (countdownRemaining <= 3 || countdownRemaining % 5 == 0) {
                    broadcast("&e游戏将在 &c" + countdownRemaining + " &e秒后开始！");
                }

                // TODO: 可以在这里播放音效
                // for (Player p : getOnlinePlayers()) { p.playSound(...); }

                countdownRemaining--;
            }
        }.runTaskTimer(plugin, 0L, 20L); // 每秒执行一次
    }

    /**
     * 取消倒计时
     */
    private void cancelCountdown() {
        if (countdownTask != null) {
            countdownTask.cancel();
            countdownTask = null;
        }
    }

    /**
     * 正式开始游戏
     */
    private void startGame() {
        status = RoomStatus.PLAYING;
        gameTimeRemaining = gameTime;

        // 1. 分配队伍
        assignTeams();

        // 2. 初始化队伍基地（生成床、商店NPC等）
        for (GameTeam team : teams) {
            if (team.isActive()) {
                team.spawnBase();
            }
        }

        // 3. 传送玩家到各自队伍出生点
        for (GamePlayer gp : players.values()) {
            Player player = gp.getPlayer();
            if (player != null && gp.getTeam() != null) {
                player.setGameMode(GameMode.SURVIVAL);
                gp.getTeam().teleportToSpawn(gp);
                gp.setAlive(true);
            }
        }

        broadcast("&a&l游戏开始！保护你的床，摧毁敌人的床！");

        // 4. 启动游戏主循环
        gameTask = new BukkitRunnable() {
            @Override
            public void run() {
                if (gameTimeRemaining <= 0) {
                    // 时间到，强制结束
                    endGame(null);
                    return;
                }

                // 每秒更新的游戏逻辑
                onGameTick();

                gameTimeRemaining--;
            }
        }.runTaskTimer(plugin, 0L, 20L);
    }

    /**
     * 游戏主循环 - 每秒调用
     * 处理：资源生成、事件触发、时间提示等
     */
    private void onGameTick() {
        // TODO: 实现资源生成器逻辑
        // 例如：每过一段时间在资源点生成铁锭、金锭、钻石等

        // TODO: 床破坏后的毒圈/边界收缩

        // 时间提示
        if (gameTimeRemaining == 600) {
            broadcast("&e游戏剩余时间：10分钟");
        } else if (gameTimeRemaining == 300) {
            broadcast("&e游戏剩余时间：5分钟");
        } else if (gameTimeRemaining == 60) {
            broadcast("&c游戏剩余时间：1分钟");
        }
    }

    /**
     * 分配玩家到队伍
     * 策略：尽量平均分配
     */
    private void assignTeams() {
        List<GamePlayer> unassigned = new ArrayList<>(players.values());
        Collections.shuffle(unassigned); // 随机打乱

        int teamIndex = 0;
        for (GamePlayer gp : unassigned) {
            GameTeam team = teams.get(teamIndex % teams.size());
            if (team.canJoin()) {
                team.addMember(gp);
                gp.setTeam(team);
                Player player = gp.getPlayer();
                if (player != null) {
                    player.sendMessage(MessageUtil.color("&a你已被分配到 &r" + team.getColor().getDisplayName() + " &a队伍！"));
                }
            }
            teamIndex++;
        }
    }

    /**
     * 检查胜利条件
     */
    public void checkWinCondition() {
        // 统计仍有床或仍有存活玩家的队伍
        List<GameTeam> aliveTeams = new ArrayList<>();
        for (GameTeam team : teams) {
            if (team.isActive() && (team.hasBed() || team.hasAliveMembers())) {
                aliveTeams.add(team);
            }
        }

        // 只剩一支队伍存活，游戏结束
        if (aliveTeams.size() == 1) {
            endGame(aliveTeams.get(0));
        } else if (aliveTeams.isEmpty()) {
            endGame(null); // 平局
        }
    }

    /**
     * 结束游戏
     * @param winner 获胜队伍，null 表示平局
     */
    public void endGame(GameTeam winner) {
        status = RoomStatus.ENDING;

        // 取消游戏主循环
        if (gameTask != null) {
            gameTask.cancel();
            gameTask = null;
        }

        // 广播结果
        if (winner != null) {
            broadcast("&a&l游戏结束！&r" + winner.getColor().getDisplayName() + " &a&l队伍获胜！");
        } else {
            broadcast("&7&l游戏结束！平局！");
        }

        // TODO: 结算奖励、统计面板、烟花效果等

        // 延迟后重置房间
        Bukkit.getScheduler().runTaskLater(plugin, this::reset, 200L); // 10秒后重置
    }

    /**
     * 强制停止房间（用于服务器关闭等）
     */
    public void forceStop(String reason) {
        if (countdownTask != null) {
            countdownTask.cancel();
        }
        if (gameTask != null) {
            gameTask.cancel();
        }

        broadcast("&c游戏被强制终止：" + reason);

        // 将所有玩家传送回大厅/主世界
        for (GamePlayer gp : new ArrayList<>(players.values())) {
            Player player = gp.getPlayer();
            if (player != null) {
                // TODO: 传送回大厅世界
                player.setGameMode(GameMode.SURVIVAL);
                player.getInventory().clear();
            }
        }
        players.clear();
    }

    /**
     * 重置房间，准备下一局
     */
    public void reset() {
        status = RoomStatus.RESETTING;

        // 清理玩家数据
        for (GamePlayer gp : new ArrayList<>(players.values())) {
            Player player = gp.getPlayer();
            if (player != null) {
                player.getInventory().clear();
                player.setGameMode(GameMode.ADVENTURE);
                teleportToLobby(player);
            }
            if (gp.getTeam() != null) {
                gp.getTeam().removeMember(gp);
            }
        }

        // 重置队伍状态
        for (GameTeam team : teams) {
            team.reset();
        }

        players.clear();
        plugin.getWorldManagerCore().autoRestoreGameMap(worldName);

        status = RoomStatus.WAITING;
        broadcast("&a房间已重置，等待新玩家加入...");

        // 如果还有玩家在，检查是否开始新一局
        handleStateChange();
    }

    // ==================== 工具方法 ====================

    /**
     * 广播消息给房间内所有玩家
     */
    public void broadcast(String message) {
        String colored = MessageUtil.color(message);
        for (GamePlayer gp : players.values()) {
            Player player = gp.getPlayer();
            if (player != null && player.isOnline()) {
                player.sendMessage(colored);
            }
        }
    }

    /**
     * 传送玩家到等待大厅
     */
    private void teleportToLobby(Player player) {
        if (lobbySpawn != null) {
            player.teleport(lobbySpawn);
        }
    }

    /**
     * 获取房间内在线的 Bukkit Player 列表
     */
    public List<Player> getOnlinePlayers() {
        List<Player> list = new ArrayList<>();
        for (GamePlayer gp : players.values()) {
            Player p = gp.getPlayer();
            if (p != null && p.isOnline()) {
                list.add(p);
            }
        }
        return list;
    }

    /**
     * 判断房间是否可以加入
     */
    public boolean canJoin() {
        return status == RoomStatus.IDLE || status == RoomStatus.WAITING || status == RoomStatus.COUNTDOWN;
    }

    // ==================== Getter ====================

    public String getRoomId() { return roomId; }
    public String getWorldName() { return worldName; }
    public RoomStatus getStatus() { return status; }
    public int getPlayerCount() { return players.size(); }
    public int getMaxPlayers() { return maxPlayers; }
    public int getMinPlayers() { return minPlayers; }
    public List<GameTeam> getTeams() { return teams; }
    public Location getLobbySpawn() { return lobbySpawn; }
    public void setLobbySpawn(Location lobbySpawn) { this.lobbySpawn = lobbySpawn; }

    // 分数板/显示用getter
    public int getCountdownRemaining() { return countdownRemaining; }
    public int getGameTimeRemaining() { return gameTimeRemaining; }
    public int getWaitTime() { return waitTime; }
    public int getGameTime() { return gameTime; }

    /**
     * 判断房间的世界是否已加载
     */
    public boolean isLoaded() {
        return Bukkit.getWorld(worldName) != null;
    }
}
