package winbeings.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import winbeings.WinBeings;

/** S→C：通知客户端打开种族选择界面 */
public record OpenRaceGuiPayload() implements CustomPacketPayload {
    public static final OpenRaceGuiPayload INSTANCE = new OpenRaceGuiPayload();
    public static final Type<OpenRaceGuiPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(WinBeings.MODID, "open_race_gui"));

    public static final StreamCodec<FriendlyByteBuf, OpenRaceGuiPayload> STREAM_CODEC = StreamCodec.unit(INSTANCE);

    @Override
    public Type<OpenRaceGuiPayload> type() {
        return TYPE;
    }

    public static void handleData(final OpenRaceGuiPayload message, final IPayloadContext context) {
        if (context.flow() == PacketFlow.CLIENTBOUND) {
            context.enqueueWork(WinBeingsClientHooks::handleOpenRaceGui);
        }
    }
}
