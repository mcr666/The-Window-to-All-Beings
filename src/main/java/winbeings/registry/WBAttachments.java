package winbeings.registry;

import java.util.function.Supplier;

import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import winbeings.WinBeings;
import winbeings.ability.AbilityData;
import winbeings.appearance.AppearanceData;
import winbeings.attachment.RaceData;
import winbeings.clawthorn.ClawthornData;
import winbeings.mind.MindData;
import winbeings.spirit.SpiritData;
import winbeings.taming.PetNameData;
import winbeings.taming.TamingLeashData;

public final class WBAttachments {
    public static final DeferredRegister<AttachmentType<?>> REGISTRY =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, WinBeings.MODID);

    public static final Supplier<AttachmentType<RaceData>> RACE = REGISTRY.register("race",
            () -> AttachmentType.builder(() -> RaceData.DEFAULT)
                    .serialize(RaceData.CODEC)
                    .copyOnDeath()
                    .build());

    public static final Supplier<AttachmentType<MindData>> MIND = REGISTRY.register("mind",
            () -> AttachmentType.builder(() -> MindData.DEFAULT)
                    .serialize(MindData.CODEC)
                    .copyOnDeath()
                    .build());

    public static final Supplier<AttachmentType<SpiritData>> SPIRIT = REGISTRY.register("spirit",
            () -> AttachmentType.builder(() -> SpiritData.DEFAULT)
                    .serialize(SpiritData.CODEC)
                    .copyOnDeath()
                    .build());

    public static final Supplier<AttachmentType<AppearanceData>> APPEARANCE = REGISTRY.register("appearance",
            () -> AttachmentType.builder(() -> AppearanceData.DEFAULT)
                    .serialize(AppearanceData.CODEC)
                    .copyOnDeath()
                    .build());

    public static final Supplier<AttachmentType<ClawthornData>> CLAWTHORN = REGISTRY.register("clawthorn",
            () -> AttachmentType.builder(() -> ClawthornData.DEFAULT)
                    .serialize(ClawthornData.CODEC)
                    .copyOnDeath()
                    .build());

    public static final Supplier<AttachmentType<AbilityData>> ABILITY = REGISTRY.register("abilities",
            () -> AttachmentType.builder(() -> AbilityData.DEFAULT)
                    .serialize(AbilityData.CODEC)
                    .copyOnDeath()
                    .build());

    public static final Supplier<AttachmentType<TamingLeashData>> TAMING_LEASH = REGISTRY.register("taming_leash",
            () -> AttachmentType.builder(() -> TamingLeashData.EMPTY)
                    .serialize(TamingLeashData.CODEC)
                    .sync(TamingLeashData.STREAM_CODEC)
                    .build());

    public static final Supplier<AttachmentType<PetNameData>> PET_NAME = REGISTRY.register("pet_name",
            () -> AttachmentType.builder(() -> PetNameData.NONE)
                    .serialize(PetNameData.CODEC)
                    .sync(PetNameData.STREAM_CODEC)
                    .copyOnDeath()
                    .build());

    private WBAttachments() {
    }
}
