package winbeings.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import winbeings.WinBeings;
import winbeings.trapper.TrapperGrabService;

/** C→S：被抱起玩家按下挣扎按键（0 前 / 1 右 / 2 后 / 3 左）。 */
public record TrapperStrugglePayload(int key) implements CustomPacketPayload {
    public static final Type<TrapperStrugglePayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(WinBeings.MODID, "trapper_struggle"));

    public static final StreamCodec<FriendlyByteBuf, TrapperStrugglePayload> STREAM_CODEC = StreamCodec.of(
            (FriendlyByteBuf buf, TrapperStrugglePayload payload) -> buf.writeVarInt(payload.key()),
            (FriendlyByteBuf buf) -> new TrapperStrugglePayload(buf.readVarInt()));

    @Override
    public Type<TrapperStrugglePayload> type() {
        return TYPE;
    }

    public static void handleData(final TrapperStrugglePayload message, final IPayloadContext context) {
        if (context.flow() == PacketFlow.SERVERBOUND && context.player() instanceof ServerPlayer player) {
            context.enqueueWork(() -> TrapperGrabService.handleStruggle(player, message.key()));
        }
    }
}
