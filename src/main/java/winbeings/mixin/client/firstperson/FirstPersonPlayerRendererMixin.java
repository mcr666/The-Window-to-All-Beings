package winbeings.mixin.client.firstperson;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.phys.Vec3;

import winbeings.client.firstperson.FirstPersonLogic;
import winbeings.client.firstperson.FirstPersonManager;

/**
 * 把第一人称下的玩家身体移到相机后方（移植自 FPM 的 PlayerRendererMixin）。
 */
@Mixin(value = PlayerRenderer.class, priority = 500)
public abstract class FirstPersonPlayerRendererMixin {

    @Inject(method = "getRenderOffset", at = @At("RETURN"), cancellable = true)
    private void winbeings$applyFirstPersonOffset(AbstractClientPlayer entity, float delta,
            CallbackInfoReturnable<Vec3> cir) {
        if (entity == Minecraft.getInstance().getCameraEntity() && FirstPersonManager.isRenderingPlayer()) {
            FirstPersonLogic logic = FirstPersonLogic.getInstance();
            logic.updatePositionOffset(entity, Vec3.ZERO, delta);
            cir.setReturnValue(cir.getReturnValue().add(logic.getOffset()));
        }
    }
}
