package winbeings.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import winbeings.WinBeings;

/** S→C：同步玩家当前灵力与灵力上限（供灵力条 HUD 使用） */
public record SyncManaPayload(int entityId, float currentMana, float maxMana) implements CustomPacketPayload {
    public static final Type<SyncManaPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(WinBeings.MODID, "sync_mana"));

    public static final StreamCodec<FriendlyByteBuf, SyncManaPayload> STREAM_CODEC = StreamCodec.of(
            (FriendlyByteBuf buf, SyncManaPayload payload) -> {
                buf.writeVarInt(payload.entityId());
                buf.writeFloat(payload.currentMana());
                buf.writeFloat(payload.maxMana());
            },
            (FriendlyByteBuf buf) -> new SyncManaPayload(buf.readVarInt(), buf.readFloat(), buf.readFloat()));

    @Override
    public Type<SyncManaPayload> type() {
        return TYPE;
    }

    public static void handleData(final SyncManaPayload message, final IPayloadContext context) {
        if (context.flow() == PacketFlow.CLIENTBOUND) {
            context.enqueueWork(() -> WinBeingsClientHooks.handleManaSync(message));
        }
    }
}
