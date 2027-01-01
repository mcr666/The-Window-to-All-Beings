package winbeings.mixin;

import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import winbeings.race.RaceService;

/**
 * 狐族碰撞箱与视角高度（沿用 Murmol 兽形尺寸）。
 */
@Mixin(Player.class)
public abstract class FoxDimensionsMixin {
    private static final float FOX_STANDING_HEIGHT = 1.1F;
    private static final float FOX_STANDING_EYE_HEIGHT = 1.0F;
    private static final float FOX_CROUCH_HEIGHT = 0.9F;
    private static final float FOX_CROUCH_EYE_HEIGHT = 0.82F;

    @Inject(method = "getDefaultDimensions", at = @At("RETURN"), cancellable = true)
    private void winbeings$foxDimensions(Pose pose, CallbackInfoReturnable<EntityDimensions> cir) {
        Player self = (Player) (Object) this;
        if (!RaceService.isFoxForm(self)) {
            return;
        }
        EntityDimensions vanilla = cir.getReturnValue();
        if (pose == Pose.STANDING) {
            cir.setReturnValue(resize(vanilla, FOX_STANDING_HEIGHT, FOX_STANDING_EYE_HEIGHT));
        } else if (pose == Pose.CROUCHING || pose == Pose.SWIMMING || pose == Pose.FALL_FLYING || pose == Pose.SPIN_ATTACK) {
            cir.setReturnValue(resize(vanilla, FOX_CROUCH_HEIGHT, FOX_CROUCH_EYE_HEIGHT));
        }
    }

    private static EntityDimensions resize(EntityDimensions vanilla, float height, float eyeHeight) {
        return vanilla.scale(1.0F, height / vanilla.height()).withEyeHeight(Math.min(height, eyeHeight));
    }
}
