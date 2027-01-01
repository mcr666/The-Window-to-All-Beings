package winbeings.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.scores.PlayerTeam;

import winbeings.taming.PetNameService;

/**
 * 玩家宠物名（参考 SSC-Extras 的 PlayerNameMixin）：
 * 被驯服的玩家 getName / getDisplayName 返回随机宠物名。
 */
@Mixin(Player.class)
public abstract class PlayerNameMixin {
    @Inject(method = "getName", at = @At("RETURN"), cancellable = true)
    private void winbeings$name(CallbackInfoReturnable<Component> cir) {
        Component petName = PetNameService.displayName((Player) (Object) this);
        if (petName != null) {
            cir.setReturnValue(petName);
        }
    }

    @Inject(method = "getDisplayName", at = @At("RETURN"), cancellable = true)
    private void winbeings$displayName(CallbackInfoReturnable<Component> cir) {
        Player self = (Player) (Object) this;
        Component petName = PetNameService.displayName(self);
        if (petName != null) {
            MutableComponent decorated = petName.copy();
            PlayerTeam team = self.getTeam();
            if (team != null) {
                decorated = team.getFormattedName(decorated);
            }
            cir.setReturnValue(decorated.setStyle(petName.getStyle().withParent(cir.getReturnValue().getStyle())));
        }
    }
}
