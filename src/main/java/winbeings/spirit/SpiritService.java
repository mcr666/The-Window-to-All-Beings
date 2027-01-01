package winbeings.spirit;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;

import winbeings.ability.AbilityService;
import winbeings.config.WBServerConfig;
import winbeings.item.CollarEquipment;
import winbeings.mind.MindLevel;
import winbeings.mind.MindService;
import winbeings.network.SyncSpiritPayload;
import winbeings.race.RaceService;
import winbeings.registry.WBAttachments;
import winbeings.registry.WBMobEffects;
import winbeings.review.ReviewNotifier;

/**
 * 灵力（修为）服务：阶段/等级升级、修炼累积、阶段效果与同步。
 */
public final class SpiritService {
    private static final Map<Integer, SpiritData> CLIENT_SPIRIT = new ConcurrentHashMap<>();

    private SpiritService() {
    }

    public static SpiritData getData(Player player) {
        if (player.level().isClientSide) {
            SpiritData cached = CLIENT_SPIRIT.get(player.getId());
            if (cached != null) {
                return cached;
            }
            return SpiritData.defaultFor(RaceService.isNonHuman(player));
        }
        SpiritData data = player.getExistingDataOrNull(WBAttachments.SPIRIT);
        if (data == null) {
            return SpiritData.defaultFor(RaceService.isNonHuman(player));
        }
        return data;
    }

    public static SpiritStage getStage(Player player) {
        return getData(player).stage();
    }

    public static boolean isHumanForm(Player player) {
        SpiritData data = getData(player);
        return data.humanForm()
                && data.stage().ordinal() >= SpiritStage.YAOGUAI.ordinal()
                && RaceService.isNonHuman(player);
    }

    /** 是否具备修炼资格：灵力阶段已开放修炼，且智力达到简单及以上（实际累积还需“修炼”状态）。 */
    public static boolean canCultivate(Player player) {
        SpiritData data = getData(player);
        SpiritStage stage = data.stage();
        boolean nonHuman = RaceService.isNonHuman(player);
        if (stage == SpiritStage.MORTAL || !stage.allows(nonHuman)) {
            return false;
        }
        return MindService.permits(player, MindLevel.SIMPLE);
    }

    /**
     * 低智力妖精（非人类且智力未达灵智）：修炼进度可以攒满，但只能停留在初心 lv.1，
     * 不能升级、突破到妖兽，智力降回灵智以下时也会被收回初心 lv.1。
     */
    public static boolean isCultivationCapped(Player player) {
        return RaceService.isNonHuman(player) && !MindService.getLevel(player).permits(MindLevel.WISE);
    }

    /** 若当前阶段/等级/进度超过低智力妖精上限，则收回到初心 lv.1（进度保留并封顶到初心每级所需）。 */
    public static boolean enforceCultivationCap(ServerPlayer player) {
        if (!isCultivationCapped(player)) {
            return false;
        }
        SpiritData data = getData(player);
        int required = WBServerConfig.spiritXpPerLevel(SpiritStage.BEGINNER);
        int progress = data.cultivationProgress();
        if (required > 0 && progress > required) {
            progress = required;
        }
        boolean exceeded = data.stage() != SpiritStage.BEGINNER
                || data.levelInStage() != 1
                || data.humanForm()
                || progress != data.cultivationProgress();
        if (!exceeded) {
            return false;
        }
        setData(player, new SpiritData(SpiritStage.BEGINNER.id(), 1, progress, false, data.currentMana()));
        return true;
    }

    public static void resetForRace(ServerPlayer player, boolean nonHuman) {
        setData(player, SpiritData.defaultFor(nonHuman));
    }

    /** 登录时校正阶段/等级，使其与当前种族匹配。 */
    public static void ensureValid(ServerPlayer player) {
        boolean nonHuman = RaceService.isNonHuman(player);
        SpiritData data = getData(player);
        if (player.getExistingDataOrNull(WBAttachments.SPIRIT) == null) {
            setData(player, data);
            return;
        }
        SpiritStage stage = data.stage();
        boolean validStage = stage.allows(nonHuman) && (stage != SpiritStage.MORTAL || !nonHuman);
        if (!validStage) {
            resetForRace(player, nonHuman);
            return;
        }
        int level = data.levelInStage();
        if (stage == SpiritStage.MORTAL) {
            level = 0;
        } else {
            level = Math.max(1, level);
            if (!stage.unlimited()) {
                level = Math.min(level, stage.maxLevel());
            }
        }
        int progress = data.cultivationProgress();
        if (isCultivationCapped(player)) {
            stage = SpiritStage.BEGINNER;
            level = 1;
            int required = WBServerConfig.spiritXpPerLevel(SpiritStage.BEGINNER);
            if (required > 0 && progress > required) {
                progress = required;
            }
        }
        boolean humanForm = data.humanForm() && nonHuman && stage.ordinal() >= SpiritStage.YAOGUAI.ordinal();
        float maxMana = SpiritMana.maxMana(data, nonHuman);
        float mana = data.currentMana() < 0.0F ? maxMana : Math.min(data.currentMana(), maxMana);
        if (stage != data.stage() || level != data.levelInStage() || progress != data.cultivationProgress()
                || humanForm != data.humanForm() || mana != data.currentMana()) {
            setData(player, new SpiritData(stage.id(), level, progress, humanForm, mana));
        } else {
            applyStageEffects(player);
            syncAll(player);
            SpiritMana.sync(player);
        }
    }

