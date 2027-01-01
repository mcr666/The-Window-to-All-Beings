package winbeings.registry;

import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import winbeings.WinBeings;

/** 粒子类型注册。 */
public final class WBParticles {
    public static final DeferredRegister<ParticleType<?>> REGISTRY =
            DeferredRegister.create(Registries.PARTICLE_TYPE, WinBeings.MODID);

    /** 爪印：狐族兽形玩家贴地行走时四脚落地留下，贴地水平面片。 */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> PAWPRINT =
            REGISTRY.register("pawprint", () -> new SimpleParticleType(true));

    private WBParticles() {
    }
}
