package cn.cyanbukkit.customer;

import cn.cyanbukkit.customer.command.BedWarsCommand;
import cn.cyanbukkit.customer.config.GameConfig;
import cn.cyanbukkit.customer.game.GameManager;
import cn.cyanbukkit.customer.game.map.MapManager;
import cn.cyanbukkit.customer.game.room.GameRoom;
import cn.cyanbukkit.customer.listener.GamePlayListener;
import cn.cyanbukkit.customer.listener.MapBindingListener;
import cn.cyanbukkit.customer.listener.PlayerConnectionListener;
import cn.cyanbukkit.customer.listener.WorldListener;
import cn.cyanbukkit.customer.scoreboard.BossbarManager;
import cn.cyanbukkit.customer.scoreboard.ScoreboardManager;
import cn.cyanbukkit.customer.worldmanager.WorldManagerCore;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * CustomersBedWars - 起床战争主类
 * 负责插件生命周期管理与全局初始化
 */
public final class CustomersBedWars extends JavaPlugin {

    // 单例实例，方便全局访问
    private static CustomersBedWars instance;

    // 游戏管理器，负责管理所有游戏房间
    private GameManager gameManager;

    // 游戏配置
    private GameConfig gameConfig;

    // 世界管理核心（多功能世界管理：加载/卸载/备份/恢复）
    private WorldManagerCore worldManagerCore;

    // 计分板管理器
    private ScoreboardManager scoreboardManager;

    // Boss条管理器
    private BossbarManager bossbarManager;

    // 地图管理器
    private MapManager mapManager;


    @Override
    public void onLoad() {

    }


    @Override
    public void onEnable() {
        instance = this;

        // 1. 保存默认配置（将 resources/config.yml 复制到插件目录）
        saveDefaultConfig();

        // 2. 加载游戏配置
        this.gameConfig = new GameConfig(this);
        this.gameConfig.load();

        // 3. 初始化世界管理核心
        this.worldManagerCore = new WorldManagerCore(this);
        // 自动从备份恢复世界（不自动加载，等Multiverse-Core加载后再加载）
        this.worldManagerCore.autoLoadAll();

        // 4. 初始化游戏管理器（不立即加载房间，等世界加载完成后再加载）
        this.gameManager = new GameManager(this);

        // 5. 初始化计分板和Boss条管理器
        this.scoreboardManager = new ScoreboardManager(this);
        this.bossbarManager = new BossbarManager(this);

        // 6. 初始化地图管理器（加载地图配置和绑图菜单）
        this.mapManager = new MapManager(this);
        this.mapManager.loadMaps();

        // 7. 注册事件监听器
        registerListeners();

        // 8. 启动计分板/Boss条更新任务（每2秒更新一次）
        startDisplayTasks();

        // 8. 注册指令
        BedWarsCommand commandExecutor = new BedWarsCommand(this);
        getCommand("bedwars").setExecutor(commandExecutor);
        getCommand("bedwars").setTabCompleter(commandExecutor);
        // 简写指令别名
        if (getCommand("bw") != null) {
            getCommand("bw").setExecutor(commandExecutor);
            getCommand("bw").setTabCompleter(commandExecutor);
        }

        getLogger().info("CustomersBedWars 起床战争插件已加载！");
        getLogger().info("已加载 " + gameManager.getRooms().size() + " 个游戏房间");
    }

    @Override
    public void onDisable() {
        // 关闭所有正在进行的游戏房间
        if (gameManager != null) {
            for (GameRoom room : gameManager.getRooms().values()) {
                room.forceStop("服务器关闭");
            }
        }

        // 清除所有计分板和Boss条
        if (scoreboardManager != null) {
            for (Player player : Bukkit.getOnlinePlayers()) {
                scoreboardManager.clearScoreboard(player);
            }
        }
        if (bossbarManager != null) {
            bossbarManager.clearAll();
        }

        getLogger().info("CustomersBedWars 起床战争插件已卸载！");
    }

    /**
     * 启动计分板/Boss条定时更新任务
     */
    private void startDisplayTasks() {
        Bukkit.getScheduler().runTaskTimer(this, () -> {
            for (Player player : Bukkit.getOnlinePlayers()) {
                scoreboardManager.updateScoreboard(player);
                bossbarManager.updateBossbar(player);
            }
        }, 20L, 40L); // 每2秒更新一次 (40 ticks)
    }

    /**
     * 注册所有 Bukkit 事件监听器
     */
    private void registerListeners() {
        PluginManager pm = Bukkit.getPluginManager();
        pm.registerEvents(new PlayerConnectionListener(this), this);
        pm.registerEvents(new GamePlayListener(this), this);
        pm.registerEvents(new WorldListener(this), this);
        pm.registerEvents(new MapBindingListener(this), this);
    }

    // ==================== Getter ====================

    public static CustomersBedWars getInstance() {
        return instance;
    }

    public GameManager getGameManager() {
        return gameManager;
    }

    public GameConfig getGameConfig() {
        return gameConfig;
    }

    public WorldManagerCore getWorldManagerCore() {
        return worldManagerCore;
    }

    public ScoreboardManager getScoreboardManager() {
        return scoreboardManager;
    }

    public BossbarManager getBossbarManager() {
        return bossbarManager;
    }

    public MapManager getMapManager() {
        return mapManager;
    }
}
