package winbeings.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import winbeings.WinBeings;

/** S→C：同步某个玩家的肉垫与爪尖状态（供爪尖 / 肉垫渲染）。 */
public record SyncClawthornPayload(int entityId, boolean active) implements CustomPacketPayload {
    public static final Type<SyncClawthornPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(WinBeings.MODID, "sync_clawthorn"));

    public static final StreamCodec<FriendlyByteBuf, SyncClawthornPayload> STREAM_CODEC = StreamCodec.of(
            (FriendlyByteBuf buf, SyncClawthornPayload payload) -> {
                buf.writeVarInt(payload.entityId());
                buf.writeBoolean(payload.active());
            },
            (FriendlyByteBuf buf) -> new SyncClawthornPayload(buf.readVarInt(), buf.readBoolean()));

    @Override
    public Type<SyncClawthornPayload> type() {
        return TYPE;
    }

    public static void handleData(final SyncClawthornPayload message, final IPayloadContext context) {
        if (context.flow() == PacketFlow.CLIENTBOUND) {
            context.enqueueWork(() -> WinBeingsClientHooks.handleClawthornSync(message));
        }
    }
}
