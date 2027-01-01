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
import winbeings.item.FeralNeckSupportItem;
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
                if (slotContext.entity() instanceof Player player && isCursedItem(stack)) {
                    CollarItem.ensureBindingCurse(stack, player.level());
                }
            }

            @Override
            public boolean canUnequip(SlotContext slotContext, ItemStack stack) {
                if (slotContext.entity() instanceof Player player
                        && (player.isCreative() || player.isSpectator())) {
                    return true;
                }
                boolean cursed = isCursedItem(stack)
                        || EnchantmentHelper.has(stack, EnchantmentEffectComponents.PREVENT_ARMOR_CHANGE);
                return !cursed;
            }
        };
        CuriosApi.registerCurio(WBItems.FERALIZING_COLLAR.get(), collar);
        CuriosApi.registerCurio(WBItems.SPIRIT_LOCKER_COLLAR.get(), collar);
        CuriosApi.registerCurio(WBItems.COLLAR.get(), collar);
        CuriosApi.registerCurio(WBItems.TAMING_COLLAR.get(), collar);
        CuriosApi.registerCurio(WBItems.FERAL_NECK_SUPPORT.get(), collar);
    }

    private static boolean isCursedItem(ItemStack stack) {
        return (stack.getItem() instanceof CollarItem item && item.isCursed())
                || stack.getItem() instanceof FeralNeckSupportItem;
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

    /** 把物品装备到 Curios 项链槽，返回先前佩戴的项链（无项链槽时返回 null）。 */
    public static ItemStack equipNecklace(Player player, ItemStack stack) {
        return CuriosApi.getCuriosInventory(player).map(handler -> {
            if (handler.getStacksHandler("necklace").isEmpty()) {
                return null;
            }
            ItemStack previous = handler.getStacksHandler("necklace")
                    .map(stacks -> stacks.getStacks().getStackInSlot(0).copy())
                    .orElse(ItemStack.EMPTY);
            handler.setEquippedCurio("necklace", 0, stack.copy());
            return previous;
        }).orElse(null);
    }
}
