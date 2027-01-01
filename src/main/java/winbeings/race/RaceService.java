package winbeings.race;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.tags.TagKey;
import net.neoforged.neoforge.network.PacketDistributor;

import winbeings.WinBeings;
import winbeings.ability.AbilityService;
import winbeings.appearance.AppearanceService;
import winbeings.attachment.RaceData;
import winbeings.config.WBServerConfig;
import winbeings.mind.MindLevel;
import winbeings.mind.MindService;
import winbeings.network.OpenRaceGuiPayload;
import winbeings.network.SyncRacePayload;
import winbeings.registry.WBAttachments;
import winbeings.review.ReviewNotifier;
import winbeings.spirit.SpiritService;
import winbeings.spirit.SpiritStage;

/**
 * 种族服务：数据读写、属性应用、食性判定、客户端同步缓存。
 */
public final class RaceService {
    public static final ResourceLocation MOD_BLOCK_REACH = ResourceLocation.fromNamespaceAndPath(WinBeings.MODID, "race/block_reach");
    public static final ResourceLocation MOD_ENTITY_REACH = ResourceLocation.fromNamespaceAndPath(WinBeings.MODID, "race/entity_reach");
    public static final ResourceLocation MOD_ATTACK_DAMAGE = ResourceLocation.fromNamespaceAndPath(WinBeings.MODID, "race/attack_damage");
    public static final ResourceLocation MOD_SCALE = ResourceLocation.fromNamespaceAndPath(WinBeings.MODID, "race/scale");
    public static final ResourceLocation MOD_SIZE_HEALTH = ResourceLocation.fromNamespaceAndPath(WinBeings.MODID, "appearance/size_health");

    public static final TagKey<Item> DIET_MEAT = TagKey.create(net.minecraft.core.registries.Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath(WinBeings.MODID, "diet/meat"));
    public static final TagKey<Item> DIET_PLANT = TagKey.create(net.minecraft.core.registries.Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath(WinBeings.MODID, "diet/plant"));

    /** 客户端缓存的玩家种族（实体 id -> 种族 id） */
    private static final Map<Integer, ResourceLocation> CLIENT_RACES = new ConcurrentHashMap<>();
    /** 通过命令打开种族选择界面时，允许该玩家在已有种族的情况下重新选择一次 */
    private static final Set<UUID> RESELECT_ALLOWED = ConcurrentHashMap.newKeySet();

    private RaceService() {
    }

    public static Race getRace(Entity entity) {
        if (!(entity instanceof Player player)) {
            return null;
        }
        if (player.level().isClientSide) {
            return RaceRegistry.get(CLIENT_RACES.get(player.getId()));
        }
        if (!player.hasData(WBAttachments.RACE)) {
            return null;
        }
        return RaceRegistry.get(player.getData(WBAttachments.RACE).race());
    }

    public static boolean isChosen(Player player) {
        return getRace(player) != null;
    }

    public static boolean isFox(Entity entity) {
        return getRace(entity) == RaceRegistry.FOX;
    }

    /** 是否以狐族兽身外观/尺寸渲染（妖精阶段化形为人时返回 false）。 */
    public static boolean isFoxForm(Entity entity) {
        return isFox(entity) && !(entity instanceof Player player && SpiritService.isHumanForm(player));
    }

    public static boolean isNonHuman(Entity entity) {
        Race race = getRace(entity);
        return race != null && race.traits().nonHuman();
    }

    /**
     * 是否被人类 NPC（村民、铁傀儡）视为威胁：
     * 非人类、未化形且智力低于灵智时被视为野兽。
     */
    public static boolean isHuntedByHumans(Entity entity) {
        Race race = getRace(entity);
        if (race == null || !race.traits().fearedByHumans()) {
            return false;
        }
        if (!(entity instanceof Player player)) {
            return false;
        }
        if (SpiritService.isHumanForm(player)) {
            return false;
        }
        return MindService.getLevel(player).ordinal() < MindLevel.WISE.ordinal();
    }

