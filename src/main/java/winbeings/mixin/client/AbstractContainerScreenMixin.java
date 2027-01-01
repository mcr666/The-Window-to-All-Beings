package winbeings.mixin.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import winbeings.race.InventoryRules;

/**
 * 背包界面中为未解锁的主背包栏位绘制与背包背景一致的蒙版。
 */
@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin {
    /** 原版容器界面背景色（#C6C6C6），覆盖整个 18×18 栏位含边框。 */
    private static final int LOCKED_SLOT_MASK_COLOR = 0xFFC6C6C6;

    @Inject(method = "renderSlot", at = @At("TAIL"))
    private void winbeings$maskLockedSlot(GuiGraphics graphics, Slot slot, CallbackInfo ci) {
        if (slot != null && InventoryRules.isLockedSlot(slot)) {
            graphics.fill(slot.x - 1, slot.y - 1, slot.x + 17, slot.y + 17, LOCKED_SLOT_MASK_COLOR);
        }
    }
}
