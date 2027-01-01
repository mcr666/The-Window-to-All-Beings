package winbeings.mixin.client.firstperson;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import net.minecraft.world.entity.LivingEntity;

import winbeings.client.firstperson.FirstPersonManager;

/**
 * 第一人称渲染玩家时隐藏头顶物品层（移植自 FPM 的 CustomHeadLayerMixin）。
 */
@Mixin(value = CustomHeadLayer.class, priority = 100)
public class FirstPersonCustomHeadLayerMixin {

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void winbeings$hideFirstPersonHeadLayer(PoseStack poseStack, MultiBufferSource buffer, int packedLight,
            LivingEntity entity, float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
            float netHeadYaw, float headPitch, CallbackInfo ci) {
        if (FirstPersonManager.isRenderingPlayer()) {
            ci.cancel();
        }
    }
}
