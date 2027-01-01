package winbeings.network;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import winbeings.WinBeings;

/** S→C：同步玩家已拥有的灵力能力与当前选中的能力（发给本人）。 */
public record SyncAbilityPayload(int entityId, List<String> owned, String selected) implements CustomPacketPayload {
    public static final Type<SyncAbilityPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(WinBeings.MODID, "sync_ability"));

    public static final StreamCodec<FriendlyByteBuf, SyncAbilityPayload> STREAM_CODEC = StreamCodec.of(
            (FriendlyByteBuf buf, SyncAbilityPayload payload) -> {
                buf.writeVarInt(payload.entityId());
                buf.writeVarInt(payload.owned().size());
                for (String id : payload.owned()) {
                    buf.writeUtf(id);
                }
                buf.writeUtf(payload.selected());
            },
            (FriendlyByteBuf buf) -> {
                int entityId = buf.readVarInt();
                int size = buf.readVarInt();
                List<String> owned = new ArrayList<>(size);
                for (int i = 0; i < size; i++) {
                    owned.add(buf.readUtf());
                }
                String selected = buf.readUtf();
                return new SyncAbilityPayload(entityId, owned, selected);
            });

    @Override
    public Type<SyncAbilityPayload> type() {
        return TYPE;
    }

    public static void handleData(final SyncAbilityPayload message, final IPayloadContext context) {
        if (context.flow() == PacketFlow.CLIENTBOUND) {
            context.enqueueWork(() -> WinBeingsClientHooks.handleAbilitySync(message));
        }
    }
}
