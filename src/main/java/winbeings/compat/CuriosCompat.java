package winbeings.compat;

import java.util.function.Predicate;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.SlotResult;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

import winbeings.item.CollarItem;
import winbeings.registry.WBItems;

/**
 * Curios 可选兼容：仅在检测到 Curios 时加载，注册项圈为项链饰品。
 */
public final class CuriosCompat {
    private CuriosCompat() {
    }

    public static void register() {
        ICurioItem collar = new ICurioItem() {
            @Override
            public boolean canEquipFromUse(SlotContext slotContext, ItemStack stack) {
                return true;
            }

            @Override
            public void onEquip(SlotContext slotContext, ItemStack prevStack, ItemStack stack) {
                if (slotContext.entity() instanceof Player player
                        && stack.getItem() instanceof CollarItem item && item.isCursed()) {
                    CollarItem.ensureBindingCurse(stack, player.level());
                }
            }

            @Override
            public boolean canUnequip(SlotContext slotContext, ItemStack stack) {
                if (slotContext.entity() instanceof Player player
                        && (player.isCreative() || player.isSpectator())) {
                    return true;
                }
                boolean cursed = (stack.getItem() instanceof CollarItem item && item.isCursed())
                        || EnchantmentHelper.has(stack, EnchantmentEffectComponents.PREVENT_ARMOR_CHANGE);
                return !cursed;
            }
        };
        CuriosApi.registerCurio(WBItems.FERALIZING_COLLAR.get(), collar);
        CuriosApi.registerCurio(WBItems.SPIRIT_LOCKER_COLLAR.get(), collar);
        CuriosApi.registerCurio(WBItems.COLLAR.get(), collar);
        CuriosApi.registerCurio(WBItems.TAMING_COLLAR.get(), collar);
    }

    public static boolean isEquipped(Player player, Item item) {
        return CuriosApi.getCuriosInventory(player)
                .map(handler -> handler.isEquipped(item))
                .orElse(false);
    }

    public static ItemStack findEquipped(Player player, Predicate<ItemStack> predicate) {
        return CuriosApi.getCuriosInventory(player)
                .flatMap(handler -> handler.findFirstCurio(predicate))
                .map(SlotResult::stack)
                .orElse(ItemStack.EMPTY);
    }
}
