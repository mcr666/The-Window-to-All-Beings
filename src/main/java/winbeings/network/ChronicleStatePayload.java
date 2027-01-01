package winbeings.network;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import winbeings.WinBeings;
import winbeings.ability.AbilityData;
import winbeings.ability.AbilityService;
import winbeings.mind.MindData;
import winbeings.mind.MindService;
import winbeings.race.Race;
import winbeings.race.RaceService;
import winbeings.spirit.SpiritData;
import winbeings.spirit.SpiritService;

/**
 * S→C：打开/刷新岁月史书设置界面所需的目标玩家状态快照（仅发给使用物品的管理员）。
 */
public record ChronicleStatePayload(
        int targetEntityId,
        String targetName,
        String targetUuid,
        String raceId,
        int mindPoints,
        String spiritStageId,
        int spiritLevel,
        String dietTag,
        List<String> ownedAbilities,
        String selectedAbility
) implements CustomPacketPayload {
    public static final Type<ChronicleStatePayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(WinBeings.MODID, "chronicle_state"));

    public static final StreamCodec<FriendlyByteBuf, ChronicleStatePayload> STREAM_CODEC = StreamCodec.of(
            (FriendlyByteBuf buf, ChronicleStatePayload payload) -> {
                buf.writeVarInt(payload.targetEntityId());
                buf.writeUtf(payload.targetName());
                buf.writeUtf(payload.targetUuid());
                buf.writeUtf(payload.raceId());
                buf.writeVarInt(payload.mindPoints());
                buf.writeUtf(payload.spiritStageId());
                buf.writeVarInt(payload.spiritLevel());
                buf.writeUtf(payload.dietTag());
                buf.writeVarInt(payload.ownedAbilities().size());
                for (String id : payload.ownedAbilities()) {
                    buf.writeUtf(id);
                }
                buf.writeUtf(payload.selectedAbility());
            },
            (FriendlyByteBuf buf) -> {
                int entityId = buf.readVarInt();
                String name = buf.readUtf();
                String uuid = buf.readUtf();
                String raceId = buf.readUtf();
                int mindPoints = buf.readVarInt();
                String stageId = buf.readUtf();
                int level = buf.readVarInt();
                String dietTag = buf.readUtf();
                int size = buf.readVarInt();
                List<String> owned = new ArrayList<>(size);
                for (int i = 0; i < size; i++) {
                    owned.add(buf.readUtf());
                }
                String selected = buf.readUtf();
                return new ChronicleStatePayload(entityId, name, uuid, raceId, mindPoints, stageId, level,
                        dietTag, owned, selected);
            });

    public ChronicleStatePayload {
        targetName = targetName == null ? "" : targetName;
        targetUuid = targetUuid == null ? "" : targetUuid;
        raceId = raceId == null ? "" : raceId;
        spiritStageId = spiritStageId == null ? "" : spiritStageId;
        dietTag = dietTag == null ? "" : dietTag;
        ownedAbilities = ownedAbilities == null ? List.of() : ownedAbilities.stream()
                .map(id -> id == null ? "" : id)
                .toList();
        selectedAbility = selectedAbility == null ? "" : selectedAbility;
    }

    @Override
    public Type<ChronicleStatePayload> type() {
        return TYPE;
    }

    public static ChronicleStatePayload of(ServerPlayer target) {
        Race race = RaceService.getRace(target);
        MindData mind = MindService.getData(target);
        SpiritData spirit = SpiritService.getData(target);
        AbilityData abilities = AbilityService.getData(target);
        return new ChronicleStatePayload(
                target.getId(),
                target.getName().getString(),
                target.getUUID().toString(),
                race == null ? "" : race.id().toString(),
                mind.points(),
                spirit.stageId(),
                spirit.levelInStage(),
                RaceService.effectiveDietTag(target),
                abilities.owned(),
                abilities.selected());
    }

    public static void handleData(final ChronicleStatePayload message, final IPayloadContext context) {
        if (context.flow() == PacketFlow.CLIENTBOUND) {
            context.enqueueWork(() -> WinBeingsClientHooks.handleChronicleState(message));
        }
    }
}
