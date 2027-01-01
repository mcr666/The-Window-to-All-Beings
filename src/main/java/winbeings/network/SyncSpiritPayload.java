package winbeings.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import winbeings.WinBeings;

/** S→C：同步某个玩家的灵力阶段、阶段内等级、修炼进度与化形状态 */
public record SyncSpiritPayload(int entityId, String stageId, int levelInStage, int cultivationProgress,
                                boolean humanForm) implements CustomPacketPayload {
    public static final Type<SyncSpiritPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(WinBeings.MODID, "sync_spirit"));

    public static final StreamCodec<FriendlyByteBuf, SyncSpiritPayload> STREAM_CODEC = StreamCodec.of(
            (FriendlyByteBuf buf, SyncSpiritPayload payload) -> {
                buf.writeVarInt(payload.entityId());
                buf.writeUtf(payload.stageId());
                buf.writeVarInt(payload.levelInStage());
                buf.writeVarInt(payload.cultivationProgress());
                buf.writeBoolean(payload.humanForm());
            },
            (FriendlyByteBuf buf) -> new SyncSpiritPayload(buf.readVarInt(), buf.readUtf(),
                    buf.readVarInt(), buf.readVarInt(), buf.readBoolean()));

    @Override
    public Type<SyncSpiritPayload> type() {
        return TYPE;
    }

    public static void handleData(final SyncSpiritPayload message, final IPayloadContext context) {
        if (context.flow() == PacketFlow.CLIENTBOUND) {
            context.enqueueWork(() -> WinBeingsClientHooks.handleSpiritSync(message));
        }
    }
}
