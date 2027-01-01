package winbeings.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.Potions;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.brewing.RegisterBrewingRecipesEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import winbeings.WinBeings;

@EventBusSubscriber(modid = WinBeings.MODID)
public final class WBPotions {
    public static final DeferredRegister<Potion> REGISTRY =
            DeferredRegister.create(Registries.POTION, WinBeings.MODID);

    /** 修炼药水：3 分钟。 */
    public static final DeferredHolder<Potion, Potion> CULTIVATION = REGISTRY.register("cultivation",
            () -> new Potion("cultivation", new MobEffectInstance(WBMobEffects.CULTIVATION, 3600)));

    @SubscribeEvent
    public static void onRegisterBrewingRecipes(RegisterBrewingRecipesEvent event) {
        event.getBuilder().addMix(Potions.AWKWARD, WBItems.LOST_REMNANT_SOUL.get(), CULTIVATION);
    }

    private WBPotions() {
    }
}
