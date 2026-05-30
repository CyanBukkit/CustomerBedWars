package cn.cyanbukkit.customer.listener;

import cn.cyanbukkit.customer.CustomersBedWars;
import cn.cyanbukkit.customer.game.map.MapBindingMenu;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;

/**
 * MapBindingListener - 绑图菜单事件监听
 */
public class MapBindingListener implements Listener {

    private final CustomersBedWars plugin;

    public MapBindingListener(CustomersBedWars plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;

        String title = event.getView().getTitle();

        // 检查是否是绑图菜单
        if (title.contains("绑图") || title.contains("岛屿") || title.contains("资源点")
            || title.contains("选择地图") || title.contains("队伍")) {
            event.setCancelled(true);
            event.setResult(org.bukkit.event.Event.Result.DENY);

            if (event.getCurrentItem() == null) return;

            MapBindingMenu menu = plugin.getMapManager().getMenu();
            boolean isRightClick = event.isRightClick();
            boolean isShiftClick = event.isShiftClick();

            menu.handleClick(player, event.getSlot(), isRightClick, isShiftClick);

            // 重新设置物品到当前格子，防止物品被拿走后菜单错乱
            menu.refreshSlot(player, event.getSlot());
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInventoryDrag(InventoryDragEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;

        String title = event.getView().getTitle();
        if (title.contains("绑图") || title.contains("岛屿") || title.contains("资源点")
            || title.contains("选择地图") || title.contains("队伍")) {
            event.setCancelled(true);
            event.setResult(org.bukkit.event.Event.Result.DENY);
        }
    }

    @EventHandler(priority = EventPriority.NORMAL)
    public void onInventoryClose(InventoryCloseEvent event) {
        String title = event.getView().getTitle();
        if (title.contains("绑图") || title.contains("岛屿") || title.contains("资源点")
            || title.contains("选择地图") || title.contains("队伍")) {
            // 不清理菜单会话：绑图需要玩家关闭菜单后移动位置，再重新打开继续编辑。
            // 菜单重新打开时会覆盖旧会话。
        }
    }
}