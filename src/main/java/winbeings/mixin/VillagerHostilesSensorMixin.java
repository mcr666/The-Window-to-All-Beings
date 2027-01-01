package winbeings.mixin;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.sensing.VillagerHostilesSensor;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import winbeings.race.RaceService;

/**
 * 村民将狐族玩家视为威胁（8 格内恐惧）。
 */
@Mixin(VillagerHostilesSensor.class)
public abstract class VillagerHostilesSensorMixin {
    private static final double FOX_DANGER_DISTANCE_SQR = 64.0D;

    @Inject(method = "isHostile", at = @At("HEAD"), cancellable = true)
    private void winbeings$foxHostile(LivingEntity entity, CallbackInfoReturnable<Boolean> cir) {
        if (RaceService.isHuntedByHumans(entity)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "isClose", at = @At("HEAD"), cancellable = true)
    private void winbeings$foxClose(LivingEntity villager, LivingEntity target, CallbackInfoReturnable<Boolean> cir) {
        if (RaceService.isHuntedByHumans(target)) {
            cir.setReturnValue(target.distanceToSqr(villager) <= FOX_DANGER_DISTANCE_SQR);
        }
    }
}
