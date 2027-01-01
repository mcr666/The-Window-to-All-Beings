package winbeings.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;

import winbeings.item.CollarItem;
import winbeings.item.FeralNeckSupportItem;

/**
 * 项圈不是 ArmorItem，原版 CustomHeadLayer 会把头盔栏里的项圈当成普通物品悬浮渲染在头顶；
 * 项圈已有自定义模型渲染，这里跳过原版头顶物品层。
 */
@Mixin(value = CustomHeadLayer.class, priority = 100)
public class CollarCustomHeadLayerMixin {

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void winbeings$skipCollarItem(PoseStack poseStack, MultiBufferSource buffer, int packedLight,
            LivingEntity entity, float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
            float netHeadYaw, float headPitch, CallbackInfo ci) {
        var item = entity.getItemBySlot(EquipmentSlot.HEAD).getItem();
        if (item instanceof CollarItem || item instanceof FeralNeckSupportItem) {
            ci.cancel();
        }
    }
}
