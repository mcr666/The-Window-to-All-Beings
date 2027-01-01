package winbeings.taming;

import java.util.Optional;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

/**
 * 玩家被拴住的状态：holderEntityId 用于客户端渲染，holderUuid / anchorPos 用于持久化；
 * restrictive 表示是否限制交互（驯服项圈为 true，/wab lock 指令为 false）。
 */
public record TamingLeashData(int holderEntityId, Optional<UUID> holderUuid, Optional<BlockPos> anchorPos,
                              boolean restrictive) {
    public static final TamingLeashData EMPTY = new TamingLeashData(0, Optional.empty(), Optional.empty(), false);

    public static final Codec<TamingLeashData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.optionalFieldOf("holder_id", 0).forGetter(TamingLeashData::holderEntityId),
            UUIDUtil.CODEC.optionalFieldOf("holder_uuid").forGetter(TamingLeashData::holderUuid),
            BlockPos.CODEC.optionalFieldOf("anchor_pos").forGetter(TamingLeashData::anchorPos),
            Codec.BOOL.optionalFieldOf("restrictive", true).forGetter(TamingLeashData::restrictive)
    ).apply(instance, TamingLeashData::new));

    /** 客户端需要持有者实体 id、锚点位置与是否限制交互；holderUuid 仅服务端持久化使用。 */
    public static final StreamCodec<RegistryFriendlyByteBuf, TamingLeashData> STREAM_CODEC = StreamCodec.of(
            (buf, data) -> {
                buf.writeVarInt(data.holderEntityId());
                buf.writeBoolean(data.restrictive());
                buf.writeBoolean(data.anchorPos().isPresent());
                data.anchorPos().ifPresent(buf::writeBlockPos);
            },
            buf -> {
                int holderEntityId = buf.readVarInt();
                boolean restrictive = buf.readBoolean();
                Optional<BlockPos> anchorPos = buf.readBoolean()
                        ? Optional.of(buf.readBlockPos())
                        : Optional.empty();
                return new TamingLeashData(holderEntityId, Optional.empty(), anchorPos, restrictive);
            });

    public boolean isLeashed() {
        return holderEntityId != 0 || holderUuid.isPresent() || anchorPos.isPresent();
    }
}
