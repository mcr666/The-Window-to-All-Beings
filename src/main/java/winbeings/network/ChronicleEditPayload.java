package winbeings.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import winbeings.WinBeings;
import winbeings.chronicle.ChronicleService;

/**
 * C→S：岁月史书界面的单次设置请求（由服务端校验管理员权限后应用并回发最新快照）。
 */
public record ChronicleEditPayload(String targetUuid, String action, String value) implements CustomPacketPayload {
    public static final Type<ChronicleEditPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(WinBeings.MODID, "chronicle_edit"));

    public static final StreamCodec<FriendlyByteBuf, ChronicleEditPayload> STREAM_CODEC = StreamCodec.of(
            (FriendlyByteBuf buf, ChronicleEditPayload payload) -> {
                buf.writeUtf(payload.targetUuid());
                buf.writeUtf(payload.action());
                buf.writeUtf(payload.value());
            },
            (FriendlyByteBuf buf) -> new ChronicleEditPayload(buf.readUtf(), buf.readUtf(), buf.readUtf()));

    public ChronicleEditPayload {
        targetUuid = targetUuid == null ? "" : targetUuid;
        action = action == null ? "" : action;
        value = value == null ? "" : value;
    }

    @Override
    public Type<ChronicleEditPayload> type() {
        return TYPE;
    }

    public static void handleData(final ChronicleEditPayload message, final IPayloadContext context) {
        if (context.flow() == PacketFlow.SERVERBOUND && context.player() instanceof ServerPlayer admin) {
            context.enqueueWork(() -> ChronicleService.applyEdit(admin, message));
        }
    }
}
