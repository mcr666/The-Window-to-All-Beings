package winbeings.client.hud;

import com.mojang.blaze3d.systems.RenderSystem;

import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import winbeings.WinBeings;
import winbeings.mind.MindData;
import winbeings.mind.MindLevel;
import winbeings.mind.MindService;
import winbeings.race.RaceService;

/**
 * 智力变动提示 HUD：智力变化后显示 5 秒当前阶段与阶段内进度。
 * 位于屏幕左下角（不挤占饥饿条），用 mind_icons.png 绘制一排 10 个图标：
 * 贴图从左至右依次为空、满、半满；进度按 1/20 向上取整为半格单位（满=2/20，半满=1/20）。
 */
@OnlyIn(Dist.CLIENT)
public final class MindChangeHud implements LayeredDraw.Layer {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(WinBeings.MODID, "mind_change_hud");

    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(WinBeings.MODID, "textures/gui/mind_icons.png");
    private static final long DURATION_MS = 5000L;
    private static final long FADE_MS = 1000L;
    private static final int MARGIN = 6;
    private static final int ICON_COUNT = 10;
    private static final int ICON_WIDTH = 9;
    private static final int ICON_HEIGHT = 10;
    private static final int ICON_SPACING = 9;
    private static final int TEXTURE_WIDTH = 27;
    private static final int TEXTURE_HEIGHT = 10;
    private static final int ICON_EMPTY_U = 0;
    private static final int ICON_FULL_U = 9;
    private static final int ICON_HALF_U = 18;
    /** 每满格图标对应的进度单位（2/20）；进度按 1/20 向上取整，奇数单位时补一个半满图标。 */
    private static final int UNITS_PER_ICON = 2;
    private static final int TOTAL_UNITS = ICON_COUNT * UNITS_PER_ICON;
    private static final int TEXT_COLOR = 0xFFFFFFFF;

    private static volatile long triggerTime = -1L;

    public static void trigger() {
        triggerTime = Util.getMillis();
    }

    @Override
    public void render(GuiGraphics guiGraphics, DeltaTracker deltaTracker) {
        if (triggerTime < 0L) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.options.hideGui || player.isSpectator()) {
            return;
        }
        long elapsed = Util.getMillis() - triggerTime;
        if (elapsed < 0L || elapsed >= DURATION_MS) {
            triggerTime = -1L;
            return;
        }
        float alpha = elapsed > DURATION_MS - FADE_MS
                ? (DURATION_MS - elapsed) / (float) FADE_MS
                : 1.0F;

        MindData data = MindService.getData(player);
        MindLevel level = data.level();
        MindLevel next = level.next();
        Component stageName = Component.translatable(level.displayKey(RaceService.isNonHuman(player)));
        Component title = Component.translatable("screen.win_beings.mind_change.title", stageName);
        String progressText;
        if (next == null) {
            progressText = Component.translatable("screen.win_beings.spirit_teller.intelligence.complete").getString();
        } else {
            int current = Math.max(0, data.points() - level.minPoints());
            int required = Math.max(1, next.minPoints() - level.minPoints());
            progressText = (current / MindData.SCALE) + "/" + (required / MindData.SCALE);
        }

        int x = MARGIN;
        int y = guiGraphics.guiHeight() - MARGIN - ICON_HEIGHT;

        guiGraphics.drawString(minecraft.font, title.getString() + " " + progressText,
                x, y - 10, withAlpha(TEXT_COLOR, alpha), false);

        int units = Math.max(0, Math.min(TOTAL_UNITS, (int) Math.ceil(data.progress() * TOTAL_UNITS - 1.0E-4)));
        int fullIcons = units / UNITS_PER_ICON;
        boolean halfIcon = units % UNITS_PER_ICON != 0;

        RenderSystem.enableBlend();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, alpha);
        for (int i = 0; i < ICON_COUNT; i++) {
            int u = ICON_EMPTY_U;
            if (i < fullIcons) {
                u = ICON_FULL_U;
            } else if (i == fullIcons && halfIcon) {
                u = ICON_HALF_U;
            }
            guiGraphics.blit(TEXTURE, x + i * ICON_SPACING, y, u, 0,
                    ICON_WIDTH, ICON_HEIGHT, TEXTURE_WIDTH, TEXTURE_HEIGHT);
        }
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.disableBlend();
    }

    private static int withAlpha(int argb, float alpha) {
        int a = Math.round(((argb >>> 24) & 0xFF) * Math.max(0.0F, Math.min(1.0F, alpha)));
        return (a << 24) | (argb & 0xFFFFFF);
    }

}
