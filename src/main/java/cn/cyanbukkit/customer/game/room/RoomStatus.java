package cn.cyanbukkit.customer.game.room;

/**
 * RoomStatus - 房间状态枚举
 * 描述游戏房间当前所处的生命周期阶段
 */
public enum RoomStatus {

    /**
     * 空闲状态：房间刚创建，等待玩家加入
     */
    IDLE,

    /**
     * 等待大厅：已有玩家加入，正在等待更多玩家
     * 人数达到最低要求后开始倒计时
     */
    WAITING,

    /**
     * 倒计时中：人数满足最低要求，正在倒计时等待开始
     */
    COUNTDOWN,

    /**
     * 游戏中：游戏正在进行中
     */
    PLAYING,

    /**
     * 结束中：游戏已分出胜负，正在结算和清理
     */
    ENDING,

    /**
     * 重置中：正在重置地图和清理数据，准备下一局
     */
    RESETTING
}
