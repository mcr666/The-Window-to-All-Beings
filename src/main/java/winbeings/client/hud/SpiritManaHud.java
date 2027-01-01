package winbeings.client.hud;

import com.mojang.blaze3d.systems.RenderSystem;

import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import winbeings.WinBeings;
import winbeings.spirit.SpiritMana;

/**
 * 灵力条 HUD：图标条样式参考 DragonSurvival 的 MagicHUD（9×9 图标、每行 9 格）。
 * 位于饥饿值与氧气值上方（基于原版 rightHeight 定位并向上占位），
 * 按上限百分比填充，每格图标以 1/4 为最小单位（共 36 个四分位）。
 * 灵力数值文本绘制在图标条右侧并垂直居中。
 * 仅在灵力不满时显示；回满后保留 3 秒再消失。
 */
@OnlyIn(Dist.CLIENT)
public final class SpiritManaHud implements LayeredDraw.Layer {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(WinBeings.MODID, "mana_hud");

    private static final ResourceLocation ICON_EMPTY =
            ResourceLocation.fromNamespaceAndPath(WinBeings.MODID, "textures/gui/mana_icons/empty.png");
    private static final ResourceLocation ICON_FULL =
            ResourceLocation.fromNamespaceAndPath(WinBeings.MODID, "textures/gui/mana_icons/full.png");
    private static final int ICON_SIZE = 9;
    private static final int ICON_COUNT = 9;
    private static final int ICON_SPACING = 9;
    private static final int QUARTERS_PER_ICON = 4;
    private static final int ROW_WIDTH = ICON_COUNT * ICON_SPACING;
    private static final long FULL_LINGER_MS = 3000L;
    private static final long FADE_MS = 1000L;
    private static final int TEXT_COLOR = ChatFormatting.AQUA.getColor();

    private static long lastNotFullMs = -1L;

    @Override
    public void render(GuiGraphics guiGraphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.options.hideGui || player.isSpectator()) {
            return;
        }
        float current = SpiritMana.getMana(player);
        float max = SpiritMana.getMaxMana(player);
        if (max <= 0.0F) {
            return;
        }
        long now = Util.getMillis();
        boolean full = current >= max - 0.01F;
        float alpha = 1.0F;
        if (!full) {
            lastNotFullMs = now;
        } else if (lastNotFullMs < 0L || now - lastNotFullMs >= FULL_LINGER_MS) {
            return;
        } else {
            alpha = Math.max(0.0F, Math.min(1.0F,
                    (FULL_LINGER_MS - (now - lastNotFullMs)) / (float) FADE_MS));
            if (alpha <= 0.0F) {
                return;
            }
        }

        int right = guiGraphics.guiWidth() / 2 + 91;
        int rowX = right - ROW_WIDTH;
        int y = guiGraphics.guiHeight() - minecraft.gui.rightHeight;
        minecraft.gui.rightHeight += ICON_SIZE + 1;

        float progress = Math.max(0.0F, Math.min(1.0F, current / max));
        int totalQuarters = Math.min(ICON_COUNT * QUARTERS_PER_ICON,
                (int) Math.floor(progress * ICON_COUNT * QUARTERS_PER_ICON + 1.0E-4F));

        RenderSystem.enableBlend();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, alpha);
        for (int i = 0; i < ICON_COUNT; i++) {
            int iconX = rowX + i * ICON_SPACING;
            guiGraphics.blit(ICON_EMPTY, iconX, y, 0, 0, ICON_SIZE, ICON_SIZE, ICON_SIZE, ICON_SIZE);
            int quarters = Math.max(0, Math.min(QUARTERS_PER_ICON, totalQuarters - i * QUARTERS_PER_ICON));
            if (quarters > 0) {
                int fillWidth = Math.round(ICON_SIZE * quarters / (float) QUARTERS_PER_ICON);
                guiGraphics.enableScissor(iconX, y, iconX + fillWidth, y + ICON_SIZE);
                guiGraphics.blit(ICON_FULL, iconX, y, 0, 0, ICON_SIZE, ICON_SIZE, ICON_SIZE, ICON_SIZE);
                guiGraphics.disableScissor();
            }
        }
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.disableBlend();

        int mana = (int) current;
        int maxMana = (int) max;
        String manaFraction = mana + "/" + maxMana;
        int textX = right + 4;
        int textY = y + (ICON_SIZE - minecraft.font.lineHeight) / 2;
        int textColor = (Math.round(((TEXT_COLOR >>> 24) & 0xFF) * alpha) << 24) | (TEXT_COLOR & 0xFFFFFF);
        guiGraphics.drawString(minecraft.font, manaFraction, textX, textY, textColor, true);
    }
}
