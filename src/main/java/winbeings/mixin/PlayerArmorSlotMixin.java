package winbeings.mixin;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import winbeings.clawthorn.ClawthornService;
import winbeings.race.ArmorRules;
import winbeings.race.RaceService;

/**
 * 参考 Changed 的 PlayerMixin#denyInvalidArmor：通过 setItemSlot 直接装备不合法盔甲时
 * （右键换装、命令等）取消并退回主手。兽形非头盔盔甲与爪尖禁用靴子均走此规则。
 */
@Mixin(Player.class)
public abstract class PlayerArmorSlotMixin {
    @Inject(method = "setItemSlot(Lnet/minecraft/world/entity/EquipmentSlot;Lnet/minecraft/world/item/ItemStack;)V",
            at = @At("HEAD"), cancellable = true)
    private void winbeings$denyInvalidFoxArmor(EquipmentSlot slot, ItemStack item, CallbackInfo ci) {
        Player self = (Player) (Object) this;
        if (!item.isEmpty() && ArmorRules.isBlocked(self, slot, item)) {
            self.setItemSlot(EquipmentSlot.MAINHAND, item);
            if (slot == EquipmentSlot.FEET && !RaceService.isFoxForm(self)
                    && ClawthornService.isActive(self) && self instanceof ServerPlayer serverPlayer) {
                serverPlayer.displayClientMessage(
                        Component.translatable("message.win_beings.clawthorn.no_boots"), true);
            }
            ci.cancel();
        }
    }
}
