package cn.cyanbukkit.customer.game.team;

import cn.cyanbukkit.customer.game.player.GamePlayer;
import cn.cyanbukkit.customer.utils.MessageUtil;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * GameTeam - 游戏队伍
 * 管理队伍成员、床的状态、出生点与基地
 */
public class GameTeam {

    private final TeamColor color;          // 队伍颜色
    private final int maxMembers;           // 最大成员数

    private final List<GamePlayer> members = new ArrayList<>();  // 队伍成员

    // 基地相关
    private Location spawnLocation;         // 队伍出生点/复活点
    private Location bedLocation;           // 床的位置
    private Location bedLocation2;          // 床的另一端位置（床占两个方块）
    private boolean bedAlive = true;        // 床是否完好

    // 游戏数据
    private boolean active = false;         // 本局是否激活（有人加入）

    public GameTeam(TeamColor color, int maxMembers) {
        this.color = color;
        this.maxMembers = maxMembers;
    }

    /**
     * 添加成员到队伍
     */
    public void addMember(GamePlayer player) {
        if (!members.contains(player)) {
            members.add(player);
            active = true;
        }
    }

    /**
     * 从队伍移除成员
     */
    public void removeMember(GamePlayer player) {
        members.remove(player);
    }

    /**
     * 判断队伍是否已满
     */
    public boolean isFull() {
        return members.size() >= maxMembers;
    }

    /**
     * 判断是否可以加入
     */
    public boolean canJoin() {
        return !isFull();
    }

    /**
     * 破坏队伍的床
     * 返回是否成功破坏（床已经没了返回 false）
     */
    public boolean destroyBed() {
        if (!bedAlive) return false;
        bedAlive = false;

        // 通知队伍成员
        for (GamePlayer gp : members) {
            Player player = gp.getPlayer();
            if (player != null && player.isOnline()) {
                player.sendMessage(MessageUtil.color("&c&l警告！你的床已被破坏！你不会再复活！"));
                // TODO: 播放标题和音效
                // player.sendTitle("&c床已被破坏！", "你不会再复活", 10, 70, 20);
            }
        }
        return true;
    }

    /**
     * 判断队伍是否还有存活成员
     */
    public boolean hasAliveMembers() {
        for (GamePlayer gp : members) {
            if (gp.isAlive()) {
                return true;
            }
        }
        return false;
    }

    /**
     * 生成队伍基地
     * 在出生点周围生成基础建筑（床、箱子、商店NPC位置等）
     */
    public void spawnBase() {
        // TODO: 实现基地生成逻辑
        // 1. 确保床的位置正确放置
        // 2. 放置初始箱子（可能包含基础装备）
        // 3. 生成商店NPC（ villagers 或 armor_stand 配合交互）

        bedAlive = true;
    }

    /**
     * 传送玩家到队伍出生点
     */
    public void teleportToSpawn(GamePlayer player) {
        Player bukkitPlayer = player.getPlayer();
        if (bukkitPlayer != null && spawnLocation != null) {
            bukkitPlayer.teleport(spawnLocation);
        }
    }

    /**
     * 重置队伍状态（每局结束调用）
     */
    public void reset() {
        members.clear();
        bedAlive = true;
        active = false;
    }

    // ==================== Getter & Setter ====================

    public TeamColor getColor() { return color; }
    public int getMaxMembers() { return maxMembers; }
    public List<GamePlayer> getMembers() { return members; }
    public boolean hasBed() { return bedAlive; }
    public int getAliveMemberCount() {
        int count = 0;
        for (GamePlayer gp : members) {
            if (gp.isAlive()) count++;
        }
        return count;
    }
    public boolean isActive() { return active; }

    public Location getSpawnLocation() { return spawnLocation; }
    public void setSpawnLocation(Location spawnLocation) { this.spawnLocation = spawnLocation; }

    public Location getBedLocation() { return bedLocation; }
    public void setBedLocation(Location bedLocation) { this.bedLocation = bedLocation; }

    public Location getBedLocation2() { return bedLocation2; }
    public void setBedLocation2(Location bedLocation2) { this.bedLocation2 = bedLocation2; }
}