    /** 服务端：玩家确认选择种族。只能选择一次；通过命令打开选择界面时允许重选一次。 */
    public static void choose(ServerPlayer player, ResourceLocation raceId) {
        if (RaceRegistry.get(raceId) == null) {
            return;
        }
        if (getRace(player) != null && !RESELECT_ALLOWED.remove(player.getUUID())) {
            return;
        }
        RESELECT_ALLOWED.remove(player.getUUID());
        setRace(player, raceId);
        if (RaceRegistry.get(raceId).traits().nonHuman()) {
            AppearanceService.openAppearance(player);
        }
    }

    /** 服务端：直接设置种族（命令强制设置时可覆盖已有种族）。 */
    public static void setRace(ServerPlayer player, ResourceLocation raceId) {
        Race race = RaceRegistry.get(raceId);
        if (race == null) {
            return;
        }
        player.setData(WBAttachments.RACE, new RaceData(raceId));
        boolean nonHuman = race.traits().nonHuman();
        MindService.resetForRace(player, nonHuman);
        AbilityService.resetForRace(player);
        SpiritService.resetForRace(player, nonHuman);
        applyAttributes(player);
        ArmorRules.enforce(player);
        player.refreshDimensions();
        broadcastRace(player);
        AppearanceService.broadcastAppearance(player);
        if (player.containerMenu != null) {
            player.containerMenu.broadcastChanges();
        }
        ReviewNotifier.notifyIfChanged(player);
    }

    /** 服务端：为玩家打开种族选择界面，并允许其重新选择一次。 */
    public static void openRaceSelection(ServerPlayer player) {
        RESELECT_ALLOWED.add(player.getUUID());
        PacketDistributor.sendToPlayer(player, OpenRaceGuiPayload.INSTANCE);
    }

