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
import winbeings.entity.WanderingTrapperEntity;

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

    /** 流浪猎人：可交易、远程攻击怪物、会抱起低智力兽形玩家的中立生物。 */
    public static final DeferredHolder<EntityType<?>, EntityType<WanderingTrapperEntity>> WANDERING_TRAPPER =
            REGISTRY.register("wandering_trapper", () -> EntityType.Builder
                    .<WanderingTrapperEntity>of(WanderingTrapperEntity::new, MobCategory.CREATURE)
                    .sized(0.6F, 1.95F)
                    .clientTrackingRange(80)
                    .updateInterval(3)
                    .build(ResourceLocation.fromNamespaceAndPath(WinBeings.MODID, "wandering_trapper").toString()));

    private WBEntities() {
    }
}
