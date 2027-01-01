package winbeings.mixin;

import java.util.concurrent.ThreadLocalRandom;

import net.minecraft.world.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import winbeings.enchantment.WBEnchantments;

/**
 * 薛定谔：在耐久损耗结算（含耐久附魔）后，按 40% - 等级×10% 概率额外消耗一倍耐久。
 */
@Mixin(ItemStack.class)
public abstract class ItemStackSchrodingerMixin {
    @ModifyVariable(
            method = "hurtAndBreak(ILnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LivingEntity;Ljava/util/function/Consumer;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;getDamageValue()I"),
            argsOnly = true)
    private int winbeings$schrodingerExtraDamage(int amount) {
        ItemStack self = (ItemStack) (Object) this;
        int level = WBEnchantments.getSchrodingerLevel(self);
        if (level <= 0) {
            return amount;
        }
        float chance = WBEnchantments.SCHRODINGER_EXTRA_LOSS_BASE
                - level * WBEnchantments.SCHRODINGER_EXTRA_LOSS_PER_LEVEL;
        if (chance <= 0.0F) {
            return amount;
        }
        return ThreadLocalRandom.current().nextFloat() < chance ? amount * 2 : amount;
    }
}