    /** 依据当前种族、灵力阶段与化形状态重新应用属性修饰符（幂等）。 */
    public static void applyAttributes(Player player) {
        removeModifiers(player);
        Race race = getRace(player);
        if (race == null) {
            return;
        }
        double block = effectiveBlockInteractionRange(player, race);
        double entity = effectiveEntityInteractionRange(player, race);
        double attack = effectiveAttackDamageBonus(player, race);
        double scale = effectiveScale(player, race);
        double sizeMultiplier = effectiveSizeMultiplier(player, race);
        if (block > 0.0D) {
            setAbsolute(player, Attributes.BLOCK_INTERACTION_RANGE, MOD_BLOCK_REACH, block);
        }
        if (entity > 0.0D) {
            setAbsolute(player, Attributes.ENTITY_INTERACTION_RANGE, MOD_ENTITY_REACH, entity);
        }
        if (attack != 0.0D) {
            AttributeInstance instance = player.getAttribute(Attributes.ATTACK_DAMAGE);
            if (instance != null) {
                instance.addTransientModifier(new AttributeModifier(MOD_ATTACK_DAMAGE, attack, AttributeModifier.Operation.ADD_VALUE));
            }
        }
        if (scale != 1.0D) {
            setAbsolute(player, Attributes.SCALE, MOD_SCALE, scale);
        }
        if (sizeMultiplier != 1.0D) {
            AttributeInstance instance = player.getAttribute(Attributes.MAX_HEALTH);
            if (instance != null) {
                instance.addTransientModifier(new AttributeModifier(MOD_SIZE_HEALTH,
                        sizeMultiplier - 1.0D, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
            }
        }
        if (!player.level().isClientSide && player.getHealth() > player.getMaxHealth()) {
            player.setHealth(player.getMaxHealth());
        }
    }

    /** 属性修饰符缺失或数值不符时补应用（每 tick 校验用，避免重复增删）。 */
    public static void applyAttributesIfMissing(Player player) {
        Race race = getRace(player);
        if (race == null) {
            return;
        }
        double block = effectiveBlockInteractionRange(player, race);
        double entity = effectiveEntityInteractionRange(player, race);
        double attack = effectiveAttackDamageBonus(player, race);
        double scale = effectiveScale(player, race);
        double sizeMultiplier = effectiveSizeMultiplier(player, race);
        boolean ok = absoluteMatches(player, Attributes.BLOCK_INTERACTION_RANGE, MOD_BLOCK_REACH, block)
                && absoluteMatches(player, Attributes.ENTITY_INTERACTION_RANGE, MOD_ENTITY_REACH, entity)
                && bonusMatches(player, Attributes.ATTACK_DAMAGE, MOD_ATTACK_DAMAGE, attack)
                && absoluteMatches(player, Attributes.SCALE, MOD_SCALE, scale)
                && healthMatches(player, sizeMultiplier);
        if (!ok) {
            applyAttributes(player);
            player.refreshDimensions();
        }
    }

    private static boolean healthMatches(Player player, double sizeMultiplier) {
        AttributeInstance instance = player.getAttribute(Attributes.MAX_HEALTH);
        if (instance == null) {
            return true;
        }
        AttributeModifier modifier = instance.getModifier(MOD_SIZE_HEALTH);
        double expected = sizeMultiplier - 1.0D;
        if (Math.abs(expected) < 1.0E-6D) {
            return modifier == null;
        }
        return modifier != null && Math.abs(modifier.amount() - expected) < 1.0E-6D;
    }

    private static double effectiveBlockInteractionRange(Player player, Race race) {
        RaceTraits traits = race.traits();
        if (!traits.nonHuman() || !WBServerConfig.enableReachModification()) {
            return 0.0D;
        }
        if (SpiritService.isHumanForm(player)) {
            return 0.0D;
        }
        SpiritStage stage = SpiritService.getStage(player);
        if (stage == SpiritStage.BEAST) {
            return 3.0D;
        }
        if (stage.ordinal() >= SpiritStage.YAOGUAI.ordinal()) {
            return 0.0D;
        }
        return traits.blockInteractionRange();
    }

    private static double effectiveEntityInteractionRange(Player player, Race race) {
        RaceTraits traits = race.traits();
        if (!traits.nonHuman() || !WBServerConfig.enableReachModification()) {
            return 0.0D;
        }
        if (SpiritService.isHumanForm(player)) {
            return 0.0D;
        }
        SpiritStage stage = SpiritService.getStage(player);
        if (stage == SpiritStage.BEAST) {
            return 3.0D;
        }
        if (stage.ordinal() >= SpiritStage.YAOGUAI.ordinal()) {
            return 0.0D;
        }
        return traits.entityInteractionRange();
    }

    private static double effectiveAttackDamageBonus(Player player, Race race) {
        RaceTraits traits = race.traits();
        if (traits.nonHuman() && SpiritService.isHumanForm(player)) {
            return 0.0D;
        }
        return traits.attackDamageBonus();
    }

    private static double effectiveScale(Player player, Race race) {
        RaceTraits traits = race.traits();
        if (traits.nonHuman() && SpiritService.isHumanForm(player)) {
            return 1.0D;
        }
        double scale = traits.scale();
        if (traits.nonHuman() && WBServerConfig.allowBodySizeAdjustment()) {
            scale *= AppearanceService.getAppearance(player).sizeScale();
        }
        return scale;
    }

    /** 体型对生命值的倍率：仅非人类兽身形态且允许调整体型时生效。 */
    private static double effectiveSizeMultiplier(Player player, Race race) {
        RaceTraits traits = race.traits();
        if (!traits.nonHuman() || SpiritService.isHumanForm(player) || !WBServerConfig.allowBodySizeAdjustment()) {
            return 1.0D;
        }
        return AppearanceService.getAppearance(player).sizeScale();
    }

    private static boolean absoluteMatches(Player player, Holder<Attribute> attribute, ResourceLocation modifierId, double target) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) {
            return true;
        }
        AttributeModifier modifier = instance.getModifier(modifierId);
        if (target <= 0.0D) {
            return modifier == null;
        }
        return modifier != null && Math.abs(modifier.amount() - (target - instance.getBaseValue())) < 1.0E-6D;
    }

