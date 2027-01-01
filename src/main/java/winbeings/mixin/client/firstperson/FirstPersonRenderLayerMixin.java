package winbeings.mixin.client.firstperson;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HeadedModel;
import net.minecraft.client.model.VillagerHeadModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;

import winbeings.client.firstperson.FirstPersonManager;
import winbeings.client.firstperson.FirstPersonPartAccess;

/**
 * 第一人称渲染玩家时隐藏通用彩色裁剪模型渲染中的头部（移植自 FPM 的 FeatureRendererMixin）。
 */
@Mixin(RenderLayer.class)
public abstract class FirstPersonRenderLayerMixin {

    @Inject(method = "renderColoredCutoutModel", at = @At("HEAD"), cancellable = true)
    private static <T extends LivingEntity> void winbeings$hideColoredCutoutHead(EntityModel<T> model,
            ResourceLocation texture, PoseStack poseStack, MultiBufferSource buffer, int packedLight, T entity,
            int color, CallbackInfo ci) {
        if (!FirstPersonManager.isRenderingPlayer()) {
            return;
        }
        if (!(model instanceof HeadedModel headed)) {
            ci.cancel();
            return;
        }
        ((FirstPersonPartAccess) (Object) headed.getHead()).winbeings$setHidden();
        if (model instanceof VillagerHeadModel villager) {
            villager.hatVisible(false);
        }
    }

    @Inject(method = "renderColoredCutoutModel", at = @At("RETURN"))
    private static <T extends LivingEntity> void winbeings$restoreColoredCutoutHead(EntityModel<T> model,
            ResourceLocation texture, PoseStack poseStack, MultiBufferSource buffer, int packedLight, T entity,
            int color, CallbackInfo ci) {
        if (model instanceof HeadedModel headed) {
            ((FirstPersonPartAccess) (Object) headed.getHead()).winbeings$showAgain();
            if (model instanceof VillagerHeadModel villager) {
                villager.hatVisible(true);
            }
        }
    }
}
