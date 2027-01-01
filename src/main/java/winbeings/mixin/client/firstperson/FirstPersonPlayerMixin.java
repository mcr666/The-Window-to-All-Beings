package winbeings.mixin.client.firstperson;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import winbeings.client.firstperson.FirstPersonManager;

/**
 * 第一人称渲染玩家时把头部装备槽视为空（隐藏头盔/头饰，移植自 FPM 的 PlayerMixin）。
 */
@Mixin(Player.class)
public class FirstPersonPlayerMixin {

    @Inject(method = "getItemBySlot", at = @At("HEAD"), cancellable = true)
    private void winbeings$hideHeadSlotWhileRendering(EquipmentSlot slot, CallbackInfoReturnable<ItemStack> cir) {
        if (FirstPersonManager.isRenderingPlayer() && Minecraft.getInstance().isSameThread()
                && slot == EquipmentSlot.HEAD) {
            cir.setReturnValue(ItemStack.EMPTY);
        }
    }
}
