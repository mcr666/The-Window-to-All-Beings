package winbeings.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import winbeings.clawthorn.ClawthornService;
import winbeings.client.clawthorn.ClawTipsModel;
import winbeings.client.clawthorn.ClawthornLayer;

/**
 * 第一人称手臂爪尖：在原版 PlayerRenderer#renderHand 尾部按手臂当前姿态绘制爪尖
 * （对齐 changed_mythic_beasts 经 Changed 注入点调用 renderFirstPersonOnArms 的做法）。
 */
@Mixin(PlayerRenderer.class)
public abstract class ClawthornFirstPersonArmMixin {
    @Inject(method = "renderHand", at = @At("TAIL"))
    private void winbeings$renderClawTipsOnFirstPersonArm(PoseStack poseStack, MultiBufferSource bufferSource,
            int light, AbstractClientPlayer player, ModelPart armPart, ModelPart sleeve, CallbackInfo ci) {
        if (player.isSpectator() || player.isInvisible() || !ClawthornService.isActive(player)) {
            return;
        }
        PlayerModel<AbstractClientPlayer> model = ((PlayerRenderer) (Object) this).getModel();
        boolean left = model.leftArm == armPart;
        boolean slim = ClawthornLayer.isSlimArm(armPart);
        ClawTipsModel.renderFirstPersonArm(left, armPart.storePose(), slim, poseStack, bufferSource, light);
    }
}
