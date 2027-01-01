package winbeings.race;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;

import winbeings.config.WBServerConfig;
import winbeings.spirit.SpiritData;
import winbeings.spirit.SpiritService;
import winbeings.spirit.SpiritStage;

/**
 * 非人类种族的背包限制：初始仅开放快捷栏 9 格，主背包 3 行（原版栏位 9~35）锁定；
 * 妖兽阶段每级解锁半排（4.5 格，向下取整），妖精阶段与人类相同（27 格）。
 */
public final class InventoryRules {
    public static final int BACKPACK_FIRST_SLOT = 9;
    public static final int BACKPACK_SLOT_COUNT = 27;

    private InventoryRules() {
    }

    /** 当前玩家解锁的主背包格数（0~27）。 */
    public static int unlockedBackpackSlots(Player player) {
        if (!WBServerConfig.enableInventoryModification()) {
            return BACKPACK_SLOT_COUNT;
        }
        if (RaceService.isNonHuman(player)) {
            SpiritData data = SpiritService.getData(player);
            SpiritStage stage = data.stage();
            if (stage == SpiritStage.BEAST) {
                return Math.min(BACKPACK_SLOT_COUNT, data.levelInStage() * 9 / 2);
            }
            if (stage.ordinal() >= SpiritStage.YAOGUAI.ordinal()) {
                return BACKPACK_SLOT_COUNT;
            }
            return 0;
        }
        return BACKPACK_SLOT_COUNT;
    }

    /** 灵质空间：非人类已解锁的背包格在死亡时保留（不掉落）。 */
    public static int keptOnDeathBackpackSlots(Player player) {
        if (!WBServerConfig.enableInventoryModification() || !RaceService.isNonHuman(player)) {
            return 0;
        }
        return unlockedBackpackSlots(player);
    }

    /** 原版主背包 3 行中需要锁定的格数。 */
    public static int lockedBackpackSlots(Player player) {
        return BACKPACK_SLOT_COUNT - unlockedBackpackSlots(player);
    }

    public static boolean isLockedSlot(Slot slot) {
        if (!(slot.container instanceof Inventory inventory)) {
            return false;
        }
        int index = slot.getSlotIndex();
        if (index < BACKPACK_FIRST_SLOT || index >= BACKPACK_FIRST_SLOT + BACKPACK_SLOT_COUNT) {
            return false;
        }
        int unlocked = unlockedBackpackSlots(inventory.player);
        return index - BACKPACK_FIRST_SLOT >= unlocked;
    }
}
