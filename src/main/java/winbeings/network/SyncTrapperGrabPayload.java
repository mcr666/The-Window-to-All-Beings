package winbeings.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import winbeings.WinBeings;

/** S→C：同步玩家被流浪猎人抱起时的挣扎状态（当前按键、挣脱条、已抱起 tick）。 */
public record SyncTrapperGrabPayload(boolean active, int currentKey, float strength, int ticksGrabbed)
        implements CustomPacketPayload {
    public static final Type<SyncTrapperGrabPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(WinBeings.MODID, "sync_trapper_grab"));

    public static final StreamCodec<FriendlyByteBuf, SyncTrapperGrabPayload> STREAM_CODEC = StreamCodec.of(
            (FriendlyByteBuf buf, SyncTrapperGrabPayload payload) -> {
                buf.writeBoolean(payload.active());
                buf.writeVarInt(payload.currentKey());
                buf.writeFloat(payload.strength());
                buf.writeVarInt(payload.ticksGrabbed());
            },
            (FriendlyByteBuf buf) -> new SyncTrapperGrabPayload(buf.readBoolean(), buf.readVarInt(),
                    buf.readFloat(), buf.readVarInt()));

    @Override
    public Type<SyncTrapperGrabPayload> type() {
        return TYPE;
    }

    public static void handleData(final SyncTrapperGrabPayload message, final IPayloadContext context) {
        if (context.flow() == PacketFlow.CLIENTBOUND) {
            context.enqueueWork(() -> WinBeingsClientHooks.handleTrapperGrabSync(message));
        }
    }
}
