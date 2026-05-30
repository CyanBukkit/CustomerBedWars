package cn.cyanbukkit.customer.game.team;

import org.bukkit.ChatColor;
import org.bukkit.DyeColor;
import org.bukkit.Material;

/**
 * TeamColor - 队伍颜色枚举
 * 定义队伍的颜色、聊天颜色、染料颜色和对应的羊毛/床材料
 */
public enum TeamColor {

    RED("红队", ChatColor.RED, DyeColor.RED, Material.RED_WOOL, Material.RED_BED),
    BLUE("蓝队", ChatColor.BLUE, DyeColor.BLUE, Material.BLUE_WOOL, Material.BLUE_BED),
    GREEN("绿队", ChatColor.GREEN, DyeColor.GREEN, Material.GREEN_WOOL, Material.GREEN_BED),
    YELLOW("黄队", ChatColor.YELLOW, DyeColor.YELLOW, Material.YELLOW_WOOL, Material.YELLOW_BED),
    AQUA("青队", ChatColor.AQUA, DyeColor.CYAN, Material.CYAN_WOOL, Material.CYAN_BED),
    WHITE("白队", ChatColor.WHITE, DyeColor.WHITE, Material.WHITE_WOOL, Material.WHITE_BED),
    PINK("粉队", ChatColor.LIGHT_PURPLE, DyeColor.PINK, Material.PINK_WOOL, Material.PINK_BED),
    GRAY("灰队", ChatColor.GRAY, DyeColor.GRAY, Material.GRAY_WOOL, Material.GRAY_BED);

    private final String displayName;       // 显示名称
    private final ChatColor chatColor;      // 聊天颜色
    private final DyeColor dyeColor;        // 染料颜色（用于染色装备）
    private final Material woolMaterial;    // 对应羊毛材料
    private final Material bedMaterial;     // 对应床材料

    TeamColor(String displayName, ChatColor chatColor, DyeColor dyeColor,
              Material woolMaterial, Material bedMaterial) {
        this.displayName = displayName;
        this.chatColor = chatColor;
        this.dyeColor = dyeColor;
        this.woolMaterial = woolMaterial;
        this.bedMaterial = bedMaterial;
    }

    /**
     * 获取带颜色的显示名称
     */
    public String getDisplayName() {
        return chatColor + displayName;
    }

    public String getName() { return displayName; }
    public ChatColor getChatColor() { return chatColor; }
    public DyeColor getDyeColor() { return dyeColor; }
    public Material getWoolMaterial() { return woolMaterial; }
    public Material getBedMaterial() { return bedMaterial; }
}
