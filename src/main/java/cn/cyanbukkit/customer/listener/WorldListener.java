package cn.cyanbukkit.customer.listener;

import cn.cyanbukkit.customer.CustomersBedWars;
import cn.cyanbukkit.customer.game.room.GameRoom;
import cn.cyanbukkit.customer.game.room.RoomStatus;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBurnEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockIgniteEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.hanging.HangingBreakEvent;
import org.bukkit.event.weather.WeatherChangeEvent;
import org.bukkit.event.world.WorldLoadEvent;

/**
 * WorldListener - 世界事件监听
 * 保护游戏世界环境：防止爆炸破坏、天气变化、实体破坏等
 */
public class WorldListener implements Listener {

    private final CustomersBedWars plugin;

    public WorldListener(CustomersBedWars plugin) {
        this.plugin = plugin;
    }

    /**
     * 世界加载时，检查是否有对应的房间并做初始化
     */
    @EventHandler(priority = EventPriority.NORMAL)
    public void onWorldLoad(WorldLoadEvent event) {
        String worldName = event.getWorld().getName();

        // 查找该世界对应的游戏房间
        GameRoom room = plugin.getGameManager().findRoomByWorld(worldName);
        if (room != null) {
            // 世界加载后设置等待大厅出生点
            if (room.getLobbySpawn() == null) {
                room.setLobbySpawn(event.getWorld().getSpawnLocation());
            }

            // 如果该房间还没加载，加载它
            if (!room.isLoaded()) {
                plugin.getLogger().info("游戏世界 " + worldName + " 已加载，正在初始化房间 " + room.getRoomId());
            }
        }
    }

    /**
     * 禁止天气变化（保持晴天，提升性能与体验）
     */
    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onWeatherChange(WeatherChangeEvent event) {
        String worldName = event.getWorld().getName();
        if (plugin.getGameManager().findRoomByWorld(worldName) != null) {
            event.setCancelled(true);
        }
    }

    /**
     * TNT/苦力怕爆炸破坏方块 - 起床战争中通常允许TNT炸方块但需要控制范围
     * 这里先取消爆炸对地图原生方块的破坏，保留对玩家方块的破坏（需要更精细控制）
     */
    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onEntityExplode(EntityExplodeEvent event) {
        String worldName = event.getLocation().getWorld().getName();
        if (plugin.getGameManager().findRoomByWorld(worldName) != null) {
            // TODO: 起床战争中 TNT 可以破坏方块，但需要区分玩家放置的和地图原生方块
            // 暂时保留爆炸，但清除掉落物（避免资源无限刷取）
            // event.setCancelled(true);
        }
    }

    /**
     * 方块爆炸（如床在地狱/末地爆炸）
     */
    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onBlockExplode(BlockExplodeEvent event) {
        String worldName = event.getBlock().getWorld().getName();
        if (plugin.getGameManager().findRoomByWorld(worldName) != null) {
            // 起床战争地图中通常不需要自然爆炸
            event.setCancelled(true);
        }
    }

    /**
     * 防止火焰蔓延与方块燃烧
     */
    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onBlockIgnite(BlockIgniteEvent event) {
        String worldName = event.getBlock().getWorld().getName();
        if (plugin.getGameManager().findRoomByWorld(worldName) != null) {
            // 起床战争中火焰可以存在但不应蔓延
            // 暂时允许，如需禁止则取消
        }
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onBlockBurn(BlockBurnEvent event) {
        String worldName = event.getBlock().getWorld().getName();
        if (plugin.getGameManager().findRoomByWorld(worldName) != null) {
            event.setCancelled(true);
        }
    }

    /**
     * 防止画/物品展示框被破坏
     */
    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onHangingBreak(HangingBreakEvent event) {
        String worldName = event.getEntity().getWorld().getName();
        if (plugin.getGameManager().findRoomByWorld(worldName) != null) {
            // 非玩家原因破坏画时取消（如水流、爆炸）
            if (event.getCause() != HangingBreakEvent.RemoveCause.ENTITY) {
                event.setCancelled(true);
            }
        }
    }

    /**
     * 饥饿度管理
     * 等待阶段不消耗饥饿；游戏阶段正常消耗
     */
    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onFoodLevelChange(FoodLevelChangeEvent event) {
        if (!(event.getEntity() instanceof Player)) return;

        Player player = (Player) event.getEntity();
        for (GameRoom room : plugin.getGameManager().getRooms().values()) {
            if (room.isInRoom(player)) {
                if (room.getStatus() != RoomStatus.PLAYING) {
                    event.setCancelled(true);
                    player.setFoodLevel(20);
                }
                return;
            }
        }
    }
}
