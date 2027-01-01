package winbeings.item;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;

import winbeings.enchantment.WBEnchantments;

/**
 * 窃魂使者：属性对齐钻石斧，自带夺灵者 III。
 */
public class SoulFlayerItem extends AxeItem {
    private static final int SOUL_FLAYER_LEVEL = 3;

    public SoulFlayerItem(Properties properties) {
        super(Tiers.DIAMOND, properties);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        super.inventoryTick(stack, level, entity, slot, selected);
        Holder<Enchantment> holder = level.registryAccess()
                .lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(WBEnchantments.SOUL_FLAYER);
        if (EnchantmentHelper.getItemEnchantmentLevel(holder, stack) < SOUL_FLAYER_LEVEL) {
            EnchantmentHelper.updateEnchantments(stack, mutable -> mutable.set(holder, SOUL_FLAYER_LEVEL));
        }
    }
}
