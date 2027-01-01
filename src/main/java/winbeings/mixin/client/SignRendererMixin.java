package winbeings.mixin.client;

import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.SignRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.phys.Vec3;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import winbeings.mind.MindLevel;
import winbeings.mind.MindService;
import winbeings.mind.UnreadableText;

/**
 * 低智力（动物/原始）玩家看到的告示牌文字采用乱码闪烁样式。
 */
@Mixin(SignRenderer.class)
public abstract class SignRendererMixin {
    private static final double OUTLINE_RENDER_DISTANCE = 16.0D * 16.0D;

    @Shadow
    @Final
    private Font font;

    @Shadow
    abstract Vec3 getTextOffset();

    @Shadow
    abstract void translateSignText(PoseStack poseStack, boolean front, Vec3 offset);

    @Inject(
            method = "renderSignText(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/entity/SignText;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;IIIZ)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void winbeings$gibberishSignText(BlockPos pos, SignText text, PoseStack poseStack,
                                             MultiBufferSource bufferSource, int packedLight, int lineHeight,
                                             int maxWidth, boolean front, CallbackInfo ci) {
        Player player = Minecraft.getInstance().player;
        if (player == null || MindService.permits(player, MindLevel.SIMPLE)) {
            return;
        }
        ci.cancel();

        poseStack.pushPose();
        this.translateSignText(poseStack, front, this.getTextOffset());
        int darkColor = SignRenderer.getDarkColor(text);
        int lineOffset = 4 * lineHeight / 2;

        FormattedCharSequence[] lines = new FormattedCharSequence[4];
        for (int i = 0; i < 4; i++) {
            Component original = text.getMessage(i, false);
            if (original.getString().isEmpty()) {
                lines[i] = FormattedCharSequence.EMPTY;
                continue;
            }
            Component gibberish = UnreadableText.gibberish(original);
            List<FormattedCharSequence> split = this.font.split(gibberish, maxWidth);
            lines[i] = split.isEmpty() ? FormattedCharSequence.EMPTY : split.get(0);
        }

        int textColor;
        boolean outline;
        int light;
        if (text.hasGlowingText()) {
            textColor = text.getColor().getTextColor();
            outline = winbeings$isOutlineVisible(pos, textColor);
            light = 15728880;
        } else {
            textColor = darkColor;
            outline = false;
            light = packedLight;
        }

        for (int i = 0; i < 4; i++) {
            FormattedCharSequence sequence = lines[i];
            float x = (float) (-this.font.width(sequence) / 2);
            float y = (float) (i * lineHeight - lineOffset);
            if (outline) {
                this.font.drawInBatch8xOutline(sequence, x, y, textColor, darkColor,
                        poseStack.last().pose(), bufferSource, light);
            } else {
                this.font.drawInBatch(sequence, x, y, textColor, false, poseStack.last().pose(),
                        bufferSource, Font.DisplayMode.POLYGON_OFFSET, 0, light);
            }
        }
        poseStack.popPose();
    }

    private static boolean winbeings$isOutlineVisible(BlockPos pos, int color) {
        if (color == DyeColor.BLACK.getTextColor()) {
            return true;
        }
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player != null && minecraft.options.getCameraType().isFirstPerson() && player.isScoping()) {
            return true;
        }
        Entity camera = minecraft.getCameraEntity();
        return camera != null && camera.distanceToSqr(Vec3.atCenterOf(pos)) < OUTLINE_RENDER_DISTANCE;
    }
}
