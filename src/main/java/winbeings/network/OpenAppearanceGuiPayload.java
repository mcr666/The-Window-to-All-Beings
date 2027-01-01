package winbeings.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import winbeings.WinBeings;

/** S→C：通知客户端打开调色与体型界面；consumeRainbowFlower 标记是否来自彩虹之花（确认时消耗） */
public record OpenAppearanceGuiPayload(boolean consumeRainbowFlower) implements CustomPacketPayload {
    public static final Type<OpenAppearanceGuiPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(WinBeings.MODID, "open_appearance_gui"));

    public static final StreamCodec<FriendlyByteBuf, OpenAppearanceGuiPayload> STREAM_CODEC = StreamCodec.of(
            (FriendlyByteBuf buf, OpenAppearanceGuiPayload payload) -> buf.writeBoolean(payload.consumeRainbowFlower()),
            (FriendlyByteBuf buf) -> new OpenAppearanceGuiPayload(buf.readBoolean()));

    @Override
    public Type<OpenAppearanceGuiPayload> type() {
        return TYPE;
    }

    public static void handleData(final OpenAppearanceGuiPayload message, final IPayloadContext context) {
        if (context.flow() == PacketFlow.CLIENTBOUND) {
            context.enqueueWork(() -> WinBeingsClientHooks.handleOpenAppearanceGui(message));
        }
    }
}
