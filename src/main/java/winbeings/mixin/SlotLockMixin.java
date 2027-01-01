package winbeings.mixin;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import winbeings.mind.MindService;
import winbeings.race.InventoryRules;

@Mixin(Slot.class)
public abstract class SlotLockMixin {
    @Inject(method = "mayPlace", at = @At("HEAD"), cancellable = true)
    private void winbeings$blockPlace(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (InventoryRules.isLockedSlot((Slot) (Object) this)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "mayPickup", at = @At("HEAD"), cancellable = true)
    private void winbeings$blockPickup(Player player, CallbackInfoReturnable<Boolean> cir) {
        Slot self = (Slot) (Object) this;
        if (InventoryRules.isLockedSlot(self)) {
            cir.setReturnValue(false);
            return;
        }
        if (self instanceof ResultSlot && player != null && !MindService.canCraft(player, player.containerMenu)) {
            cir.setReturnValue(false);
        }
    }
}
