package cn.cyanbukkit.customer.listener;

import cn.cyanbukkit.customer.CustomersBedWars;
import cn.cyanbukkit.customer.game.GameManager;
import cn.cyanbukkit.customer.game.room.GameRoom;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

/**
 * PlayerConnectionListener - 玩家连接监听
 * 处理玩家加入/离开服务器时的房间分配与清理
 */
public class PlayerConnectionListener implements Listener {

    private final CustomersBedWars plugin;

    public PlayerConnectionListener(CustomersBedWars plugin) {
        this.plugin = plugin;
    }

    /**
     * 玩家加入服务器
     * 策略：如果玩家所在世界对应某个游戏房间，自动加入该房间
     * 否则可以传送至大厅或自动匹配到可用房间
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();

        // 只有首次加入服务器时自动加入房间（不是因为传送而来）
        // 使用 hasPlayedBefore 判断，避免世界传送时误触发
        if (!player.hasPlayedBefore()) {
            GameManager manager = plugin.getGameManager();
            String worldName = player.getWorld().getName();
            GameRoom room = manager.findRoomByWorld(worldName);
            if (room != null) {
                room.join(player);
            }
        }
    }

    /**
     * 玩家离开服务器
     * 从所在房间中移除该玩家
     */
    @EventHandler(priority = EventPriority.NORMAL)
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();

        // 遍历所有房间，查找玩家所在的房间并移除
        for (GameRoom room : plugin.getGameManager().getRooms().values()) {
            if (room.isInRoom(player)) {
                room.leave(player);
                break;
            }
        }
    }
}
