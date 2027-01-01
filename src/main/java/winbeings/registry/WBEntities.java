package winbeings.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import winbeings.WinBeings;
import winbeings.entity.SpiritEntity;
import winbeings.entity.ThrownSpiritBottle;

public final class WBEntities {
    public static final DeferredRegister<EntityType<?>> REGISTRY =
            DeferredRegister.create(Registries.ENTITY_TYPE, WinBeings.MODID);

    /** 灵：类似原版经验球，拾取后增加修为。 */
    public static final DeferredHolder<EntityType<?>, EntityType<SpiritEntity>> SPIRIT =
            REGISTRY.register("spirit", () -> EntityType.Builder.<SpiritEntity>of(SpiritEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F)
                    .clientTrackingRange(6)
                    .updateInterval(20)
                    .build(ResourceLocation.fromNamespaceAndPath(WinBeings.MODID, "spirit").toString()));

    /** 生灵之瓶投掷物。 */
    public static final DeferredHolder<EntityType<?>, EntityType<ThrownSpiritBottle>> SPIRIT_BOTTLE =
            REGISTRY.register("spirit_bottle", () -> EntityType.Builder.<ThrownSpiritBottle>of(ThrownSpiritBottle::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F)
                    .clientTrackingRange(4)
                    .updateInterval(10)
                    .build(ResourceLocation.fromNamespaceAndPath(WinBeings.MODID, "spirit_bottle").toString()));

    private WBEntities() {
    }
}
