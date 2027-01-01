package winbeings.mixin;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.extensions.IItemStackExtension;

import org.spongepowered.asm.mixin.Mixin;

import winbeings.race.ArmorRules;

/**
 * 参考 Changed 的 ItemStackMixin：兽形玩家禁止穿戴头盔以外的盔甲。
 * 覆盖 canEquip，从而阻止盔甲槽（ArmorSlot#mayPlace）放入与快捷移动等。
 */
@Mixin(ItemStack.class)
public abstract class ItemStackArmorMixin implements IItemStackExtension {
    @Override
    public boolean canEquip(EquipmentSlot armorType, LivingEntity entity) {
        if (entity instanceof Player player
                && ArmorRules.isBlocked(player, armorType, (ItemStack) (Object) this)) {
            return false;
        }
        return IItemStackExtension.super.canEquip(armorType, entity);
    }
}
