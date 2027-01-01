package winbeings.taming;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

/**
 * 玩家被流浪猎人驯服后获得的随机宠物名索引（0 表示没有宠物名）。
 * 实际名称通过语言键 message.win_beings.pet_name.<index> 解析。
 */
public record PetNameData(int index) {
    public static final PetNameData NONE = new PetNameData(0);

    public static final Codec<PetNameData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.optionalFieldOf("index", 0).forGetter(PetNameData::index)
    ).apply(instance, PetNameData::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, PetNameData> STREAM_CODEC = StreamCodec.of(
            (buf, data) -> buf.writeVarInt(data.index()),
            buf -> new PetNameData(buf.readVarInt()));
}
