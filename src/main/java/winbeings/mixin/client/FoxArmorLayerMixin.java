package winbeings.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import winbeings.client.fox.FoxFormModels;
import winbeings.race.RaceService;

/**
 * 狐族隐藏身体盔甲，头盔跟随狐头骨骼。
 */
@Mixin(HumanoidArmorLayer.class)
public abstract class FoxArmorLayerMixin {
    @Inject(
            method = "renderArmorPiece(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/EquipmentSlot;ILnet/minecraft/client/model/HumanoidModel;FFFFFF)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void winbeings$hideFoxBodyArmor(PoseStack poseStack, MultiBufferSource bufferSource, LivingEntity entity,
                                            EquipmentSlot slot, int packedLight, HumanoidModel<?> model,
                                            float limbSwing, float limbSwingAmount, float partialTick,
                                            float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo ci) {
        if (RaceService.isFoxForm(entity) && slot != EquipmentSlot.HEAD) {
            ci.cancel();
        }
    }

    @WrapOperation(
            method = "renderArmorPiece(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/EquipmentSlot;ILnet/minecraft/client/model/HumanoidModel;FFFFFF)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/entity/layers/HumanoidArmorLayer;renderModel(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/client/model/Model;ILnet/minecraft/resources/ResourceLocation;)V"
            )
    )
    private void winbeings$syncFoxHelmet(HumanoidArmorLayer<?, ?, ?> instance, PoseStack poseStack, MultiBufferSource bufferSource,
                                         int packedLight, Model model, int color, ResourceLocation texture, Operation<Void> original,
                                         PoseStack enclosingPoseStack, MultiBufferSource enclosingBufferSource, LivingEntity entity,
                                         EquipmentSlot slot, int enclosingPackedLight, HumanoidModel<?> enclosingModel,
                                         float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                                         float netHeadYaw, float headPitch) {
        if (slot == EquipmentSlot.HEAD && RaceService.isFoxForm(entity) && model instanceof HumanoidModel<?> armor) {
            PlayerModel bodyModel = FoxFormModels.getBodyModel();
            if (bodyModel != null) {
                copyPose(bodyModel.head, armor.head);
                copyPose(bodyModel.head, armor.hat);
            }
        }
        original.call(instance, poseStack, bufferSource, packedLight, model, color, texture);
    }

    @Unique
    private static void copyPose(ModelPart from, ModelPart to) {
        to.x = from.x;
        to.y = from.y;
        to.z = from.z;
        to.xRot = from.xRot;
        to.yRot = from.yRot;
        to.zRot = from.zRot;
        to.xScale = from.xScale;
        to.yScale = from.yScale;
        to.zScale = from.zScale;
        to.visible = true;
    }
}
