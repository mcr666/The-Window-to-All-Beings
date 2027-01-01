package winbeings.mixin.client.firstperson;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;

import winbeings.client.firstperson.FirstPersonLogic;
import winbeings.client.firstperson.FirstPersonManager;

/**
 * 第一人称渲染玩家时隐藏头盔与游泳时的胸甲（移植自 FPM 的 ArmorFeatureRendererMixin，
 * 适配 NeoForge 1.21.1 的 12 参数 renderArmorPiece）。
 */
@Mixin(value = HumanoidArmorLayer.class, priority = 100)
public abstract class FirstPersonArmorLayerMixin {

    @Inject(
            method = "renderArmorPiece(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/EquipmentSlot;ILnet/minecraft/client/model/HumanoidModel;FFFFFF)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void winbeings$hideFirstPersonArmor(PoseStack poseStack, MultiBufferSource buffer, LivingEntity entity,
            EquipmentSlot slot, int packedLight, HumanoidModel<?> model, float limbSwing, float limbSwingAmount,
            float partialTick, float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo ci) {
        if (!FirstPersonManager.isRenderingPlayer()) {
            return;
        }
        if (slot == EquipmentSlot.HEAD) {
            ci.cancel();
            return;
        }
        if (slot == EquipmentSlot.CHEST && entity instanceof LocalPlayer player
                && FirstPersonLogic.getInstance().isSwimming(player)) {
            ci.cancel();
        }
    }
}