    public static void tickCultivation(ServerPlayer player) {
        if (CollarEquipment.isSpiritLockerWorn(player)) {
            return;
        }
        if (!canCultivate(player) || !player.hasEffect(WBMobEffects.CULTIVATION)) {
            return;
        }
        SpiritData data = getData(player);
        int required = WBServerConfig.spiritXpPerLevel(data.stage());
        if (required <= 0) {
            return;
        }
        if (player.experienceLevel <= 0 && player.experienceProgress <= 0.0F) {
            return;
        }
        boolean capped = isCultivationCapped(player);
        if (capped && data.cultivationProgress() >= required) {
            return;
        }
        player.giveExperiencePoints(-1);
        int progress = data.cultivationProgress() + 1;
        if (progress >= required && !capped) {
            addLevelProgress(player, 1);
        } else {
            if (capped) {
                progress = Math.min(progress, required);
            }
            player.setData(WBAttachments.SPIRIT,
                    new SpiritData(data.stageId(), data.levelInStage(), progress, data.humanForm(), data.currentMana()));
            sendSpiritTo(player, player);
        }
    }

    public static void addLevelProgress(ServerPlayer player, int levels) {
        if (levels <= 0 || CollarEquipment.isSpiritLockerWorn(player)) {
            return;
        }
        if (isCultivationCapped(player)) {
            enforceCultivationCap(player);
            return;
        }
        boolean nonHuman = RaceService.isNonHuman(player);
        SpiritData data = getData(player);
        SpiritStage startStage = data.stage();
        SpiritStage stage = startStage;
        int level = data.levelInStage();
        for (int i = 0; i < levels; i++) {
            if (stage.unlimited() || level < stage.maxLevel()) {
                level++;
            } else {
                SpiritStage next = stage.nextFor(nonHuman);
                if (next == null) {
                    break;
                }
                stage = next;
                level = 1;
            }
        }
        boolean humanForm = data.humanForm() && nonHuman && stage.ordinal() >= SpiritStage.YAOGUAI.ordinal();
        setData(player, new SpiritData(stage.id(), level, 0, humanForm, data.currentMana()));
        boolean breakthrough = stage != startStage;
        player.displayClientMessage(Component.translatable(
                breakthrough ? "message.win_beings.spirit.breakthrough" : "message.win_beings.spirit.level_up",
                Component.translatable(stage.displayKey()), level), true);
        ReviewNotifier.notifyIfChanged(player);
    }

    public static boolean setStage(ServerPlayer player, SpiritStage stage, int level) {
        boolean nonHuman = RaceService.isNonHuman(player);
        if (stage == null || !stage.allows(nonHuman)) {
            return false;
        }
        if (stage == SpiritStage.MORTAL) {
            level = 0;
        } else {
            level = Math.max(1, level);
            if (!stage.unlimited()) {
                level = Math.min(level, stage.maxLevel());
            }
        }
        if (isCultivationCapped(player) && (stage != SpiritStage.BEGINNER || level != 1)) {
            return false;
        }
        SpiritData data = getData(player);
        if (CollarEquipment.isSpiritLockerWorn(player)
                && (data.stage() != stage || data.levelInStage() != level)) {
            return false;
        }
        boolean humanForm = data.humanForm() && nonHuman && stage.ordinal() >= SpiritStage.YAOGUAI.ordinal();
        setData(player, new SpiritData(stage.id(), level, 0, humanForm, data.currentMana()));
        ReviewNotifier.notifyIfChanged(player);
        return true;
    }

