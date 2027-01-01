package winbeings.item;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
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

    private static boolean isWorn(Player player, Item item) {
        if (player.getItemBySlot(EquipmentSlot.HEAD).is(item)) {
            return true;
        }
        return ModList.get().isLoaded("curios") && CuriosCompat.isEquipped(player, item);
    }
}
