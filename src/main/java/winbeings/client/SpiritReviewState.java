package winbeings.client;

import java.util.List;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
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
 * 审视界面展示数据：当前状态（物种、智力、灵力与灵力系）。
 * 灵力系展示已拥有的灵力能力（客户端读同步缓存）。
 */
public record SpiritReviewState(
        Component speciesName,
        Component speciesDescription,
        Component intelligenceName,
        Component intelligenceDescription,
        Component spiritName,
        Component spiritDescription,
        Component spiritSystemName
) {
    private static final String PREFIX = "screen.win_beings.spirit_review.";

    public static SpiritReviewState of(Player player) {
        Race race = player == null ? null : RaceService.getRace(player);
        if (race == null) {
            Component unknown = Component.translatable("screen.win_beings.spirit_teller.unknown");
            return new SpiritReviewState(unknown, unknown, unknown, unknown, unknown, unknown, unknown);
        }
        MindLevel mindLevel = MindService.getLevel(player);
        SpiritData spiritData = SpiritService.getData(player);
        SpiritStage stage = spiritData.stage();
        Component spiritName = Component.translatable("screen.win_beings.spirit_teller.spirit_format",
                Component.translatable(stage.displayKey()), spiritData.levelInStage(),
                spiritData.totalLevel(race.traits().nonHuman()));
        List<SpiritAbility> abilities = AbilityService.ownedAbilities(player);
        Component spiritSystem = abilities.isEmpty()
                ? Component.translatable(PREFIX + "spirit_system.none")
                : AbilityService.joinAbilityNames(abilities);
        return new SpiritReviewState(
                Component.translatable(race.nameKey()),
                Component.translatable(race.descriptionKey()),
                Component.translatable(mindLevel.displayKey(race.traits().nonHuman())),
                Component.translatable(mindLevel.descriptionKey(race.traits().nonHuman())),
                spiritName,
                Component.translatable(stage.descriptionKey()),
                spiritSystem);
    }
}
