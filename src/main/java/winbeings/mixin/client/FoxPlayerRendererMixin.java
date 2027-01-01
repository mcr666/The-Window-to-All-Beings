package winbeings.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import winbeings.client.fox.FoxBedrockPlayerAnimator;
import winbeings.race.RaceService;

@Mixin(PlayerRenderer.class)
public abstract class FoxPlayerRendererMixin {
    @Inject(method = "setupRotations(Lnet/minecraft/client/player/AbstractClientPlayer;Lcom/mojang/blaze3d/vertex/PoseStack;FFFF)V", at = @At("HEAD"), cancellable = true)
    private void winbeings$replaceVanillaRotations(AbstractClientPlayer player, PoseStack poseStack, float bob, float bodyYaw, float partialTick, float scale, CallbackInfo ci) {
        if (RaceService.isFoxForm(player) && FoxBedrockPlayerAnimator.shouldAnimate(player, player.tickCount + partialTick)) {
            poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - bodyYaw));
            FoxBedrockPlayerAnimator.applyBodyRenderTransform(player, poseStack, player.tickCount + partialTick);
            ci.cancel();
        }
    }

    @Inject(method = "setupRotations(Lnet/minecraft/client/player/AbstractClientPlayer;Lcom/mojang/blaze3d/vertex/PoseStack;FFFF)V", at = @At("RETURN"))
    private void winbeings$applyFoxBodyTransform(AbstractClientPlayer player, PoseStack poseStack, float bob, float bodyYaw, float partialTick, float scale, CallbackInfo ci) {
        if (RaceService.isFoxForm(player)) {
            FoxBedrockPlayerAnimator.applyBodyRenderTransform(player, poseStack, player.tickCount + partialTick);
        }
    }
}
