package winbeings.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import winbeings.WinBeings;
import winbeings.appearance.AppearanceData;
import winbeings.appearance.AppearanceService;

/** C→S：玩家在调色与体型界面确认保存 */
public record SaveAppearancePayload(
        int primary,
        int secondary,
        int third,
        int iris,
        int pupil,
        int pawPads,
        int size,
        boolean consumeRainbowFlower
) implements CustomPacketPayload {
    public static final Type<SaveAppearancePayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(WinBeings.MODID, "save_appearance"));

    public static final StreamCodec<FriendlyByteBuf, SaveAppearancePayload> STREAM_CODEC = StreamCodec.of(
            (FriendlyByteBuf buf, SaveAppearancePayload payload) -> {
                buf.writeInt(payload.primary());
                buf.writeInt(payload.secondary());
                buf.writeInt(payload.third());
                buf.writeInt(payload.iris());
                buf.writeInt(payload.pupil());
                buf.writeInt(payload.pawPads());
                buf.writeVarInt(payload.size());
                buf.writeBoolean(payload.consumeRainbowFlower());
            },
            (FriendlyByteBuf buf) -> new SaveAppearancePayload(
                    buf.readInt(),
                    buf.readInt(),
                    buf.readInt(),
                    buf.readInt(),
                    buf.readInt(),
                    buf.readInt(),
                    buf.readVarInt(),
                    buf.readBoolean()));

    @Override
    public Type<SaveAppearancePayload> type() {
        return TYPE;
    }

    public static void handleData(final SaveAppearancePayload message, final IPayloadContext context) {
        if (context.flow() == PacketFlow.SERVERBOUND && context.player() instanceof ServerPlayer player) {
            context.enqueueWork(() -> AppearanceService.confirmFromGui(player, new AppearanceData(
                    message.primary(),
                    message.secondary(),
                    message.third(),
                    message.iris(),
                    message.pupil(),
                    message.pawPads(),
                    message.size()), message.consumeRainbowFlower()));
        }
    }
}
