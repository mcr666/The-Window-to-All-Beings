package winbeings.client.hud;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import winbeings.WinBeings;
import winbeings.client.trapper.TrapperGrabClientState;

/**
 * 被流浪猎人抱起时的挣扎界面（参考 Changed 的 GrabOverlay）：
 * 屏幕中央显示需要按下的方向键图标，下方显示挣脱进度条。
 */
public final class TrapperGrabHud implements LayeredDraw.Layer {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(WinBeings.MODID, "trapper_grab_hud");
    private static final ResourceLocation BAR_TEXTURE = ResourceLocation.fromNamespaceAndPath(WinBeings.MODID,
            "textures/gui/grab_progress_bar_player.png");
    private static final ResourceLocation KEY_TEXTURE = ResourceLocation.fromNamespaceAndPath(WinBeings.MODID,
            "textures/gui/grab_escape_keys.png");
    private static final int BAR_WIDTH = 200;
    private static final int BAR_HEIGHT = 32;
    private static final int KEY_SIZE = 32;

    @Override
    public void render(GuiGraphics guiGraphics, DeltaTracker deltaTracker) {
        if (!TrapperGrabClientState.isActive()) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.options.hideGui) {
            return;
        }

        int width = guiGraphics.guiWidth();
        int height = guiGraphics.guiHeight();

        int barX = (width - BAR_WIDTH) / 2;
        int barY = height / 2 + 35;
        guiGraphics.blit(BAR_TEXTURE, barX, barY, 0, 0, BAR_WIDTH, BAR_HEIGHT, BAR_WIDTH, BAR_HEIGHT * 3);
        int filled = (int) (Mth.clamp(TrapperGrabClientState.getStrength(), 0.0F, 1.0F) * BAR_WIDTH);
        if (filled > 0) {
            guiGraphics.blit(BAR_TEXTURE, barX, barY, 0, BAR_HEIGHT, filled, BAR_HEIGHT, BAR_WIDTH, BAR_HEIGHT * 3);
        }

        int key = TrapperGrabClientState.getCurrentKey();
        int u = (key == 1 || key == 2) ? KEY_SIZE : 0;
        int v = (key >= 2) ? KEY_SIZE : 0;
        int keyX = width / 2 - KEY_SIZE / 2;
        int keyY = height / 2 - 5;
        guiGraphics.blit(KEY_TEXTURE, keyX, keyY, u, v, KEY_SIZE, KEY_SIZE, KEY_SIZE * 2, KEY_SIZE * 2);

        Component keyName = switch (key) {
            case 0 -> minecraft.options.keyUp.getTranslatedKeyMessage();
            case 1 -> minecraft.options.keyRight.getTranslatedKeyMessage();
            case 2 -> minecraft.options.keyDown.getTranslatedKeyMessage();
            default -> minecraft.options.keyLeft.getTranslatedKeyMessage();
        };
        String text = keyName.getString();
        int textWidth = minecraft.font.width(text);
        guiGraphics.drawString(minecraft.font, text, keyX + KEY_SIZE / 2 - textWidth / 2, keyY + 12, 0xFFFFFFFF, false);
    }
}
