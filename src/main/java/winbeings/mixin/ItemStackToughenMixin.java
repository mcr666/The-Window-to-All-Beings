package winbeings.mixin;

import java.util.function.Consumer;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import winbeings.ability.AbilityService;

/**
 * 韧化：在 Unbreaking 结算出最终耐久损耗之后、写入新耐久之前，尝试消耗等量灵力抵消本次耐久损耗。
 * 注入点位于 setDamageValue 调用前，此时 amount 参数已是最终耐久损耗值；抵消时取消写入与损坏结算。
 */
@Mixin(ItemStack.class)
public abstract class ItemStackToughenMixin {
    @Inject(method = "hurtAndBreak(ILnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LivingEntity;Ljava/util/function/Consumer;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;setDamageValue(I)V"),
            cancellable = true)
    private void winbeings$toughen(int amount, ServerLevel level, LivingEntity entity, Consumer<Item> onBreak, CallbackInfo ci) {
        if (!(entity instanceof ServerPlayer player)) {
            return;
        }
        if (AbilityService.tryOffsetDurabilityLoss(player, amount)) {
            ci.cancel();
        }
    }
}
