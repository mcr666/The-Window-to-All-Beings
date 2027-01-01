package winbeings.mixin;

import java.util.List;

import net.minecraft.core.NonNullList;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import winbeings.race.InventoryRules;
import winbeings.race.RaceService;

/**
 * 非人类玩家拾取/收取物品时跳过被锁定的主背包格位；
 * 死亡时保留已解锁的灵质空间背包格（不掉落）。
 */
@Mixin(Inventory.class)
public abstract class InventoryLockMixin {
    @Shadow
    @Final
    private List<NonNullList<ItemStack>> compartments;

    @Inject(method = "add(Lnet/minecraft/world/item/ItemStack;)Z", at = @At("HEAD"), cancellable = true)
    private void winbeings$preventFullPickup(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        Inventory self = (Inventory) (Object) this;
        if (stack.isEmpty() || !RaceService.isNonHuman(self.player)) {
            return;
        }
        if (InventoryRules.lockedBackpackSlots(self.player) <= 0) {
            return;
        }
        if (!hasAnySpace(self, stack)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "getFreeSlot", at = @At("HEAD"), cancellable = true)
    private void winbeings$freeSlot(CallbackInfoReturnable<Integer> cir) {
        Inventory self = (Inventory) (Object) this;
        if (!RaceService.isNonHuman(self.player)) {
            return;
        }
        int unlocked = InventoryRules.unlockedBackpackSlots(self.player);
        for (int i = 0; i < self.items.size(); i++) {
            if (i >= InventoryRules.BACKPACK_FIRST_SLOT && i - InventoryRules.BACKPACK_FIRST_SLOT >= unlocked) {
                continue;
            }
            if (self.items.get(i).isEmpty()) {
                cir.setReturnValue(i);
                return;
            }
        }
        cir.setReturnValue(-1);
    }

    @Inject(method = "getSlotWithRemainingSpace", at = @At("HEAD"), cancellable = true)
    private void winbeings$remainingSpace(ItemStack stack, CallbackInfoReturnable<Integer> cir) {
        Inventory self = (Inventory) (Object) this;
        if (!RaceService.isNonHuman(self.player)) {
            return;
        }
        int unlocked = InventoryRules.unlockedBackpackSlots(self.player);
        if (hasRemainingSpace(self, self.selected, stack)) {
            cir.setReturnValue(self.selected);
            return;
        }
        if (hasRemainingSpace(self, 40, stack)) {
            cir.setReturnValue(40);
            return;
        }
        for (int i = 0; i < self.items.size(); i++) {
            if (i >= InventoryRules.BACKPACK_FIRST_SLOT && i - InventoryRules.BACKPACK_FIRST_SLOT >= unlocked) {
                continue;
            }
            if (hasRemainingSpace(self, i, stack)) {
                cir.setReturnValue(i);
                return;
            }
        }
        cir.setReturnValue(-1);
    }

    @Inject(method = "dropAll", at = @At("HEAD"), cancellable = true)
    private void winbeings$dropAllKeepSpiritSpace(CallbackInfo ci) {
        Inventory self = (Inventory) (Object) this;
        Player player = self.player;
        if (player == null || player.level().isClientSide) {
            return;
        }
        int keep = InventoryRules.keptOnDeathBackpackSlots(player);
        if (keep <= 0) {
            return;
        }
        for (NonNullList<ItemStack> list : this.compartments) {
            for (int i = 0; i < list.size(); i++) {
                if (list == self.items
                        && i >= InventoryRules.BACKPACK_FIRST_SLOT
                        && i < InventoryRules.BACKPACK_FIRST_SLOT + keep) {
                    continue;
                }
                ItemStack itemstack = list.get(i);
                if (!itemstack.isEmpty()) {
                    player.drop(itemstack, true, false);
                    list.set(i, ItemStack.EMPTY);
                }
            }
        }
        ci.cancel();
    }

    /** 已解锁栏位（含快捷栏、副手）是否还能放入该物品；避免创造模式满包拾取时被原版清零。 */
    private static boolean hasAnySpace(Inventory inventory, ItemStack stack) {
        int unlocked = InventoryRules.unlockedBackpackSlots(inventory.player);
        for (int i = 0; i < inventory.items.size(); i++) {
            if (i >= InventoryRules.BACKPACK_FIRST_SLOT
                    && i - InventoryRules.BACKPACK_FIRST_SLOT >= unlocked) {
                continue;
            }
            if (canAccept(inventory, i, stack)) {
                return true;
            }
        }
        return canAccept(inventory, 40, stack);
    }

    private static boolean canAccept(Inventory inventory, int slot, ItemStack stack) {
        ItemStack existing = inventory.getItem(slot);
        if (existing.isEmpty()) {
            return true;
        }
        return ItemStack.isSameItemSameComponents(existing, stack)
                && existing.isStackable()
                && existing.getCount() < inventory.getMaxStackSize(existing);
    }

    private static boolean hasRemainingSpace(Inventory inventory, int slot, ItemStack stack) {
        ItemStack existing = inventory.getItem(slot);
        return !existing.isEmpty()
                && ItemStack.isSameItemSameComponents(existing, stack)
                && existing.isStackable()
                && existing.getCount() < inventory.getMaxStackSize(existing);
    }
}
