package winbeings.mixin;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.RecipeBookMenu;
import net.minecraft.world.item.crafting.RecipeHolder;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import winbeings.mind.MindService;

/**
 * 阻止低智力玩家通过配方书一键摆放/合成。
 */
@Mixin(RecipeBookMenu.class)
public abstract class RecipeBookMenuMixin {
    @Inject(
            method = "handlePlacement(ZLnet/minecraft/world/item/crafting/RecipeHolder;Lnet/minecraft/server/level/ServerPlayer;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void winbeings$blockPlacement(boolean shiftDown, RecipeHolder<?> recipe, ServerPlayer player, CallbackInfo ci) {
        RecipeBookMenu<?, ?> self = (RecipeBookMenu<?, ?>) (Object) this;
        if (!MindService.canCraft(player, self)) {
            ci.cancel();
        }
    }
}
