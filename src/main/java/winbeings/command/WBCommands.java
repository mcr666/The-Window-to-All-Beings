package winbeings.command;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import winbeings.WinBeings;
import winbeings.ability.AbilityElement;
import winbeings.ability.AbilityService;
import winbeings.ability.SpiritAbility;
import winbeings.appearance.AppearanceService;
import winbeings.item.CollarEquipment;
import winbeings.mind.MindData;
import winbeings.mind.MindLevel;
import winbeings.mind.MindService;
import winbeings.race.Race;
import winbeings.race.RaceRegistry;
import winbeings.race.RaceService;
import winbeings.spirit.SpiritData;
import winbeings.spirit.SpiritMana;
import winbeings.spirit.SpiritService;
import winbeings.spirit.SpiritStage;
import winbeings.taming.TamingLeashService;

/**
 * /wab origin <gui|set|get> [玩家]
 * /wab mind <get|add|set> ...
 * /wab spirit <get|addlevel|set|form> ...
 * /wab color [玩家]
 */
@EventBusSubscriber(modid = WinBeings.MODID)
public final class WBCommands {
    private static final String ARG_PLAYER = "player";
    private static final String ARG_RACE = "race";
    private static final String ARG_AMOUNT = "amount";
    private static final String ARG_LEVEL = "level";
    private static final String ARG_LEVELS = "levels";
    private static final String ARG_STAGE = "stage";
    private static final String ARG_ENABLED = "enabled";
    private static final String ARG_ABILITY = "ability";
    private static final String ARG_TARGET = "target";
    private static final String ARG_HOLDER = "holder";
    private static final String ARG_POS = "pos";

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();

        LiteralArgumentBuilder<CommandSourceStack> origin = Commands.literal("origin");
        origin.then(Commands.literal("gui")
                .executes(ctx -> openGui(ctx, ctx.getSource().getPlayerOrException()))
                .then(Commands.argument(ARG_PLAYER, EntityArgument.player())
                        .executes(ctx -> openGui(ctx, EntityArgument.getPlayer(ctx, ARG_PLAYER)))));
        origin.then(Commands.literal("set")
                .then(Commands.argument(ARG_RACE, StringArgumentType.word())
                        .suggests((ctx, builder) -> {
                            for (Race race : RaceRegistry.all()) {
                                builder.suggest(race.id().getPath());
                                builder.suggest(race.id().toString());
                            }
                            return builder.buildFuture();
                        })
                        .executes(ctx -> setRace(ctx, ctx.getSource().getPlayerOrException(), StringArgumentType.getString(ctx, ARG_RACE)))
                        .then(Commands.argument(ARG_PLAYER, EntityArgument.player())
                                .executes(ctx -> setRace(ctx, EntityArgument.getPlayer(ctx, ARG_PLAYER), StringArgumentType.getString(ctx, ARG_RACE))))));
        origin.then(Commands.literal("get")
                .executes(ctx -> getRace(ctx, ctx.getSource().getPlayerOrException()))
                .then(Commands.argument(ARG_PLAYER, EntityArgument.player())
                        .executes(ctx -> getRace(ctx, EntityArgument.getPlayer(ctx, ARG_PLAYER)))));

