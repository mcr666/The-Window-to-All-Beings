package winbeings.review;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import winbeings.ability.AbilityService;
import winbeings.ability.SpiritAbility;
import winbeings.mind.MindLevel;
import winbeings.mind.MindService;
import winbeings.race.Race;
import winbeings.race.RaceService;
import winbeings.spirit.SpiritData;
import winbeings.spirit.SpiritService;
import winbeings.spirit.SpiritStage;

/**
 * 审视内容变更通知：对玩家本人发送聊天框消息，消息内容为发生变化的审视段落内容（名称 + 描述）。
 * 登录时记录基线，之后在种族设置、智力阶段变化、灵力阶段/等级变化、灵力能力变化等完成点调用 {@link #notifyIfChanged}。
 */
public final class ReviewNotifier {
    private record Snapshot(String species, String intelligence, String spirit, String abilities) {
    }

    private static final Map<UUID, Snapshot> SNAPSHOTS = new ConcurrentHashMap<>();

    private ReviewNotifier() {
    }

    /** 登录时记录基线（不发送消息）。 */
    public static void capture(ServerPlayer player) {
        SNAPSHOTS.put(player.getUUID(), describe(player));
    }

    /** 状态变更后调用：对比上次基线，向玩家本人发送聊天框消息，内容为发生变化的审视段落。 */
    public static void notifyIfChanged(ServerPlayer player) {
        Snapshot current = describe(player);
        Snapshot previous = SNAPSHOTS.put(player.getUUID(), current);
        if (previous == null) {
            return;
        }
        if (!Objects.equals(previous.species(), current.species())) {
            notifySpecies(player);
        }
        if (!Objects.equals(previous.intelligence(), current.intelligence())) {
            notifyIntelligence(player);
        }
        if (!Objects.equals(previous.spirit(), current.spirit())) {
            notifySpirit(player);
        }
        if (!Objects.equals(previous.abilities(), current.abilities())) {
            notifyAbilities(player);
        }
    }

    private static Snapshot describe(ServerPlayer player) {
        Race race = RaceService.getRace(player);
        if (race == null) {
            return new Snapshot("", "", "", "");
        }
        boolean nonHuman = race.traits().nonHuman();
        MindLevel intelligence = MindService.getLevel(player);
        SpiritData spirit = SpiritService.getData(player);
        SpiritStage stage = spirit.stage();
        return new Snapshot(
                race.id().toString(),
                intelligence.displayKey(nonHuman),
                stage.id() + "|" + spirit.levelInStage() + "|" + spirit.totalLevel(nonHuman),
                String.join(",", AbilityService.getData(player).owned()));
    }

    private static void notifySpecies(ServerPlayer player) {
        Race race = RaceService.getRace(player);
        if (race == null) {
            return;
        }
        send(player, "message.win_beings.review.species",
                Component.translatable(race.nameKey()),
                Component.translatable(race.descriptionKey()));
    }

    private static void notifyIntelligence(ServerPlayer player) {
        Race race = RaceService.getRace(player);
        if (race == null) {
            return;
        }
        boolean nonHuman = race.traits().nonHuman();
        MindLevel level = MindService.getLevel(player);
        send(player, "message.win_beings.review.intelligence",
                Component.translatable(level.displayKey(nonHuman)),
                Component.translatable(level.descriptionKey(nonHuman)));
    }

    private static void notifySpirit(ServerPlayer player) {
        Race race = RaceService.getRace(player);
        if (race == null) {
            return;
        }
        SpiritData data = SpiritService.getData(player);
        SpiritStage stage = data.stage();
        Component spiritName = Component.translatable("screen.win_beings.spirit_teller.spirit_format",
                Component.translatable(stage.displayKey()), data.levelInStage(),
                data.totalLevel(race.traits().nonHuman()));
        send(player, "message.win_beings.review.spirit", spiritName,
                Component.translatable(stage.descriptionKey()));
    }

    private static void notifyAbilities(ServerPlayer player) {
        List<SpiritAbility> owned = AbilityService.ownedAbilities(player);
        Component names = owned.isEmpty()
                ? Component.translatable("screen.win_beings.spirit_review.spirit_system.none")
                : AbilityService.joinAbilityNames(owned);
        player.sendSystemMessage(Component.translatable("message.win_beings.review.abilities", names));
    }

    private static void send(ServerPlayer player, String key, Component name, Component description) {
        player.sendSystemMessage(Component.translatable(key, name, description));
    }
}
