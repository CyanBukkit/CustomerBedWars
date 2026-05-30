package cn.cyanbukkit.customer.game.map;

import cn.cyanbukkit.customer.game.team.TeamColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Villager;

/**
 * IslandData - 队伍岛屿数据
 * 绑定队伍的床位、出生点、商店等位置
 */
public class IslandData {

    private final TeamColor color;
    private final String islandId;

    // 队伍出生点
    private Location spawnLocation;

    // 床位置（两个方块，床占两个位置）
    private Location bedLocation1;
    private Location bedLocation2;

    // 主商店NPC位置（一般商店）
    private Location shopLocation;
    private Villager shopVillager;

    // 队伍商店NPC位置（只允许本队购买）
    private Location teamShopLocation;
    private Villager teamShopVillager;

    // 床的完整方块状态（用于检测破坏）
    private Material bedMaterial;

    public IslandData(TeamColor color) {
        this.color = color;
        this.islandId = color.name().toLowerCase();
    }

    // ==================== Getters ====================

    public TeamColor getColor() { return color; }
    public String getIslandId() { return islandId; }
    public Location getSpawnLocation() { return spawnLocation; }
    public Location getBedLocation1() { return bedLocation1; }
    public Location getBedLocation2() { return bedLocation2; }
    public Location getShopLocation() { return shopLocation; }
    public Villager getShopVillager() { return shopVillager; }
    public Location getTeamShopLocation() { return teamShopLocation; }
    public Villager getTeamShopVillager() { return teamShopVillager; }
    public Material getBedMaterial() { return bedMaterial; }

    public void setSpawnLocation(Location spawnLocation) {
        this.spawnLocation = spawnLocation.clone();
    }

    public void setBedLocation(Location bed1, Location bed2) {
        this.bedLocation1 = bed1.clone();
        this.bedLocation2 = bed2.clone();
    }

    public void setShopLocation(Location shopLocation) {
        this.shopLocation = shopLocation.clone();
    }

    public void setTeamShopLocation(Location teamShopLocation) {
        this.teamShopLocation = teamShopLocation.clone();
    }

    /**
     * 验证岛屿数据是否完整
     */
    public boolean isValid() {
        return spawnLocation != null && bedLocation1 != null && bedLocation2 != null;
    }

    /**
     * 获取床的任一位置（用于检测）
     */
    public Location getBedCenter() {
        return bedLocation1 != null ? bedLocation1.clone() : null;
    }

    /**
     * 判断坐标是否在床范围内
     */
    public boolean isInBedArea(Location loc) {
        if (bedLocation1 == null || bedLocation2 == null || loc == null) return false;
        int minX = Math.min(bedLocation1.getBlockX(), bedLocation2.getBlockX());
        int maxX = Math.max(bedLocation1.getBlockX(), bedLocation2.getBlockX());
        int minZ = Math.min(bedLocation1.getBlockZ(), bedLocation2.getBlockZ());
        int maxZ = Math.max(bedLocation1.getBlockZ(), bedLocation2.getBlockZ());

        return loc.getBlockX() >= minX && loc.getBlockX() <= maxX
            && loc.getBlockZ() >= minZ && loc.getBlockZ() <= maxZ
            && loc.getBlockY() == bedLocation1.getBlockY();
    }
}