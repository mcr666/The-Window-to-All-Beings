package winbeings.attachment;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.resources.ResourceLocation;

import winbeings.WinBeings;

/**
 * 玩家种族选择数据。
 */
public record RaceData(ResourceLocation race) {
    public static final ResourceLocation NONE = ResourceLocation.fromNamespaceAndPath(WinBeings.MODID, "none");
    public static final RaceData DEFAULT = new RaceData(NONE);

    public static final Codec<RaceData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ResourceLocation.CODEC.fieldOf("race").orElse(NONE).forGetter(RaceData::race)
    ).apply(instance, RaceData::new));

    public boolean chosen() {
        return !NONE.equals(race);
    }
}
