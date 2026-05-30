package cn.cyanbukkit.customer.game;

import cn.cyanbukkit.customer.CustomersBedWars;
import cn.cyanbukkit.customer.game.room.GameRoom;
import org.bukkit.Bukkit;
import org.bukkit.EntityEffect;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;

/**
 * GameManager - 游戏管理器（单例）
 * 负责管理所有游戏房间的创建、销毁与调度
 */
public class GameManager {

    private final CustomersBedWars plugin;

    // 房间ID -> GameRoom 映射表
    // 键通常为世界名，如 "bedwars_1"
    private final Map<String, GameRoom> rooms = new HashMap<>();

    public GameManager(CustomersBedWars plugin) {
        this.plugin = plugin;
    }

    /**
     * 从 config.yml 加载所有游戏房间配置并创建实例
     */
    public void loadRooms() {
        ConfigurationSection roomsSection = plugin.getConfig().getConfigurationSection("rooms");
        if (roomsSection == null) {
            plugin.getLogger().warning("config.yml 中未找到 rooms 配置，使用默认配置创建示例房间");
            createDefaultRoom();
            return;
        }

        for (String roomId : roomsSection.getKeys(false)) {
            ConfigurationSection roomSection = roomsSection.getConfigurationSection(roomId);
            if (roomSection == null) continue;

            String worldName = roomSection.getString("world", roomId);
            int minPlayers = roomSection.getInt("min-players", 2);
            int maxPlayers = roomSection.getInt("max-players", 8);
            int waitTime = roomSection.getInt("wait-time", 30);      // 等待大厅倒计时（秒）
            int gameTime = roomSection.getInt("game-time", 1800);    // 游戏总时长（秒）

            GameRoom room = new GameRoom(plugin, roomId, worldName, minPlayers, maxPlayers, waitTime, gameTime);
            rooms.put(roomId, room);
            plugin.getLogger().info("已加载房间: " + roomId + " [世界: " + worldName + ", 人数: " + minPlayers + "-" + maxPlayers + "]");
        }
    }

    /**
     * 当没有配置时，创建一个默认示例房间
     */
    private void createDefaultRoom() {
        World defaultWorld = Bukkit.getWorlds().get(0);
        String worldName = defaultWorld != null ? defaultWorld.getName() : "world";
        GameRoom defaultRoom = new GameRoom(plugin, "default", worldName, 2, 8, 30, 1800);
        rooms.put("default", defaultRoom);
    }

    /**
     * 根据世界名查找所属游戏房间
     * 玩家加入时通过世界名判断应进入哪个房间
     */
    public GameRoom findRoomByWorld(String worldName) {
        for (GameRoom room : rooms.values()) {
            if (room.getWorldName().equalsIgnoreCase(worldName)) {
                return room;
            }
        }
        return null;
    }

    /**
     * 根据房间ID获取游戏房间
     */
    public GameRoom getRoom(String roomId) {
        return rooms.get(roomId);
    }

    /**
     * 根据玩家查找所属游戏房间
     */
    public GameRoom findRoomByPlayer(Player player) {
        for (GameRoom room : rooms.values()) {
            if (room.isInRoom(player)) {
                return room;
            }
        }
        return null;
    }

    /**
     * 获取所有房间
     */
    public Map<String, GameRoom> getRooms() {
        return rooms;
    }

    /**
     * 寻找一个可加入的房间（等待中且未满员）
     * 用于大厅匹配系统将玩家分配到可用房间
     */
    public GameRoom findAvailableRoom() {
        for (GameRoom room : rooms.values()) {
            if (room.canJoin()) {
                return room;
            }
        }
        return null;
    }
}
