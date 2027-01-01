package winbeings.mixin.client;

import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import winbeings.mind.MindLevel;
import winbeings.mind.MindRequirements;
import winbeings.mind.MindService;
import winbeings.mind.UnreadableText;
import winbeings.registry.WBItems;

/**
 * 客户端低智力物品名称：动物阶段食物强制显示为“食物”，其余不可读物品显示乱码。
 */
@Mixin(ItemStack.class)
public abstract class ItemStackNameMixin {
    @Inject(method = "getHoverName", at = @At("HEAD"), cancellable = true)
    private void winbeings$lowMindName(CallbackInfoReturnable<Component> cir) {
        ItemStack self = (ItemStack) (Object) this;
        if (self.isEmpty()) {
            return;
        }
        Player player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        if (self.is(WBItems.SPIRIT_TELLER.get())) {
            return;
        }
        if (MindService.permits(player, MindLevel.SIMPLE)) {
            return;
        }
        if (!MindService.permits(player, MindLevel.PRIMAL)) {
            if (self.get(DataComponents.FOOD) != null) {
                cir.setReturnValue(Component.translatable("item.win_beings.food.generic"));
            } else {
                cir.setReturnValue(UnreadableText.gibberish(self.getItem().getName(self)));
            }
            return;
        }
        if (!MindRequirements.isReadableAtPrimal(self)) {
            cir.setReturnValue(UnreadableText.gibberish(self.getItem().getName(self)));
        }
    }
}
