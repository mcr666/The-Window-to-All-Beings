package winbeings.client.firstperson;

/**
 * 第一人称渲染状态（移植自 FirstPersonModel 的 FirstPersonBase / FirstPersonModelCore 状态部分）。
 *
 * <p>区别于原 FPM 的全局开关，这里没有配置界面与热键，恒定启用；渲染玩家自身身体的窗口期由
 * {@link #isRenderingPlayer()} 标记，供模型/图层判断是否隐藏头部、头盔等。
 */
public final class FirstPersonManager {

    /** 正在为第一人称渲染本地玩家身体时为 true */
    private static boolean renderingPlayer;

    public static boolean isEnabled() {
        return true;
    }

    public static boolean isRenderingPlayer() {
        return renderingPlayer;
    }

    public static void setRenderingPlayer(boolean rendering) {
        renderingPlayer = rendering;
    }

    private FirstPersonManager() {
    }
}