    private static boolean bonusMatches(Player player, Holder<Attribute> attribute, ResourceLocation modifierId, double bonus) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) {
            return true;
        }
        AttributeModifier modifier = instance.getModifier(modifierId);
        if (bonus == 0.0D) {
            return modifier == null;
        }
        return modifier != null && Math.abs(modifier.amount() - bonus) < 1.0E-6D;
    }

    private static void setAbsolute(Player player, Holder<Attribute> attribute, ResourceLocation modifierId, double target) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) {
            return;
        }
        instance.addTransientModifier(new AttributeModifier(modifierId, target - instance.getBaseValue(), AttributeModifier.Operation.ADD_VALUE));
    }

    public static void removeModifiers(Player player) {
        removeModifier(player, Attributes.BLOCK_INTERACTION_RANGE, MOD_BLOCK_REACH);
        removeModifier(player, Attributes.ENTITY_INTERACTION_RANGE, MOD_ENTITY_REACH);
        removeModifier(player, Attributes.ATTACK_DAMAGE, MOD_ATTACK_DAMAGE);
        removeModifier(player, Attributes.SCALE, MOD_SCALE);
        removeModifier(player, Attributes.MAX_HEALTH, MOD_SIZE_HEALTH);
    }

    private static void removeModifier(Player player, Holder<Attribute> attribute, ResourceLocation modifierId) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance != null) {
            instance.removeModifier(modifierId);
        }
    }

    /** 当前生效的食性标签；化形成人身或人类返回 null（按杂食/人类食性处理）。 */
    public static String effectiveDietTag(Player player) {
        Race race = getRace(player);
        if (race == null || !race.traits().nonHuman() || race.traits().dietTag() == null) {
            return null;
        }
        if (SpiritService.isHumanForm(player)) {
            return null;
        }
        return race.traits().dietTag();
    }

    /**
     * 食性倍率：定义在食性标签内的偏好食物 ×1.5，定义在植物类（不合食性）×0.5，
     * 未定义的食物不改变数值。
     */
    public static float foodMultiplier(Player player, ItemStack stack) {
        String dietTag = effectiveDietTag(player);
        if (dietTag == null) {
            return 1.0F;
        }
        if ("meat".equals(dietTag)) {
            if (stack.is(DIET_MEAT)) {
                return 1.5F;
            }
            if (stack.is(DIET_PLANT)) {
                return 0.5F;
            }
            return 1.0F;
        }
        return 1.0F;
    }

    /** 食物是否符合当前食性（用于低智力下的“吃的/不太能吃的”描述）。 */
    public static boolean isFoodTasty(Player player, ItemStack stack) {
        return foodMultiplier(player, stack) >= 1.0F;
    }

    // ==================== 客户端同步缓存 ====================

    public static void rememberClientRace(int entityId, ResourceLocation raceId) {
        if (raceId == null || RaceData.NONE.equals(raceId)) {
            CLIENT_RACES.remove(entityId);
        } else {
            CLIENT_RACES.put(entityId, raceId);
        }
    }

    public static ResourceLocation getClientRaceId(int entityId) {
        return CLIENT_RACES.get(entityId);
    }

    // ==================== 同步 ====================

    public static void sendRaceTo(ServerPlayer target, ServerPlayer subject) {
        Race race = getRace(subject);
        PacketDistributor.sendToPlayer(target, new SyncRacePayload(subject.getId(), race == null ? RaceData.NONE : race.id()));
    }

    /** 向所有在线玩家广播该玩家的种族，并把全部在线玩家的种族发给该玩家。 */
    public static void broadcastRace(ServerPlayer subject) {
        if (subject.getServer() == null) {
            return;
        }
        for (ServerPlayer online : subject.getServer().getPlayerList().getPlayers()) {
            sendRaceTo(online, subject);
        }
        for (ServerPlayer online : subject.getServer().getPlayerList().getPlayers()) {
            sendRaceTo(subject, online);
        }
    }

    /** 广播该玩家的种族给追踪者/同服玩家（登录、重生、换维度时调用）。 */
    public static void syncAll(ServerPlayer subject) {
        broadcastRace(subject);
    }
}
