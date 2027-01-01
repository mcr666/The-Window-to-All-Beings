package winbeings.item;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;

import winbeings.compat.CuriosCompat;
import winbeings.registry.WBItems;

/**
 * 项圈佩戴检测：头盔槽，或（装有 Curios 时）项链饰品槽。
 */
public final class CollarEquipment {
    private CollarEquipment() {
    }

    public static boolean isFeralizingWorn(Player player) {
        return isWorn(player, WBItems.FERALIZING_COLLAR.get());
    }

    public static boolean isSpiritLockerWorn(Player player) {
        return isWorn(player, WBItems.SPIRIT_LOCKER_COLLAR.get());
    }

    public static boolean isTamingWorn(Player player) {
        return isWorn(player, WBItems.TAMING_COLLAR.get());
    }

    public static boolean isFeralNeckSupportWorn(Player player) {
        return isWorn(player, WBItems.FERAL_NECK_SUPPORT.get());
    }

    /** 是否佩戴任意一种项圈（含 Curios 项链槽）。 */
    public static boolean isCollarWorn(Player player) {
        return !getWornCollar(player).isEmpty();
    }

    /** 返回当前佩戴的项圈物品（头盔槽优先，其次 Curios 项链槽）；未佩戴返回空。 */
    public static ItemStack getWornCollar(Player player) {
        ItemStack head = player.getItemBySlot(EquipmentSlot.HEAD);
        if (head.getItem() instanceof CollarItem) {
            return head;
        }
        if (ModList.get().isLoaded("curios")) {
            ItemStack curio = CuriosCompat.findEquipped(player, stack -> stack.getItem() instanceof CollarItem);
            if (!curio.isEmpty()) {
                return curio;
            }
        }
        return ItemStack.EMPTY;
    }

    /** 返回当前佩戴的兽性颈托（头盔槽优先，其次 Curios 项链槽）；未佩戴返回空。 */
    public static ItemStack getWornNeckSupport(Player player) {
        ItemStack head = player.getItemBySlot(EquipmentSlot.HEAD);
        if (head.getItem() instanceof FeralNeckSupportItem) {
            return head;
        }
        if (ModList.get().isLoaded("curios")) {
            ItemStack curio = CuriosCompat.findEquipped(player, stack -> stack.getItem() instanceof FeralNeckSupportItem);
            if (!curio.isEmpty()) {
                return curio;
            }
        }
        return ItemStack.EMPTY;
    }

    private static boolean isWorn(Player player, Item item) {
        if (player.getItemBySlot(EquipmentSlot.HEAD).is(item)) {
            return true;
        }
        return ModList.get().isLoaded("curios") && CuriosCompat.isEquipped(player, item);
    }
}