        dispatcher.register(Commands.literal("wab")
                .then(origin)
                .then(buildMindCommand())
                .then(buildSpiritCommand())
                .then(buildAbilityCommand())
                .then(buildColorCommand())
                .then(buildLockCommand()));
    }

    // ==================== 拴系命令 ====================

    private static LiteralArgumentBuilder<CommandSourceStack> buildLockCommand() {
        LiteralArgumentBuilder<CommandSourceStack> lock = Commands.literal("lock");
        lock.then(Commands.argument(ARG_TARGET, EntityArgument.entity())
                .then(Commands.argument(ARG_HOLDER, EntityArgument.entity())
                        .executes(WBCommands::lockToEntity))
                .then(Commands.argument(ARG_POS, BlockPosArgument.blockPos())
                        .executes(WBCommands::lockToPosition)));
        return lock;
    }

    private static int lockToEntity(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        Entity target = EntityArgument.getEntity(ctx, ARG_TARGET);
        Entity holder = EntityArgument.getEntity(ctx, ARG_HOLDER);
        if (target == holder) {
            source.sendFailure(Component.translatable("command.win_beings.lock.same"));
            return 0;
        }
        if (target.level() != holder.level()) {
            source.sendFailure(Component.translatable("command.win_beings.lock.different_level"));
            return 0;
        }
        if (!TamingLeashService.lockToEntity(target, holder)) {
            source.sendFailure(Component.translatable("command.win_beings.lock.failed"));
            return 0;
        }
        source.sendSuccess(() -> Component.translatable("command.win_beings.lock.success_holder",
                target.getDisplayName(), holder.getDisplayName()), true);
        return 1;
    }

    private static int lockToPosition(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        Entity target = EntityArgument.getEntity(ctx, ARG_TARGET);
        BlockPos pos = BlockPosArgument.getLoadedBlockPos(ctx, ARG_POS);
        if (target.level() != source.getLevel()) {
            source.sendFailure(Component.translatable("command.win_beings.lock.different_level"));
            return 0;
        }
        if (!TamingLeashService.lockToPosition(target, pos)) {
            source.sendFailure(Component.translatable("command.win_beings.lock.failed"));
            return 0;
        }
        source.sendSuccess(() -> Component.translatable("command.win_beings.lock.success_pos",
                target.getDisplayName(), pos.getX(), pos.getY(), pos.getZ()), true);
        return 1;
    }

    // ==================== 智力命令 ====================

    private static LiteralArgumentBuilder<CommandSourceStack> buildMindCommand() {
        LiteralArgumentBuilder<CommandSourceStack> mind = Commands.literal("mind");
        mind.then(Commands.literal("get")
                .executes(ctx -> getMind(ctx, ctx.getSource().getPlayerOrException()))
                .then(Commands.argument(ARG_PLAYER, EntityArgument.player())
                        .executes(ctx -> getMind(ctx, EntityArgument.getPlayer(ctx, ARG_PLAYER)))));
        mind.then(Commands.literal("add")
                .then(Commands.argument(ARG_AMOUNT, DoubleArgumentType.doubleArg())
                        .executes(ctx -> addMind(ctx, ctx.getSource().getPlayerOrException(),
                                DoubleArgumentType.getDouble(ctx, ARG_AMOUNT)))
                        .then(Commands.argument(ARG_PLAYER, EntityArgument.player())
                                .executes(ctx -> addMind(ctx, EntityArgument.getPlayer(ctx, ARG_PLAYER),
                                        DoubleArgumentType.getDouble(ctx, ARG_AMOUNT))))));
        mind.then(Commands.literal("set")
                .then(Commands.argument(ARG_LEVEL, StringArgumentType.word())
                        .suggests((ctx, builder) -> {
                            for (MindLevel level : MindLevel.values()) {
                                builder.suggest(level.id());
                            }
                            return builder.buildFuture();
                        })
                        .executes(ctx -> setMind(ctx, ctx.getSource().getPlayerOrException(),
                                StringArgumentType.getString(ctx, ARG_LEVEL)))
                        .then(Commands.argument(ARG_PLAYER, EntityArgument.player())
                                .executes(ctx -> setMind(ctx, EntityArgument.getPlayer(ctx, ARG_PLAYER),
                                        StringArgumentType.getString(ctx, ARG_LEVEL))))));
        return mind;
    }

    private static int getMind(CommandContext<CommandSourceStack> ctx, ServerPlayer target) {
        MindData data = MindService.getData(target);
        MindLevel level = MindService.getLevel(target);
        ctx.getSource().sendSuccess(() -> Component.translatable("command.win_beings.mind.get",
                target.getDisplayName(), Component.translatable(level.displayKey(RaceService.isNonHuman(target))),
                String.format(Locale.ROOT, "%.0f%%", data.progress() * 100.0F)), false);
        return 1;
    }

    private static int addMind(CommandContext<CommandSourceStack> ctx, ServerPlayer target, double amount) {
        int centi = (int) Math.round(amount * MindData.SCALE);
        MindService.addPoints(target, centi);
        MindLevel level = MindService.getLevel(target);
        ctx.getSource().sendSuccess(() -> Component.translatable("command.win_beings.mind.add.success",
                target.getDisplayName(), Component.translatable(level.displayKey(RaceService.isNonHuman(target)))), true);
        return 1;
    }

    private static int setMind(CommandContext<CommandSourceStack> ctx, ServerPlayer target, String rawLevel) {
        MindLevel level = MindLevel.byId(rawLevel);
        if (level == null) {
            ctx.getSource().sendFailure(Component.translatable("command.win_beings.mind.unknown_level",
                    rawLevel, String.join(", ", availableMindNames())));
            return 0;
        }
        MindService.setPoints(target, level.minPoints());
        MindLevel actual = MindService.getLevel(target);
        ctx.getSource().sendSuccess(() -> Component.translatable("command.win_beings.mind.set.success",
                target.getDisplayName(), Component.translatable(actual.displayKey(RaceService.isNonHuman(target)))), true);
        return 1;
    }

    private static List<String> availableMindNames() {
        List<String> names = new ArrayList<>();
        for (MindLevel level : MindLevel.values()) {
            names.add(level.id());
        }
        return names;
    }

    // ==================== 灵力命令 ====================

    private static LiteralArgumentBuilder<CommandSourceStack> buildSpiritCommand() {
        LiteralArgumentBuilder<CommandSourceStack> spirit = Commands.literal("spirit");
        spirit.then(Commands.literal("get")
                .executes(ctx -> getSpirit(ctx, ctx.getSource().getPlayerOrException()))
                .then(Commands.argument(ARG_PLAYER, EntityArgument.player())
                        .executes(ctx -> getSpirit(ctx, EntityArgument.getPlayer(ctx, ARG_PLAYER)))));
        spirit.then(Commands.literal("addlevel")
                .then(Commands.argument(ARG_LEVELS, IntegerArgumentType.integer(1))
                        .executes(ctx -> addSpiritLevel(ctx, ctx.getSource().getPlayerOrException(),
                                IntegerArgumentType.getInteger(ctx, ARG_LEVELS)))
                        .then(Commands.argument(ARG_PLAYER, EntityArgument.player())
                                .executes(ctx -> addSpiritLevel(ctx, EntityArgument.getPlayer(ctx, ARG_PLAYER),
                                        IntegerArgumentType.getInteger(ctx, ARG_LEVELS))))));
        spirit.then(Commands.literal("set")
                .then(Commands.argument(ARG_STAGE, StringArgumentType.word())
                        .suggests((ctx, builder) -> {
                            for (SpiritStage stage : SpiritStage.values()) {
                                builder.suggest(stage.id());
                            }
                            return builder.buildFuture();
                        })
                        .then(Commands.argument(ARG_LEVEL, IntegerArgumentType.integer(0))
                                .executes(ctx -> setSpirit(ctx, ctx.getSource().getPlayerOrException(),
                                        StringArgumentType.getString(ctx, ARG_STAGE),
                                        IntegerArgumentType.getInteger(ctx, ARG_LEVEL)))
                                .then(Commands.argument(ARG_PLAYER, EntityArgument.player())
                                        .executes(ctx -> setSpirit(ctx, EntityArgument.getPlayer(ctx, ARG_PLAYER),
                                                StringArgumentType.getString(ctx, ARG_STAGE),
                                                IntegerArgumentType.getInteger(ctx, ARG_LEVEL)))))));
        spirit.then(Commands.literal("form")
                .then(Commands.argument(ARG_ENABLED, BoolArgumentType.bool())
                        .executes(ctx -> setSpiritForm(ctx, ctx.getSource().getPlayerOrException(),
                                BoolArgumentType.getBool(ctx, ARG_ENABLED)))
                        .then(Commands.argument(ARG_PLAYER, EntityArgument.player())
                                .executes(ctx -> setSpiritForm(ctx, EntityArgument.getPlayer(ctx, ARG_PLAYER),
                                        BoolArgumentType.getBool(ctx, ARG_ENABLED))))));
        spirit.then(Commands.literal("mana")
                .then(Commands.literal("set")
                        .then(Commands.argument(ARG_AMOUNT, DoubleArgumentType.doubleArg(0.0))
                                .executes(ctx -> setMana(ctx, ctx.getSource().getPlayerOrException(),
                                        DoubleArgumentType.getDouble(ctx, ARG_AMOUNT)))
                                .then(Commands.argument(ARG_PLAYER, EntityArgument.player())
                                        .executes(ctx -> setMana(ctx, EntityArgument.getPlayer(ctx, ARG_PLAYER),
                                                DoubleArgumentType.getDouble(ctx, ARG_AMOUNT))))))
                .then(Commands.literal("add")
                        .then(Commands.argument(ARG_AMOUNT, DoubleArgumentType.doubleArg())
                                .executes(ctx -> addMana(ctx, ctx.getSource().getPlayerOrException(),
                                        DoubleArgumentType.getDouble(ctx, ARG_AMOUNT)))
                                .then(Commands.argument(ARG_PLAYER, EntityArgument.player())
                                        .executes(ctx -> addMana(ctx, EntityArgument.getPlayer(ctx, ARG_PLAYER),
                                                DoubleArgumentType.getDouble(ctx, ARG_AMOUNT)))))));
        return spirit;
    }

    private static int getSpirit(CommandContext<CommandSourceStack> ctx, ServerPlayer target) {
        SpiritData data = SpiritService.getData(target);
        SpiritStage stage = data.stage();
        boolean nonHuman = RaceService.isNonHuman(target);
        ctx.getSource().sendSuccess(() -> Component.translatable("command.win_beings.spirit.get",
                target.getDisplayName(), Component.translatable(stage.displayKey()),
                data.levelInStage(), data.totalLevel(nonHuman)), false);
        return 1;
    }

    private static int addSpiritLevel(CommandContext<CommandSourceStack> ctx, ServerPlayer target, int levels) {
        if (CollarEquipment.isSpiritLockerWorn(target)) {
            ctx.getSource().sendFailure(Component.translatable("message.win_beings.spirit.locked"));
            return 0;
        }
        SpiritService.addLevelProgress(target, levels);
        SpiritData data = SpiritService.getData(target);
        ctx.getSource().sendSuccess(() -> Component.translatable("command.win_beings.spirit.addlevel.success",
                target.getDisplayName(), levels, Component.translatable(data.stage().displayKey()),
                data.levelInStage()), true);
        return 1;
    }

    private static int setSpirit(CommandContext<CommandSourceStack> ctx, ServerPlayer target, String rawStage, int level) {
        SpiritStage stage = SpiritStage.byId(rawStage);
        if (stage == null) {
            ctx.getSource().sendFailure(Component.translatable("command.win_beings.spirit.unknown_stage",
                    rawStage, String.join(", ", availableSpiritNames())));
            return 0;
        }
        if (CollarEquipment.isSpiritLockerWorn(target)) {
            ctx.getSource().sendFailure(Component.translatable("message.win_beings.spirit.locked"));
            return 0;
        }
        if (!SpiritService.setStage(target, stage, level)) {
            ctx.getSource().sendFailure(Component.translatable("command.win_beings.spirit.set.invalid_race",
                    Component.translatable(stage.displayKey())));
            return 0;
        }
        SpiritData data = SpiritService.getData(target);
        ctx.getSource().sendSuccess(() -> Component.translatable("command.win_beings.spirit.set.success",
                target.getDisplayName(), Component.translatable(data.stage().displayKey()),
                data.levelInStage()), true);
        return 1;
    }

    private static int setSpiritForm(CommandContext<CommandSourceStack> ctx, ServerPlayer target, boolean enabled) {
        if (!SpiritService.setHumanForm(target, enabled)) {
            ctx.getSource().sendFailure(Component.translatable("message.win_beings.spirit.form_unavailable"));
            return 0;
        }
        ctx.getSource().sendSuccess(() -> Component.translatable("command.win_beings.spirit.form.success",
                target.getDisplayName(), Component.translatable(enabled
                        ? "message.win_beings.spirit.form_on"
                        : "message.win_beings.spirit.form_off")), true);
        return 1;
    }

    private static int setMana(CommandContext<CommandSourceStack> ctx, ServerPlayer target, double amount) {
        if (CollarEquipment.isSpiritLockerWorn(target)) {
            ctx.getSource().sendFailure(Component.translatable("message.win_beings.spirit.locked"));
            return 0;
        }
        SpiritMana.setMana(target, (float) amount);
        float current = SpiritMana.getMana(target);
        float max = SpiritMana.getMaxMana(target);
        ctx.getSource().sendSuccess(() -> Component.translatable("command.win_beings.spirit.mana.success",
                target.getDisplayName(),
                String.valueOf((int) current),
                String.valueOf((int) max)), true);
        return 1;
    }

    private static int addMana(CommandContext<CommandSourceStack> ctx, ServerPlayer target, double amount) {
        if (CollarEquipment.isSpiritLockerWorn(target)) {
            ctx.getSource().sendFailure(Component.translatable("message.win_beings.spirit.locked"));
            return 0;
        }
        SpiritMana.addMana(target, (float) amount);
        float current = SpiritMana.getMana(target);
        float max = SpiritMana.getMaxMana(target);
        ctx.getSource().sendSuccess(() -> Component.translatable("command.win_beings.spirit.mana.success",
                target.getDisplayName(),
                String.valueOf((int) current),
                String.valueOf((int) max)), true);
        return 1;
    }

    private static List<String> availableSpiritNames() {
        List<String> names = new ArrayList<>();
        for (SpiritStage stage : SpiritStage.values()) {
            names.add(stage.id());
        }
        return names;
    }

    // ==================== 灵力能力命令 ====================

    private static LiteralArgumentBuilder<CommandSourceStack> buildAbilityCommand() {
        LiteralArgumentBuilder<CommandSourceStack> ability = Commands.literal("ability");
        ability.then(Commands.literal("get")
                .executes(ctx -> getAbility(ctx, ctx.getSource().getPlayerOrException()))
                .then(Commands.argument(ARG_PLAYER, EntityArgument.player())
                        .executes(ctx -> getAbility(ctx, EntityArgument.getPlayer(ctx, ARG_PLAYER)))));
        ability.then(Commands.literal("grant")
                .then(Commands.argument(ARG_ABILITY, StringArgumentType.word())
                        .suggests((ctx, builder) -> {
                            for (SpiritAbility value : SpiritAbility.values()) {
                                builder.suggest(value.id());
                            }
                            for (AbilityElement element : AbilityElement.values()) {
                                builder.suggest(element.id());
                            }
                            return builder.buildFuture();
                        })
                        .executes(ctx -> grantAbility(ctx, ctx.getSource().getPlayerOrException(),
                                StringArgumentType.getString(ctx, ARG_ABILITY)))
                        .then(Commands.argument(ARG_PLAYER, EntityArgument.player())
                                .executes(ctx -> grantAbility(ctx, EntityArgument.getPlayer(ctx, ARG_PLAYER),
                                        StringArgumentType.getString(ctx, ARG_ABILITY))))));
        ability.then(Commands.literal("revoke")
                .then(Commands.argument(ARG_ABILITY, StringArgumentType.word())
                        .suggests((ctx, builder) -> {
                            for (SpiritAbility value : SpiritAbility.values()) {
                                builder.suggest(value.id());
                            }
                            return builder.buildFuture();
                        })
                        .executes(ctx -> revokeAbility(ctx, ctx.getSource().getPlayerOrException(),
                                StringArgumentType.getString(ctx, ARG_ABILITY)))
                        .then(Commands.argument(ARG_PLAYER, EntityArgument.player())
                                .executes(ctx -> revokeAbility(ctx, EntityArgument.getPlayer(ctx, ARG_PLAYER),
                                        StringArgumentType.getString(ctx, ARG_ABILITY))))));
        ability.then(Commands.literal("select")
                .then(Commands.argument(ARG_ABILITY, StringArgumentType.word())
                        .suggests((ctx, builder) -> {
                            for (SpiritAbility value : SpiritAbility.values()) {
                                if (value.active()) {
                                    builder.suggest(value.id());
                                }
                            }
                            return builder.buildFuture();
                        })
                        .executes(ctx -> selectAbility(ctx, ctx.getSource().getPlayerOrException(),
                                StringArgumentType.getString(ctx, ARG_ABILITY)))
                        .then(Commands.argument(ARG_PLAYER, EntityArgument.player())
                                .executes(ctx -> selectAbility(ctx, EntityArgument.getPlayer(ctx, ARG_PLAYER),
                                        StringArgumentType.getString(ctx, ARG_ABILITY))))));
        ability.then(Commands.literal("reset")
                .executes(ctx -> resetAbility(ctx, ctx.getSource().getPlayerOrException()))
                .then(Commands.argument(ARG_PLAYER, EntityArgument.player())
                        .executes(ctx -> resetAbility(ctx, EntityArgument.getPlayer(ctx, ARG_PLAYER)))));
        return ability;
    }

    private static int getAbility(CommandContext<CommandSourceStack> ctx, ServerPlayer target) {
        List<SpiritAbility> owned = AbilityService.ownedAbilities(target);
        Component ownedText = owned.isEmpty()
                ? Component.translatable("command.win_beings.ability.none")
                : AbilityService.joinAbilityNames(owned);
        SpiritAbility selected = AbilityService.selectedAbility(target);
        Component selectedText = selected == null
                ? Component.translatable("command.win_beings.ability.none")
                : Component.translatable(selected.nameKey());
        ctx.getSource().sendSuccess(() -> Component.translatable("command.win_beings.ability.get",
                target.getDisplayName(), ownedText, selectedText), false);
        return 1;
    }

    private static int grantAbility(CommandContext<CommandSourceStack> ctx, ServerPlayer target, String raw) {
        SpiritAbility ability = SpiritAbility.byId(raw);
        if (ability != null) {
            if (!AbilityService.grant(target, ability)) {
                ctx.getSource().sendSuccess(() -> Component.translatable("command.win_beings.ability.grant.already",
                        target.getDisplayName(), Component.translatable(ability.nameKey())), false);
                return 1;
            }
            ctx.getSource().sendSuccess(() -> Component.translatable("command.win_beings.ability.grant.success",
                    target.getDisplayName(), Component.translatable(ability.nameKey())), true);
            return 1;
        }
        AbilityElement element = AbilityElement.byId(raw);
        if (element == null) {
            ctx.getSource().sendFailure(Component.translatable("command.win_beings.ability.unknown",
                    raw, String.join(", ", availableAbilityNames())));
            return 0;
        }
        List<SpiritAbility> gained = AbilityService.grantElement(target, element);
        if (gained.isEmpty()) {
            ctx.getSource().sendFailure(Component.translatable("command.win_beings.ability.element.none",
                    Component.translatable(element.displayKey())));
            return 0;
        }
        Component names = AbilityService.joinAbilityNames(gained);
        ctx.getSource().sendSuccess(() -> Component.translatable("command.win_beings.ability.grant_element.success",
                target.getDisplayName(), Component.translatable(element.displayKey()), names), true);
        return 1;
    }

    private static int revokeAbility(CommandContext<CommandSourceStack> ctx, ServerPlayer target, String raw) {
        SpiritAbility ability = SpiritAbility.byId(raw);
        if (ability == null) {
            ctx.getSource().sendFailure(Component.translatable("command.win_beings.ability.unknown",
                    raw, String.join(", ", availableAbilityNames())));
            return 0;
        }
        if (!AbilityService.revoke(target, ability)) {
            ctx.getSource().sendFailure(Component.translatable("command.win_beings.ability.not_owned",
                    target.getDisplayName(), Component.translatable(ability.nameKey())));
            return 0;
        }
        ctx.getSource().sendSuccess(() -> Component.translatable("command.win_beings.ability.revoke.success",
                target.getDisplayName(), Component.translatable(ability.nameKey())), true);
        return 1;
    }

    private static int selectAbility(CommandContext<CommandSourceStack> ctx, ServerPlayer target, String raw) {
        SpiritAbility ability = SpiritAbility.byId(raw);
        if (ability == null) {
            ctx.getSource().sendFailure(Component.translatable("command.win_beings.ability.unknown",
                    raw, String.join(", ", availableAbilityNames())));
            return 0;
        }
        if (!AbilityService.setSelected(target, ability)) {
            ctx.getSource().sendFailure(Component.translatable("command.win_beings.ability.select.unavailable",
                    target.getDisplayName(), Component.translatable(ability.nameKey())));
            return 0;
        }
        ctx.getSource().sendSuccess(() -> Component.translatable("command.win_beings.ability.select.success",
                target.getDisplayName(), Component.translatable(ability.nameKey())), false);
        return 1;
    }

    private static int resetAbility(CommandContext<CommandSourceStack> ctx, ServerPlayer target) {
        AbilityService.reset(target);
        ctx.getSource().sendSuccess(() -> Component.translatable("command.win_beings.ability.reset.success",
                target.getDisplayName()), true);
        return 1;
    }

    private static List<String> availableAbilityNames() {
        List<String> names = new ArrayList<>();
        for (SpiritAbility value : SpiritAbility.values()) {
            names.add(value.id());
        }
        return names;
    }

    // ==================== 外观命令 ====================

    private static LiteralArgumentBuilder<CommandSourceStack> buildColorCommand() {
        return Commands.literal("color")
                .executes(ctx -> openAppearance(ctx, ctx.getSource().getPlayerOrException()))
                .then(Commands.argument(ARG_PLAYER, EntityArgument.player())
                        .executes(ctx -> openAppearance(ctx, EntityArgument.getPlayer(ctx, ARG_PLAYER))));
    }

    private static int openAppearance(CommandContext<CommandSourceStack> ctx, ServerPlayer target) {
        if (!RaceService.isNonHuman(target)) {
            ctx.getSource().sendFailure(Component.translatable("command.win_beings.color.unavailable"));
            return 0;
        }
        AppearanceService.openAppearance(target);
        ctx.getSource().sendSuccess(() -> Component.translatable("command.win_beings.color.opened", target.getDisplayName()), false);
        return 1;
    }

    // ==================== 种族命令 ====================

    private static int openGui(CommandContext<CommandSourceStack> ctx, ServerPlayer target) {
        RaceService.openRaceSelection(target);
        ctx.getSource().sendSuccess(() -> Component.translatable("command.win_beings.origin.gui.opened", target.getDisplayName()), false);
        return 1;
    }

    private static int setRace(CommandContext<CommandSourceStack> ctx, ServerPlayer target, String rawRace) {
        ResourceLocation raceId = parseRaceId(rawRace);
        Race race = RaceRegistry.get(raceId);
        if (race == null) {
            ctx.getSource().sendFailure(Component.translatable("command.win_beings.origin.set.unknown_race",
                    rawRace, String.join(", ", availableRaceNames())));
            return 0;
        }
        RaceService.setRace(target, raceId);
        ctx.getSource().sendSuccess(() -> Component.translatable("command.win_beings.origin.set.success",
                target.getDisplayName(), Component.translatable(race.nameKey())), true);
        return 1;
    }

    private static int getRace(CommandContext<CommandSourceStack> ctx, ServerPlayer target) {
        Race race = RaceService.getRace(target);
        if (race == null) {
            ctx.getSource().sendSuccess(() -> Component.translatable("command.win_beings.origin.get.none", target.getDisplayName()), false);
            return 0;
        }
        ctx.getSource().sendSuccess(() -> Component.translatable("command.win_beings.origin.get",
                target.getDisplayName(), Component.translatable(race.nameKey()), race.id().toString()), false);
        for (String traitKey : race.traitKeys()) {
            ctx.getSource().sendSuccess(() -> Component.literal("· ").append(Component.translatable(traitKey)), false);
        }
        return 1;
    }

    private static ResourceLocation parseRaceId(String raw) {
        if (raw == null || raw.isEmpty()) {
            return null;
        }
        return ResourceLocation.tryParse(raw.contains(":") ? raw : WinBeings.MODID + ":" + raw);
    }

    private static List<String> availableRaceNames() {
        List<String> names = new ArrayList<>();
        for (Race race : RaceRegistry.all()) {
            names.add(race.id().getPath());
        }
        return names;
    }

    private WBCommands() {
    }
}
