package winbeings.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import winbeings.WinBeings;

/** S→C：同步某个玩家的外观（颜色与体型） */
public record SyncAppearancePayload(
        int entityId,
        int primary,
        int secondary,
        int third,
        int iris,
        int pupil,
        int pawPads,
        int size
) implements CustomPacketPayload {
    public static final Type<SyncAppearancePayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(WinBeings.MODID, "sync_appearance"));

    public static final StreamCodec<FriendlyByteBuf, SyncAppearancePayload> STREAM_CODEC = StreamCodec.of(
            (FriendlyByteBuf buf, SyncAppearancePayload payload) -> {
                buf.writeVarInt(payload.entityId());
                buf.writeInt(payload.primary());
                buf.writeInt(payload.secondary());
                buf.writeInt(payload.third());
                buf.writeInt(payload.iris());
                buf.writeInt(payload.pupil());
                buf.writeInt(payload.pawPads());
                buf.writeVarInt(payload.size());
            },
            (FriendlyByteBuf buf) -> new SyncAppearancePayload(
                    buf.readVarInt(),
                    buf.readInt(),
                    buf.readInt(),
                    buf.readInt(),
                    buf.readInt(),
                    buf.readInt(),
                    buf.readInt(),
                    buf.readVarInt()));

    @Override
    public Type<SyncAppearancePayload> type() {
        return TYPE;
    }

    public static void handleData(final SyncAppearancePayload message, final IPayloadContext context) {
        if (context.flow() == PacketFlow.CLIENTBOUND) {
            context.enqueueWork(() -> WinBeingsClientHooks.handleAppearanceSync(message));
        }
    }
}
