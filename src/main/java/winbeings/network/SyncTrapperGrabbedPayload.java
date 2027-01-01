package winbeings.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import winbeings.WinBeings;

/** S→C 广播：某个玩家是否正被流浪猎人抱起（用于所有观察者播放被抱起动画）。 */
public record SyncTrapperGrabbedPayload(int entityId, boolean grabbed) implements CustomPacketPayload {
    public static final Type<SyncTrapperGrabbedPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(WinBeings.MODID, "sync_trapper_grabbed"));

    public static final StreamCodec<FriendlyByteBuf, SyncTrapperGrabbedPayload> STREAM_CODEC = StreamCodec.of(
            (FriendlyByteBuf buf, SyncTrapperGrabbedPayload payload) -> {
                buf.writeVarInt(payload.entityId());
                buf.writeBoolean(payload.grabbed());
            },
            (FriendlyByteBuf buf) -> new SyncTrapperGrabbedPayload(buf.readVarInt(), buf.readBoolean()));

    @Override
    public Type<SyncTrapperGrabbedPayload> type() {
        return TYPE;
    }

    public static void handleData(final SyncTrapperGrabbedPayload message, final IPayloadContext context) {
        if (context.flow() == PacketFlow.CLIENTBOUND) {
            context.enqueueWork(() -> WinBeingsClientHooks.handleTrapperGrabbedSync(message));
        }
    }
}
