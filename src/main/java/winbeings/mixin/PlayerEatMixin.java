package winbeings.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import winbeings.mind.MindService;
import winbeings.race.RaceService;

@Mixin(Player.class)
public abstract class PlayerEatMixin {
    @Inject(
            method = "eat(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/food/FoodProperties;)Lnet/minecraft/world/item/ItemStack;",
            at = @At("HEAD")
    )
    private void winbeings$onEat(Level level, ItemStack stack, FoodProperties foodProperties,
                                 CallbackInfoReturnable<ItemStack> cir) {
        Player self = (Player) (Object) this;
        if (self instanceof ServerPlayer serverPlayer) {
            MindService.onEat(serverPlayer, stack);
        }
    }

    @WrapOperation(
            method = "eat(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/food/FoodProperties;)Lnet/minecraft/world/item/ItemStack;",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/food/FoodData;eat(Lnet/minecraft/world/food/FoodProperties;)V")
    )
    private void winbeings$applyDiet(FoodData foodData, FoodProperties food, Operation<Void> original,
                                     Level level, ItemStack stack, FoodProperties foodProperties) {
        Player self = (Player) (Object) this;
        float multiplier = RaceService.foodMultiplier(self, stack);
        if (multiplier == 1.0F) {
            original.call(foodData, food);
            return;
        }
        int nutrition = Math.max(1, Math.round(food.nutrition() * multiplier));
        float saturation = food.saturation() * multiplier;
        foodData.eat(nutrition, saturation / (2.0F * nutrition));
    }
}
