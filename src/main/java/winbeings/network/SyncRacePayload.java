package winbeings.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import winbeings.WinBeings;
import winbeings.race.RaceService;

/** S→C：同步某个玩家的种族 */
public record SyncRacePayload(int entityId, ResourceLocation raceId) implements CustomPacketPayload {
    public static final Type<SyncRacePayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(WinBeings.MODID, "sync_race"));

    public static final StreamCodec<FriendlyByteBuf, SyncRacePayload> STREAM_CODEC = StreamCodec.of(
            (FriendlyByteBuf buf, SyncRacePayload payload) -> {
                buf.writeVarInt(payload.entityId());
                buf.writeResourceLocation(payload.raceId());
            },
            (FriendlyByteBuf buf) -> new SyncRacePayload(buf.readVarInt(), buf.readResourceLocation()));

    @Override
    public Type<SyncRacePayload> type() {
        return TYPE;
    }

    public static void handleData(final SyncRacePayload message, final IPayloadContext context) {
        if (context.flow() == PacketFlow.CLIENTBOUND) {
            context.enqueueWork(() -> WinBeingsClientHooks.handleSync(message));
        }
    }
}
