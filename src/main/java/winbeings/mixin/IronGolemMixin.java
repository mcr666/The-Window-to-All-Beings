package winbeings.mixin;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.player.Player;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import winbeings.race.RaceService;

/**
 * 铁傀儡主动攻击狐族玩家。
 */
@Mixin(IronGolem.class)
public abstract class IronGolemMixin {
    @Inject(method = "registerGoals", at = @At("TAIL"))
    private void winbeings$huntFox(CallbackInfo ci) {
        IronGolem self = (IronGolem) (Object) this;
        self.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(self, Player.class, 10, true, false,
                entity -> RaceService.isHuntedByHumans(entity)));
    }
}