    /**
     * 直接增加修为点数（如拾取“灵”实体）。不可修炼或佩戴缚灵项圈时返回 false 且不改变数据。
     * 累积达到每级所需时自动升级，剩余点数保留。
     */
    public static boolean addCultivation(ServerPlayer player, int amount) {
        if (amount <= 0 || CollarEquipment.isSpiritLockerWorn(player) || !canCultivate(player)) {
            return false;
        }
        if (isCultivationCapped(player)) {
            enforceCultivationCap(player);
            SpiritData cappedData = getData(player);
            int capRequired = WBServerConfig.spiritXpPerLevel(SpiritStage.BEGINNER);
            if (capRequired <= 0 || cappedData.cultivationProgress() >= capRequired) {
                return false;
            }
            int progress = Math.min(capRequired, cappedData.cultivationProgress() + amount);
            player.setData(WBAttachments.SPIRIT,
                    new SpiritData(cappedData.stageId(), cappedData.levelInStage(), progress,
                            cappedData.humanForm(), cappedData.currentMana()));
            sendSpiritTo(player, player);
            return true;
        }
        boolean nonHuman = RaceService.isNonHuman(player);
        SpiritData data = getData(player);
        SpiritStage startStage = data.stage();
        SpiritStage stage = startStage;
        int level = data.levelInStage();
        int progress = data.cultivationProgress() + amount;
        boolean leveled = false;
        int required = WBServerConfig.spiritXpPerLevel(stage);
        while (required > 0 && progress >= required) {
            if (stage.unlimited() || level < stage.maxLevel()) {
                level++;
            } else {
                SpiritStage next = stage.nextFor(nonHuman);
                if (next == null) {
                    break;
                }
                stage = next;
                level = 1;
            }
            progress -= required;
            leveled = true;
            required = WBServerConfig.spiritXpPerLevel(stage);
        }
        if (!leveled) {
            player.setData(WBAttachments.SPIRIT,
                    new SpiritData(data.stageId(), data.levelInStage(), progress, data.humanForm(), data.currentMana()));
            sendSpiritTo(player, player);
            return true;
        }
        boolean humanForm = data.humanForm() && nonHuman && stage.ordinal() >= SpiritStage.YAOGUAI.ordinal();
        setData(player, new SpiritData(stage.id(), level, progress, humanForm, data.currentMana()));
        boolean breakthrough = stage != startStage;
        player.displayClientMessage(Component.translatable(
                breakthrough ? "message.win_beings.spirit.breakthrough" : "message.win_beings.spirit.level_up",
                Component.translatable(stage.displayKey()), level), true);
        ReviewNotifier.notifyIfChanged(player);
        return true;
    }

    public static boolean setHumanForm(ServerPlayer player, boolean form) {
        boolean nonHuman = RaceService.isNonHuman(player);
        SpiritData data = getData(player);
        if (!nonHuman || data.stage().ordinal() < SpiritStage.YAOGUAI.ordinal()) {
            return false;
        }
        if (data.humanForm() == form) {
            return true;
        }
        setData(player, new SpiritData(data.stageId(), data.levelInStage(), data.cultivationProgress(), form, data.currentMana()));
        player.displayClientMessage(Component.translatable(
                form ? "message.win_beings.spirit.form_on" : "message.win_beings.spirit.form_off"), true);
        return true;
    }

    public static void setData(ServerPlayer player, SpiritData data) {
        boolean nonHuman = RaceService.isNonHuman(player);
        float maxMana = SpiritMana.maxMana(data, nonHuman);
        float mana = data.currentMana() < 0.0F ? maxMana : Math.min(data.currentMana(), maxMana);
        if (CollarEquipment.isSpiritLockerWorn(player)) {
            mana = 0.0F;
        }
        SpiritData normalized = mana == data.currentMana() ? data : data.withCurrentMana(mana);
        player.setData(WBAttachments.SPIRIT, normalized);
        applyStageEffects(player);
        broadcastSpirit(player);
        SpiritMana.sync(player);
    }

    public static void applyStageEffects(ServerPlayer player) {
        RaceService.applyAttributes(player);
        player.refreshDimensions();
        if (player.containerMenu != null) {
            player.containerMenu.broadcastChanges();
        }
        AbilityService.ensureEntitlement(player);
    }

    public static void broadcastSpirit(ServerPlayer subject) {
        if (subject.getServer() == null) {
            return;
        }
        for (ServerPlayer online : subject.getServer().getPlayerList().getPlayers()) {
            sendSpiritTo(online, subject);
        }
    }

    public static void sendSpiritTo(ServerPlayer target, ServerPlayer subject) {
        SpiritData data = getData(subject);
        PacketDistributor.sendToPlayer(target, new SyncSpiritPayload(subject.getId(), data.stageId(),
                data.levelInStage(), data.cultivationProgress(), data.humanForm()));
    }

    public static void syncAll(ServerPlayer subject) {
        broadcastSpirit(subject);
    }

    /** 记录客户端灵力缓存；返回阶段/等级/化形是否变化（需要刷新实体维度）。 */
    public static boolean rememberClientSpirit(int entityId, String stageId, int levelInStage,
                                               int cultivationProgress, boolean humanForm) {
        SpiritData previous = CLIENT_SPIRIT.get(entityId);
        float mana = previous == null ? -1.0F : previous.currentMana();
        boolean visualChanged = previous == null
                || !previous.stageId().equals(stageId)
                || previous.levelInStage() != levelInStage
                || previous.humanForm() != humanForm;
        CLIENT_SPIRIT.put(entityId, new SpiritData(stageId, levelInStage, cultivationProgress, humanForm, mana));
        return visualChanged;
    }
}
