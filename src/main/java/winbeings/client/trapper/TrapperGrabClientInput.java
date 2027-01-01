package winbeings.client.trapper;

import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.network.PacketDistributor;

import winbeings.network.TrapperStrugglePayload;

/**
 * 客户端挣扎输入：被抱起时检测 WASD 按键按下边沿并发送给服务端。
 * 按键索引：0 前(W) / 1 右(D) / 2 后(S) / 3 左(A)。
 */
public final class TrapperGrabClientInput {
    private static final boolean[] WAS_DOWN = new boolean[4];

    private TrapperGrabClientInput() {
    }

    public static void reset() {
        for (int i = 0; i < WAS_DOWN.length; i++) {
            WAS_DOWN[i] = false;
        }
    }

    public static void tick(Minecraft minecraft) {
        if (!TrapperGrabClientState.isActive()) {
            reset();
            return;
        }
        if (minecraft.player == null || minecraft.options == null) {
            return;
        }
        boolean[] down = new boolean[] {
                minecraft.options.keyUp.isDown(),
                minecraft.options.keyRight.isDown(),
                minecraft.options.keyDown.isDown(),
                minecraft.options.keyLeft.isDown()
        };
        for (int i = 0; i < down.length; i++) {
            if (down[i] && !WAS_DOWN[i]) {
                PacketDistributor.sendToServer(new TrapperStrugglePayload(i));
            }
            WAS_DOWN[i] = down[i];
        }
    }
}
