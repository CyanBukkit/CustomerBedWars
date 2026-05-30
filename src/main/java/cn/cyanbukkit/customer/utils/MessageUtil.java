package cn.cyanbukkit.customer.utils;

import org.bukkit.ChatColor;

/**
 * MessageUtil - 消息工具类
 * 提供颜色代码转换等常用消息处理方法
 */
public class MessageUtil {

    /**
     * 将 & 颜色代码转换为 Minecraft 颜色
     * 例如 &aHello → §aHello（绿色）
     */
    public static String color(String message) {
        if (message == null) return "";
        return ChatColor.translateAlternateColorCodes('&', message);
    }

    /**
     * 格式化消息，替换占位符
     * 例如 format("Hello {0}, you have {1} coins", "Player", 100)
     */
    public static String format(String template, Object... args) {
        if (template == null) return "";
        String result = template;
        for (int i = 0; i < args.length; i++) {
            result = result.replace("{" + i + "}", String.valueOf(args[i]));
        }
        return color(result);
    }

    /**
     * 构建带标题的分割线消息
     */
    public static String separator(String title) {
        String line = "&7&m----------------------------------------";
        if (title == null || title.isEmpty()) {
            return color(line);
        }
        return color(line + "\n&r " + title + "\n" + line);
    }

    /**
     * 发送中心对齐的消息（在聊天框中居中显示，近似）
     */
    public static String center(String message) {
        // Minecraft 聊天框每行约 80 个字符宽度
        // 这里简单处理，实际需要更复杂的像素宽度计算
        int length = message.replaceAll("&[0-9a-fk-or]", "").length();
        int padding = (80 - length) / 2;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < padding; i++) {
            sb.append(" ");
        }
        return sb + color(message);
    }
}
