package winbeings.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import winbeings.race.ArmorRules;

/**
 * 参考 Changed 的 InventoryMenuMixin：兽形玩家在背包内快捷移动（Shift 点击）盔甲时，
 * 把目标装备槽改为副手/主手处理，避免尝试放入被禁止的盔甲槽。
 */
@Mixin(InventoryMenu.class)
public abstract class InventoryMenuArmorMixin {
    @Shadow @Final private Player owner;

    @WrapOperation(
            method = "quickMoveStack(Lnet/minecraft/world/entity/player/Player;I)Lnet/minecraft/world/item/ItemStack;",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/player/Player;getEquipmentSlotForItem(Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/entity/EquipmentSlot;"
            )
    )
    private EquipmentSlot winbeings$denyFoxArmorQuickMove(Player instance, ItemStack stack, Operation<EquipmentSlot> original) {
        EquipmentSlot slot = original.call(instance, stack);
        if (ArmorRules.isBlocked(this.owner, slot, stack)) {
            return EquipmentSlot.MAINHAND;
        }
        return slot;
    }
}
