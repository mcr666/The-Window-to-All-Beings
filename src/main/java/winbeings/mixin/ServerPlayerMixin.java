package winbeings.mixin;

import java.util.Collection;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.crafting.RecipeHolder;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import winbeings.mind.MindLevel;
import winbeings.mind.MindService;

/**
 * 动物阶段未解锁任何合成配方。
 */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMixin {
    @Inject(method = "awardRecipes(Ljava/util/Collection;)I", at = @At("HEAD"), cancellable = true)
    private void winbeings$blockRecipeAward(Collection<RecipeHolder<?>> recipes, CallbackInfoReturnable<Integer> cir) {
        ServerPlayer self = (ServerPlayer) (Object) this;
        if (!MindService.permits(self, MindLevel.PRIMAL)) {
            cir.setReturnValue(0);
        }
    }
}
