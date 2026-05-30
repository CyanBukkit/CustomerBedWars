package cn.cyanbukkit.customer.listener;

import cn.cyanbukkit.customer.CustomersBedWars;
import cn.cyanbukkit.customer.game.player.GamePlayer;
import cn.cyanbukkit.customer.game.room.GameRoom;
import cn.cyanbukkit.customer.game.room.RoomStatus;
import cn.cyanbukkit.customer.game.team.GameTeam;
import cn.cyanbukkit.customer.utils.MessageUtil;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.entity.EntitySpawnEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerRespawnEvent;

/**
 * GamePlayListener - 游戏玩法监听
 * 处理起床战争核心玩法：方块破坏/放置、PVP、死亡复活、床破坏等
 */
public class GamePlayListener implements Listener {

    private final CustomersBedWars plugin;

    public GamePlayListener(CustomersBedWars plugin) {
        this.plugin = plugin;
    }

    // ==================== 方块相关 ====================

    /**
     * 玩家放置方块
     * 限制：等待/倒计时阶段禁止放置；只能在自己的世界中放置
     */
    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent event) {
        Player player = event.getPlayer();
        GameRoom room = findPlayerRoom(player);
        if (room == null) return;

        // 非游戏阶段禁止放置方块
        if (room.getStatus() != RoomStatus.PLAYING) {
            event.setCancelled(true);
            player.sendMessage(MessageUtil.color("&c游戏尚未开始，不能放置方块！"));
            return;
        }

        // TODO: 可以记录玩家放置的方块，用于游戏结束后清理
    }

    /**
     * 玩家破坏方块
     * 核心逻辑：床的破坏检测与队伍淘汰
     */
    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        GameRoom room = findPlayerRoom(player);
        if (room == null) return;

        // 非游戏阶段禁止破坏
        if (room.getStatus() != RoomStatus.PLAYING) {
            event.setCancelled(true);
            return;
        }

        Block block = event.getBlock();
        Material type = block.getType();

        // 检测是否破坏了床
        if (isBedMaterial(type)) {
            GamePlayer gamePlayer = room.getGamePlayer(player);
            if (gamePlayer == null) return;

            // 找到自己队伍和床所在队伍
            GameTeam playerTeam = gamePlayer.getTeam();
            GameTeam bedTeam = findTeamByBed(room, block.getLocation());

            if (bedTeam == null) return;

            // 不能破坏自己的床
            if (bedTeam == playerTeam) {
                event.setCancelled(true);
                player.sendMessage(MessageUtil.color("&c你不能破坏自己的床！"));
                return;
            }

            // 破坏敌人的床
            event.setDropItems(false); // 床不掉落物品
            bedTeam.destroyBed();
            gamePlayer.addBedDestroyed();

            // 广播消息
            room.broadcast("&f&l床破坏 &r " + playerTeam.getColor().getDisplayName()
                    + " &f" + player.getName() + " &7破坏了 "
                    + bedTeam.getColor().getDisplayName() + " &7的床！");

            // 检查胜利条件
            room.checkWinCondition();
        }

        // TODO: 可以记录可破坏方块（如玩家放置的方块），保护地图原生方块
    }

    // ==================== 战斗相关 ====================

    /**
     * 实体受到伤害（包含 PVP 和摔落等）
     */
    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onEntityDamage(EntityDamageEvent event) {
        Entity entity = event.getEntity();
        if (!(entity instanceof Player)) return;

        Player player = (Player) entity;
        GameRoom room = findPlayerRoom(player);
        if (room == null) return;

        // 非游戏阶段无敌
        if (room.getStatus() != RoomStatus.PLAYING) {
            event.setCancelled(true);
            return;
        }

        GamePlayer gamePlayer = room.getGamePlayer(player);
        if (gamePlayer == null || !gamePlayer.isAlive()) {
            event.setCancelled(true);
            return;
        }
    }

    /**
     * 实体被其他实体伤害（PVP 检测）
     */
    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onEntityDamageByEntity(EntityDamageByEntityEvent event) {
        Entity damager = event.getDamager();
        Entity victim = event.getEntity();

        if (!(victim instanceof Player)) return;

        Player victimPlayer = (Player) victim;
        GameRoom room = findPlayerRoom(victimPlayer);
        if (room == null) return;

        if (room.getStatus() != RoomStatus.PLAYING) {
            event.setCancelled(true);
            return;
        }

        // 队友伤害检测
        if (damager instanceof Player) {
            Player damagerPlayer = (Player) damager;
            GamePlayer victimGP = room.getGamePlayer(victimPlayer);
            GamePlayer damagerGP = room.getGamePlayer(damagerPlayer);

            if (victimGP != null && damagerGP != null
                    && victimGP.getTeam() == damagerGP.getTeam()) {
                event.setCancelled(true); // 禁止队友伤害
                damagerPlayer.sendMessage(MessageUtil.color("&c你不能攻击队友！"));
            }
        }
    }

    /**
     * 玩家死亡
     */
    @EventHandler(priority = EventPriority.NORMAL)
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player player = event.getEntity();
        GameRoom room = findPlayerRoom(player);
        if (room == null) return;

        GamePlayer gamePlayer = room.getGamePlayer(player);
        if (gamePlayer == null) return;

        gamePlayer.addDeath();

        // 记录击杀者
        Player killer = player.getKiller();
        if (killer != null) {
            GamePlayer killerGP = room.getGamePlayer(killer);
            if (killerGP != null) {
                if (gamePlayer.getTeam() != null && !gamePlayer.getTeam().hasBed()) {
                    killerGP.addFinalKill(); // 床被破坏后的击杀算最终击杀
                } else {
                    killerGP.addKill();
                }
            }
        }

        // 如果床没了，死亡即淘汰
        if (gamePlayer.getTeam() == null || !gamePlayer.getTeam().hasBed()) {
            gamePlayer.setAlive(false);
            room.broadcast(gamePlayer.getTeam().getColor().getChatColor() + player.getName()
                    + " &7被&c淘汰了&7！");
            room.checkWinCondition();
        }

        // TODO: 死亡不掉落（起床战争通常保留物品）
        event.setKeepInventory(true);
        event.getDrops().clear();
    }

    /**
     * 玩家复活
     */
    @EventHandler(priority = EventPriority.NORMAL)
    public void onPlayerRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        GameRoom room = findPlayerRoom(player);
        if (room == null) return;

        GamePlayer gamePlayer = room.getGamePlayer(player);
        if (gamePlayer == null) return;

        GameTeam team = gamePlayer.getTeam();

        // 如果床还在，传送到出生点
        if (team != null && team.hasBed()) {
            event.setRespawnLocation(team.getSpawnLocation());
            gamePlayer.setAlive(true);

            // TODO: 给复活玩家基础装备
            // player.getInventory().addItem(new ItemStack(Material.WOODEN_SWORD));
        } else {
            // 床没了，变成观察者或传送至大厅
            event.setRespawnLocation(room.getLobbySpawn());
            player.setGameMode(org.bukkit.GameMode.SPECTATOR);
            player.sendMessage(MessageUtil.color("&c你已被淘汰！现在以观察者模式观看游戏。"));
        }
    }

    /**
     * 玩家交互（右键点击）
     * 可用于商店NPC交互等
     */
    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onPlayerInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        GameRoom room = findPlayerRoom(player);
        if (room == null) return;

        // 非游戏阶段禁止交互（除了等待大厅允许的）
        if (room.getStatus() != RoomStatus.PLAYING) {
            // TODO: 等待大厅可以交互某些物品（如选队、退出物品）
            return;
        }

        // TODO: 商店NPC交互检测
        // if (event.getClickedBlock() != null && isShopBlock(event.getClickedBlock())) {
        //     openShopGUI(player);
        // }
    }

    // ==================== 辅助方法 ====================

    /**
     * 查找玩家所在的游戏房间
     */
    private GameRoom findPlayerRoom(Player player) {
        for (GameRoom room : plugin.getGameManager().getRooms().values()) {
            if (room.isInRoom(player)) {
                return room;
            }
        }
        return null;
    }

    /**
     * 判断材料是否为床
     */
    private boolean isBedMaterial(Material material) {
        return material.name().endsWith("_BED");
    }

    /**
     * 根据床的位置查找所属队伍
     */
    private GameTeam findTeamByBed(GameRoom room, org.bukkit.Location location) {
        for (GameTeam team : room.getTeams()) {
            if (team.getBedLocation() != null
                    && team.getBedLocation().getBlock().equals(location.getBlock())) {
                return team;
            }
            if (team.getBedLocation2() != null
                    && team.getBedLocation2().getBlock().equals(location.getBlock())) {
                return team;
            }
        }
        return null;
    }
}
