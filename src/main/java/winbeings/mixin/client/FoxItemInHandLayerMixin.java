package winbeings.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.model.ArmedModel;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import winbeings.client.fox.FoxBedrockPlayerAnimator;
import winbeings.client.fox.FoxFormModels;
import winbeings.client.fox.FoxFormRenderer;
import winbeings.race.RaceService;

@Mixin(ItemInHandLayer.class)
public abstract class FoxItemInHandLayerMixin<T extends LivingEntity, M extends EntityModel<T> & ArmedModel> extends RenderLayer<T, M> {
    @Shadow @Final private ItemInHandRenderer itemInHandRenderer;

    private FoxItemInHandLayerMixin(RenderLayerParent<T, M> renderer) {
        super(renderer);
    }

    @Inject(method = "renderArmWithItem", at = @At("HEAD"), cancellable = true)
    private void winbeings$renderItemInMouth(LivingEntity entity, ItemStack itemStack, ItemDisplayContext displayContext,
                                             HumanoidArm arm, PoseStack poseStack, MultiBufferSource bufferSource,
                                             int packedLight, CallbackInfo ci) {
        // FPM 第一人称（本地玩家）：手持物品始终按嘴叼规则渲染，参考 shape-shifter 的 MouthItemFeature
        if (entity instanceof AbstractClientPlayer clientPlayer
                && FoxFormRenderer.isFirstPersonLocalPlayer(clientPlayer)) {
            if (FoxBedrockPlayerAnimator.shouldRenderItemInMouth(entity, arm, itemStack)) {
                renderItemInMouthFirstPerson(entity, itemStack, arm, poseStack, bufferSource, packedLight);
                ci.cancel();
            }
            // 非嘴叼物品（工具等）继续走绑定手臂骨骼的注入，此处不取消
            return;
        }
        if (!RaceService.isFoxForm(entity) || !FoxBedrockPlayerAnimator.shouldRenderItemInMouth(entity, arm, itemStack)) {
            return;
        }
        renderItemInMouth(entity, itemStack, displayContext, arm, poseStack, bufferSource, packedLight);
        ci.cancel();
    }

    /** 第三人称嘴叼渲染：绑定兽形头部骨骼 + 嘴部骨骼动画。 */
    private void renderItemInMouth(LivingEntity entity, ItemStack itemStack, ItemDisplayContext displayContext,
                                   HumanoidArm arm, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        poseStack.pushPose();
        PlayerModel bodyModel = FoxFormModels.getBodyModel();
        ModelPart headPart = bodyModel != null ? bodyModel.head : ((PlayerModel<?>) this.getParentModel()).head;
        headPart.translateAndRotate(poseStack);
        FoxBedrockPlayerAnimator.applyMouthItemTransform(entity, poseStack);
        poseStack.mulPose(Axis.XP.rotationDegrees(-90.0F));
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
        this.itemInHandRenderer.renderItem(entity, itemStack, displayContext, false, poseStack, bufferSource, packedLight);
        poseStack.popPose();
    }

    /**
     * 第一人称嘴叼渲染：参考 shape-shifter-curse 的 MouthItemFeature.renderItemInMouth——
     * 定位到头部 pivot、随头部偏航/俯仰旋转、前移 0.35 格、放大 1.25、X90/Z180 摆正，
     * 以 GROUND 模式渲染（物品平躺在嘴里）。
     */
    private void renderItemInMouthFirstPerson(LivingEntity entity, ItemStack itemStack, HumanoidArm arm,
                                              PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        poseStack.pushPose();
        PlayerModel bodyModel = FoxFormModels.getBodyModel();
        ModelPart headPart = bodyModel != null ? bodyModel.head : ((PlayerModel<?>) this.getParentModel()).head;
        poseStack.translate(headPart.x / 16.0F, headPart.y / 16.0F, headPart.z / 16.0F);
        poseStack.mulPose(Axis.YP.rotationDegrees(headPart.yRot * Mth.RAD_TO_DEG));
        poseStack.mulPose(Axis.XP.rotationDegrees(headPart.xRot * Mth.RAD_TO_DEG));
        poseStack.translate(0.06F, 0.085F, -0.35D);
        poseStack.scale(1.25F, 1.25F, 1.25F);
        poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
        poseStack.mulPose(Axis.ZP.rotationDegrees(180.0F));
        poseStack.translate(1.0F / 16.0F, -2.0F / 16.0F, 1.0F / 16.0F);
        this.itemInHandRenderer.renderItem(entity, itemStack, ItemDisplayContext.GROUND, false, poseStack, bufferSource, packedLight);
        poseStack.popPose();
    }

    /**
     * 兽形态下把手持物品绑定到兽形模型的对应手臂骨骼（手臂姿态由 Bedrock 动画驱动）。
     */
    @Inject(method = "renderArmWithItem", at = @At("HEAD"), cancellable = true)
    private void winbeings$bindItemToFoxBone(LivingEntity entity, ItemStack itemStack, ItemDisplayContext displayContext,
                                             HumanoidArm arm, PoseStack poseStack, MultiBufferSource bufferSource,
                                             int packedLight, CallbackInfo ci) {
        if (FoxBedrockPlayerAnimator.shouldRenderItemInMouth(entity, arm, itemStack)) {
            return;
        }
        if (itemStack.isEmpty() || !RaceService.isFoxForm(entity)) {
            return;
        }
        boolean leftHanded = arm == HumanoidArm.LEFT;
        PlayerModel feralModel = FoxFormModels.getBodyModel();
        if (feralModel == null) {
            return;
        }
        ModelPart bindPart = leftHanded ? feralModel.leftArm : feralModel.rightArm;
        poseStack.pushPose();
        bindPart.translateAndRotate(poseStack);
        poseStack.mulPose(Axis.XP.rotationDegrees(-90.0F));
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
        poseStack.translate((leftHanded ? -1 : 1) / 16.0F, 0.125F, -0.625F);
        this.itemInHandRenderer.renderItem(entity, itemStack, displayContext, leftHanded, poseStack, bufferSource, packedLight);
        poseStack.popPose();
        ci.cancel();
    }
}
