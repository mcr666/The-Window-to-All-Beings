package winbeings.mixin.client.firstperson;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.FishingHookRenderer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.phys.Vec3;

import winbeings.client.firstperson.FirstPersonLogic;
import winbeings.client.firstperson.FirstPersonManager;

/**
 * 第一人称下鱼线起点跟随身体偏移（移植自 FPM 的 FishingBobberRendererMixin）。
 */
@Mixin(FishingHookRenderer.class)
public abstract class FirstPersonFishingHookRendererMixin {

    private Vec3 winbeings$offset = Vec3.ZERO;

    private boolean winbeings$shouldApplyOffset() {
        return FirstPersonManager.isEnabled()
                && Minecraft.getInstance().options.getCameraType() == CameraType.FIRST_PERSON
                && !FirstPersonLogic.getInstance().hideArmsAndItems(Minecraft.getInstance().player);
    }

    @Redirect(method = "getPlayerHandPos", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Options;getCameraType()Lnet/minecraft/client/CameraType;"))
    private CameraType winbeings$useBodyPositionForHand(Options options) {
        return winbeings$shouldApplyOffset() ? CameraType.THIRD_PERSON_BACK : options.getCameraType();
    }

    @Inject(method = "render", at = @At("HEAD"))
    private void winbeings$captureOffset(FishingHook fishingHook, float entityYaw, float partialTick,
            PoseStack poseStack, MultiBufferSource buffer, int packedLight, CallbackInfo ci) {
        if (fishingHook.getOwner() instanceof Player) {
            winbeings$offset = FirstPersonLogic.getInstance().getOffset();
        } else {
            winbeings$offset = Vec3.ZERO;
        }
    }

    @Inject(method = "getPlayerHandPos", at = @At("RETURN"), cancellable = true)
    private void winbeings$applyHandOffset(Player player, float partialTick, float bob,
            CallbackInfoReturnable<Vec3> cir) {
        cir.setReturnValue(cir.getReturnValue().add(winbeings$offset));
    }
}
