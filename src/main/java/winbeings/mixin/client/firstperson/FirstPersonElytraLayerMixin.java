package winbeings.mixin.client.firstperson;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.ElytraLayer;
import net.minecraft.world.entity.LivingEntity;

import winbeings.client.firstperson.FirstPersonLogic;
import winbeings.client.firstperson.FirstPersonManager;

/**
 * 第一人称游泳时隐藏本地玩家鞘翅（移植自 FPM 的 ElytraLayerMixin）。
 */
@Mixin(ElytraLayer.class)
public abstract class FirstPersonElytraLayerMixin {

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void winbeings$hideFirstPersonSwimmingElytra(PoseStack poseStack, MultiBufferSource buffer,
            int packedLight, LivingEntity entity, float limbSwing, float limbSwingAmount, float partialTick,
            float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo ci) {
        if (FirstPersonManager.isRenderingPlayer() && entity instanceof LocalPlayer player
                && FirstPersonLogic.getInstance().isSwimming(player)) {
            ci.cancel();
        }
    }
}
