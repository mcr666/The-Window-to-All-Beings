package winbeings.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import winbeings.neck.FeralNeckSupportService;

/**
 * 兽性颈托佩戴时锁定头部俯仰（移植自 ssc-extras TrainerLookMixin）：
 * 拦截 setXRot 与鼠标转向 turn，客户端与服务端同时生效。
 */
@Mixin(Entity.class)
public abstract class FeralNeckSupportLookMixin {
    @ModifyVariable(method = "setXRot(F)V", at = @At("HEAD"), argsOnly = true)
    private float winbeings$clampNeckSupportPitch(float xRot) {
        if ((Object) this instanceof Player player && FeralNeckSupportService.isNeckLocked(player)) {
            return FeralNeckSupportService.clampPitch(player, xRot);
        }
        return xRot;
    }

    @Inject(method = "turn(DD)V", at = @At("RETURN"))
    private void winbeings$clampNeckSupportTurn(double yRot, double xRot, CallbackInfo ci) {
        if ((Object) this instanceof Player player && FeralNeckSupportService.isNeckLocked(player)) {
            player.setXRot(FeralNeckSupportService.clampPitch(player, player.getXRot()));
            player.xRotO = FeralNeckSupportService.clampPitch(player, player.xRotO);
        }
    }
}
