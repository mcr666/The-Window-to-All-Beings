package winbeings.registry;

import net.minecraft.world.effect.MobEffect;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import winbeings.WinBeings;
import winbeings.spirit.CultivationEffect;

public final class WBMobEffects {
    public static final DeferredRegister<MobEffect> REGISTRY =
            DeferredRegister.create(net.minecraft.core.registries.Registries.MOB_EFFECT, WinBeings.MODID);

    public static final DeferredHolder<MobEffect, MobEffect> CULTIVATION =
            REGISTRY.register("cultivation", CultivationEffect::new);

    private WBMobEffects() {
    }
}
