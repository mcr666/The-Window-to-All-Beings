package winbeings.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import winbeings.WinBeings;
import winbeings.race.RaceService;

/** C→S：玩家在种族选择界面确认种族 */
public record ChooseRacePayload(ResourceLocation raceId) implements CustomPacketPayload {
    public static final Type<ChooseRacePayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(WinBeings.MODID, "choose_race"));

    public static final StreamCodec<FriendlyByteBuf, ChooseRacePayload> STREAM_CODEC = StreamCodec.of(
            (FriendlyByteBuf buf, ChooseRacePayload payload) -> buf.writeResourceLocation(payload.raceId()),
            (FriendlyByteBuf buf) -> new ChooseRacePayload(buf.readResourceLocation()));

    @Override
    public Type<ChooseRacePayload> type() {
        return TYPE;
    }

    public static void handleData(final ChooseRacePayload message, final IPayloadContext context) {
        if (context.flow() == PacketFlow.SERVERBOUND && context.player() instanceof ServerPlayer player) {
            context.enqueueWork(() -> RaceService.choose(player, message.raceId()));
        }
    }
}
