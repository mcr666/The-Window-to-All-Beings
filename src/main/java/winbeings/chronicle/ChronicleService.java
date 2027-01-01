package winbeings.chronicle;

import java.util.UUID;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

import winbeings.ability.AbilityService;
import winbeings.ability.SpiritAbility;
import winbeings.item.CollarEquipment;
import winbeings.mind.MindLevel;
import winbeings.mind.MindService;
import winbeings.network.ChronicleEditPayload;
import winbeings.network.ChronicleStatePayload;
import winbeings.race.Race;
import winbeings.race.RaceRegistry;
import winbeings.race.RaceService;
import winbeings.spirit.SpiritService;
import winbeings.spirit.SpiritStage;

/**
 * 岁月史书服务端逻辑：校验管理员权限（权限等级 ≥ 2）后，将界面请求应用到目标玩家，并回发最新状态快照。
 */
public final class ChronicleService {
    public static final String ACTION_RACE = "race";
    public static final String ACTION_MIND = "mind";
    public static final String ACTION_SPIRIT_STAGE = "spirit_stage";
    public static final String ACTION_SPIRIT_LEVEL = "spirit_level";
    public static final String ACTION_ABILITY_GRANT = "ability_grant";
    public static final String ACTION_ABILITY_REVOKE = "ability_revoke";
    public static final String ACTION_ABILITY_SELECT = "ability_select";
    public static final String ACTION_ABILITY_RESET = "ability_reset";

    private ChronicleService() {
    }

    public static void applyEdit(ServerPlayer admin, ChronicleEditPayload message) {
        if (!admin.hasPermissions(2)) {
            admin.displayClientMessage(Component.translatable("message.win_beings.chronicle.no_permission"), true);
            return;
        }
        ServerPlayer target = resolveTarget(admin, message.targetUuid());
        if (target == null) {
            admin.displayClientMessage(Component.translatable("message.win_beings.chronicle.target_missing"), true);
            return;
        }
        boolean ok;
        try {
            ok = switch (message.action()) {
                case ACTION_RACE -> setRace(target, message.value());
                case ACTION_MIND -> setMind(target, message.value());
                case ACTION_SPIRIT_STAGE -> setSpiritStage(target, message.value());
                case ACTION_SPIRIT_LEVEL -> setSpiritLevel(target, message.value());
                case ACTION_ABILITY_GRANT -> grantAbility(target, message.value());
                case ACTION_ABILITY_REVOKE -> revokeAbility(target, message.value());
                case ACTION_ABILITY_SELECT -> selectAbility(target, message.value());
                case ACTION_ABILITY_RESET -> {
                    AbilityService.reset(target);
                    yield true;
                }
                default -> false;
            };
        } catch (NumberFormatException exception) {
            ok = false;
        }
        if (!ok) {
            admin.displayClientMessage(Component.translatable("message.win_beings.chronicle.edit_failed"), true);
        }
        PacketDistributor.sendToPlayer(admin, ChronicleStatePayload.of(target));
    }

    private static ServerPlayer resolveTarget(ServerPlayer admin, String rawUuid) {
        if (rawUuid == null || rawUuid.isEmpty()) {
            return null;
        }
        try {
            UUID uuid = UUID.fromString(rawUuid);
            return admin.server.getPlayerList().getPlayer(uuid);
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    private static boolean setRace(ServerPlayer target, String value) {
        ResourceLocation id = ResourceLocation.tryParse(value);
        Race race = id == null ? null : RaceRegistry.get(id);
        if (race == null) {
            return false;
        }
        RaceService.setRace(target, race.id());
        return true;
    }

    private static boolean setMind(ServerPlayer target, String value) {
        MindLevel level = MindLevel.byId(value);
        if (level == null) {
            return false;
        }
        MindService.setPoints(target, level.minPoints());
        return true;
    }

    private static boolean setSpiritStage(ServerPlayer target, String value) {
        SpiritStage stage = SpiritStage.byId(value);
        if (stage == null) {
            return false;
        }
        int level = stage == SpiritStage.MORTAL ? 0 : 1;
        return SpiritService.setStage(target, stage, level);
    }

    private static boolean setSpiritLevel(ServerPlayer target, String value) {
        if (CollarEquipment.isSpiritLockerWorn(target)) {
            return false;
        }
        int level = Integer.parseInt(value);
        return SpiritService.setStage(target, SpiritService.getStage(target), level);
    }

    private static boolean grantAbility(ServerPlayer target, String value) {
        SpiritAbility ability = SpiritAbility.byId(value);
        if (ability == null) {
            return false;
        }
        if (AbilityService.has(target, ability)) {
            return true;
        }
        return AbilityService.grant(target, ability);
    }

    private static boolean revokeAbility(ServerPlayer target, String value) {
        SpiritAbility ability = SpiritAbility.byId(value);
        if (ability == null) {
            return false;
        }
        if (!AbilityService.has(target, ability)) {
            return true;
        }
        return AbilityService.revoke(target, ability);
    }

    private static boolean selectAbility(ServerPlayer target, String value) {
        SpiritAbility ability = SpiritAbility.byId(value);
        if (ability == null) {
            return false;
        }
        return AbilityService.setSelected(target, ability);
    }
}
