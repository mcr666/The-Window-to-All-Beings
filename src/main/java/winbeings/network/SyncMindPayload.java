package winbeings.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import winbeings.WinBeings;

/** S→C：同步玩家智力点数（以 0.01 点为单位）并指示是否弹出智力变动 HUD */
public record SyncMindPayload(int entityId, int points, boolean showPopup) implements CustomPacketPayload {
    public static final Type<SyncMindPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(WinBeings.MODID, "sync_mind"));

    public static final StreamCodec<FriendlyByteBuf, SyncMindPayload> STREAM_CODEC = StreamCodec.of(
            (FriendlyByteBuf buf, SyncMindPayload payload) -> {
                buf.writeVarInt(payload.entityId());
                buf.writeVarInt(payload.points());
                buf.writeBoolean(payload.showPopup());
            },
            (FriendlyByteBuf buf) -> new SyncMindPayload(buf.readVarInt(), buf.readVarInt(), buf.readBoolean()));

    @Override
    public Type<SyncMindPayload> type() {
        return TYPE;
    }

    public static void handleData(final SyncMindPayload message, final IPayloadContext context) {
        if (context.flow() == PacketFlow.CLIENTBOUND) {
            context.enqueueWork(() -> WinBeingsClientHooks.handleMindSync(message));
        }
    }
}
