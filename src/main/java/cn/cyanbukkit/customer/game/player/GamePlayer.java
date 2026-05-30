package cn.cyanbukkit.customer.game.player;

import cn.cyanbukkit.customer.game.team.GameTeam;
import org.bukkit.entity.Player;

import java.util.UUID;

/**
 * GamePlayer - 玩家游戏数据
 * 封装玩家在游戏中的状态，与 Bukkit Player 分离便于数据管理
 */
public class GamePlayer {

    private final UUID uuid;
    private final String name;
    private transient Player player;  // 运行时引用，不参与持久化

    // 所属队伍
    private GameTeam team;

    // 玩家状态
    private boolean alive = true;           // 是否存活
    private boolean bedDestroyed = false;   // 床是否被破坏
    private int kills = 0;                  // 击杀数
    private int finalKills = 0;             // 最终击杀数（床被破坏后击杀）
    private int bedsDestroyed = 0;          // 破坏的床数
    private int deaths = 0;                 // 死亡次数

    // 资源统计
    private int ironCollected = 0;
    private int goldCollected = 0;
    private int diamondCollected = 0;
    private int emeraldCollected = 0;

    public GamePlayer(Player player) {
        this.uuid = player.getUniqueId();
        this.name = player.getName();
        this.player = player;
    }

    /**
     * 获取 Bukkit Player 实例
     * 注意：玩家离线时可能返回 null
     */
    public Player getPlayer() {
        if (player == null || !player.isOnline()) {
            player = org.bukkit.Bukkit.getPlayer(uuid);
        }
        return player;
    }

    /**
     * 判断玩家是否可以复活
     * 如果床还在，死亡后可以复活
     */
    public boolean canRespawn() {
        return team != null && team.hasBed();
    }

    /**
     * 重置玩家数据（每局开始时调用）
     */
    public void reset() {
        this.alive = true;
        this.bedDestroyed = false;
        this.kills = 0;
        this.finalKills = 0;
        this.bedsDestroyed = 0;
        this.deaths = 0;
        this.ironCollected = 0;
        this.goldCollected = 0;
        this.diamondCollected = 0;
        this.emeraldCollected = 0;
        this.team = null;
    }

    // ==================== Getter & Setter ====================

    public UUID getUuid() { return uuid; }
    public String getName() { return name; }

    public GameTeam getTeam() { return team; }
    public void setTeam(GameTeam team) { this.team = team; }

    public boolean isAlive() { return alive; }
    public void setAlive(boolean alive) { this.alive = alive; }

    public boolean isBedDestroyed() { return bedDestroyed; }
    public void setBedDestroyed(boolean bedDestroyed) { this.bedDestroyed = bedDestroyed; }

    public int getKills() { return kills; }
    public void addKill() { this.kills++; }
    public void setKills(int kills) { this.kills = kills; }

    public int getFinalKills() { return finalKills; }
    public void addFinalKill() { this.finalKills++; }

    public int getBedsDestroyed() { return bedsDestroyed; }
    public void addBedDestroyed() { this.bedsDestroyed++; }

    public int getDeaths() { return deaths; }
    public void addDeath() { this.deaths++; }

    public int getIronCollected() { return ironCollected; }
    public void addIron(int amount) { this.ironCollected += amount; }

    public int getGoldCollected() { return goldCollected; }
    public void addGold(int amount) { this.goldCollected += amount; }

    public int getDiamondCollected() { return diamondCollected; }
    public void addDiamond(int amount) { this.diamondCollected += amount; }

    public int getEmeraldCollected() { return emeraldCollected; }
    public void addEmerald(int amount) { this.emeraldCollected += amount; }
}
