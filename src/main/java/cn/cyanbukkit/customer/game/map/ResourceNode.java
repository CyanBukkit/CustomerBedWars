package cn.cyanbukkit.customer.game.map;

import org.bukkit.Location;

import java.util.*;

/**
 * ResourceNode - 资源节点
 * 自适应检测玩家是否在区域内，动态分配资源
 *
 * 支持两种模式：
 * 1. 单点模式 - 固定位置，玩家靠近即可采集
 * 2. 区域模式 - 检测区域内玩家数量，区域内玩家越多资源越分散
 */
public class ResourceNode {

    // 资源类型
    public enum ResourceType {
        IRON,       // 铁锭
        GOLD,       // 金锭
        DIAMOND,    // 钻石
        EMERALD,    // 绿宝石
    }

    private final String nodeId;
    private final ResourceType resourceType;
    private final Location center;
    private final double range;
    private final int interval;
    private final int minAmount;
    private final int maxAmount;
    private boolean active = false;
    private final List<String> playersInRange;
    private final Map<String, Integer> lastDistribution;

    public ResourceNode(String nodeId, ResourceType resourceType, Location center,
                        double range, int interval, int minAmount, int maxAmount) {
        this.nodeId = nodeId;
        this.resourceType = resourceType;
        this.center = center.clone();
        this.range = range;
        this.interval = interval;
        this.minAmount = minAmount;
        this.maxAmount = maxAmount;
        this.playersInRange = new ArrayList<>();
        this.lastDistribution = new HashMap<>();
        this.active = false;
    }

    // ==================== Getters ====================

    public String getNodeId() { return nodeId; }
    public ResourceType getResourceType() { return resourceType; }
    public Location getCenter() { return center.clone(); }
    public double getRange() { return range; }
    public int getInterval() { return interval; }
    public int getMinAmount() { return minAmount; }
    public int getMaxAmount() { return maxAmount; }
    public boolean isActive() { return active; }

    /**
     * 检测玩家是否在资源区域内
     */
    public boolean isPlayerInRange(Location playerLoc) {
        if (range <= 0) {
            // 单点模式 - 检测是否在中心点附近5格内
            return playerLoc.distance(center) <= 5;
        }
        // 区域模式 - 检测是否在圆形区域内
        return playerLoc.distance(center) <= range;
    }

    /**
     * 更新区域内的玩家列表
     */
    public void updatePlayersInRange(java.util.Collection<String> playerUUIDs) {
        playersInRange.clear();
        playersInRange.addAll(playerUUIDs);
        active = !playersInRange.isEmpty();
    }

    /**
     * 计算自适应资源分配
     * 区域内玩家越多，每个人获得的资源越少
     */
    public Map<String, Integer> calculateDistribution() {
        lastDistribution.clear();

        if (!active || playersInRange.isEmpty()) {
            return lastDistribution;
        }

        int playerCount = playersInRange.size();
        int totalAmount;

        // 自适应算法：玩家越多，总量略有增加但人均减少
        // 基础量 + (玩家数-1) * 增量，但有上限
        if (resourceType == ResourceType.DIAMOND || resourceType == ResourceType.EMERALD) {
            // 稀有资源：玩家越多总量增加越多（鼓励争抢）
            totalAmount = Math.min(maxAmount, minAmount + (playerCount - 1) * 2);
        } else {
            // 普通资源：玩家越多总量略有增加
            totalAmount = Math.min(maxAmount, minAmount + playerCount);
        }

        // 平分给所有在区域内的玩家
        int baseAmount = totalAmount / playerCount;
        int remainder = totalAmount % playerCount;

        int index = 0;
        for (String uuid : playersInRange) {
            int amount = baseAmount + (index < remainder ? 1 : 0);
            lastDistribution.put(uuid, amount);
            index++;
        }

        return lastDistribution;
    }

    /**
     * 获取某玩家的资源份额
     */
    public int getPlayerShare(String playerUUID) {
        return lastDistribution.getOrDefault(playerUUID, 0);
    }
}