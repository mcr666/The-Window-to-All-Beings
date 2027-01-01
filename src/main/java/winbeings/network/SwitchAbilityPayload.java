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

/** C→S：玩家按下切换能力快捷键（默认 G），将当前选中的主动能力切换为下一个已拥有的主动能力。 */
public record SwitchAbilityPayload() implements CustomPacketPayload {
    public static final Type<SwitchAbilityPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(WinBeings.MODID, "switch_ability"));

    public static final SwitchAbilityPayload INSTANCE = new SwitchAbilityPayload();

    public static final StreamCodec<FriendlyByteBuf, SwitchAbilityPayload> STREAM_CODEC = StreamCodec.unit(INSTANCE);

    @Override
    public Type<SwitchAbilityPayload> type() {
        return TYPE;
    }

    public static void handleData(final SwitchAbilityPayload message, final IPayloadContext context) {
        if (context.flow() == PacketFlow.SERVERBOUND && context.player() instanceof ServerPlayer player) {
            context.enqueueWork(() -> AbilityService.cycleSelected(player));
        }
    }
}
