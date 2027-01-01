package winbeings.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import winbeings.WinBeings;
import winbeings.ability.AbilityService;

/** C→S：玩家按下灵力能力快捷键，请求施放当前选中的能力。 */
public record UseAbilityPayload() implements CustomPacketPayload {
    public static final Type<UseAbilityPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(WinBeings.MODID, "use_ability"));

    public static final UseAbilityPayload INSTANCE = new UseAbilityPayload();

    public static final StreamCodec<FriendlyByteBuf, UseAbilityPayload> STREAM_CODEC = StreamCodec.unit(INSTANCE);

    @Override
    public Type<UseAbilityPayload> type() {
        return TYPE;
    }

    public static void handleData(final UseAbilityPayload message, final IPayloadContext context) {
        if (context.flow() == PacketFlow.SERVERBOUND && context.player() instanceof ServerPlayer player) {
            context.enqueueWork(() -> AbilityService.activate(player));
        }
    }
}
