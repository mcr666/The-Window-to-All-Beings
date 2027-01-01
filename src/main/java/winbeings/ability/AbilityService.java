package winbeings.ability;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;

import winbeings.event.BearTrapEvents;
import winbeings.item.CollarEquipment;
import winbeings.mind.MindLevel;
import winbeings.mind.MindService;
import winbeings.network.SyncAbilityPayload;
import winbeings.race.RaceService;
import winbeings.registry.WBAttachments;
import winbeings.review.ReviewNotifier;
import winbeings.spirit.SpiritMana;
import winbeings.spirit.SpiritService;
import winbeings.spirit.SpiritStage;

/**
 * 灵力能力服务：数据读写、获取规则（阶段/智力里程碑、御灵系元素随机两个子能力、独占比互斥）、
 * 快捷施放（灵力消耗与冷却）与客户端同步。
 */
public final class AbilityService {
    /** 能力获取名额上限（神阶段达到 5 个）。 */
    public static final int MAX_PICKS = 5;
    /** 焰刃持续时间 5 秒。 */
    private static final long FLAME_BLADE_DURATION_TICKS = 100L;

    private static final Map<Integer, AbilityData> CLIENT_ABILITY = new ConcurrentHashMap<>();
    private static final Map<UUID, Map<String, Long>> COOLDOWNS = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> FLAME_BLADE_UNTIL = new ConcurrentHashMap<>();

    private AbilityService() {
    }

    // ==================== 数据读写 ====================

    public static AbilityData getData(Player player) {
        if (player.level().isClientSide) {
            return CLIENT_ABILITY.getOrDefault(player.getId(), AbilityData.DEFAULT);
        }
        AbilityData data = player.getExistingDataOrNull(WBAttachments.ABILITY);
        return data == null ? AbilityData.DEFAULT : data;
    }

    public static void rememberClientAbility(int entityId, List<String> owned, String selected) {
        CLIENT_ABILITY.put(entityId, new AbilityData(owned, selected));
    }

    private static void setData(ServerPlayer player, AbilityData data) {
        player.setData(WBAttachments.ABILITY, data);
        sync(player);
    }

    public static void sync(ServerPlayer player) {
        AbilityData data = getData(player);
        PacketDistributor.sendToPlayer(player, new SyncAbilityPayload(player.getId(), data.owned(), data.selected()));
    }

    public static List<SpiritAbility> ownedAbilities(Player player) {
        List<SpiritAbility> result = new ArrayList<>();
        for (String id : getData(player).owned()) {
            SpiritAbility ability = SpiritAbility.byId(id);
            if (ability != null) {
                result.add(ability);
            }
        }
        return result;
    }

    public static SpiritAbility selectedAbility(Player player) {
        return SpiritAbility.byId(getData(player).selected());
    }

    public static boolean has(Player player, SpiritAbility ability) {
        return getData(player).has(ability.id());
    }

    // ==================== 命令与测试入口 ====================

    /** 直接授予单个能力；已拥有时返回 false。 */
    public static boolean grant(ServerPlayer player, SpiritAbility ability) {
        AbilityData data = getData(player);
        if (data.has(ability.id())) {
            return false;
        }
        List<String> owned = new ArrayList<>(data.owned());
        owned.add(ability.id());
        String selected = resolveSelection(data.selected(), owned, List.of(ability));
        setData(player, new AbilityData(owned, selected));
        announceGain(player, List.of(ability), ability.element());
        ReviewNotifier.notifyIfChanged(player);
        return true;
    }

    /** 以御灵元素为单位授予：从该元素已实装子能力中随机补至 2 个；返回本次新增的子能力。 */
    public static List<SpiritAbility> grantElement(ServerPlayer player, AbilityElement element) {
        AbilityData data = getData(player);
        List<String> owned = new ArrayList<>(data.owned());
        int existing = ownedImplementedInElement(owned, element).size();
        int quota = Math.max(0, 2 - existing);
        if (quota == 0) {
            return List.of();
        }
        List<SpiritAbility> candidates = new ArrayList<>();
        for (SpiritAbility ability : SpiritAbility.values()) {
            if (ability.implemented() && ability.element() == element && !owned.contains(ability.id())) {
                candidates.add(ability);
            }
        }
        if (candidates.isEmpty()) {
            return List.of();
        }
        shuffle(candidates, player);
        List<SpiritAbility> gained = new ArrayList<>();
        for (SpiritAbility ability : candidates) {
            if (gained.size() >= quota) {
                break;
            }
            owned.add(ability.id());
            gained.add(ability);
        }
        if (gained.isEmpty()) {
            return gained;
        }
        String selected = resolveSelection(data.selected(), owned, gained);
        setData(player, new AbilityData(owned, selected));
        announceGain(player, gained, element);
        ReviewNotifier.notifyIfChanged(player);
        return gained;
    }

    public static boolean revoke(ServerPlayer player, SpiritAbility ability) {
        AbilityData data = getData(player);
        if (!data.has(ability.id())) {
            return false;
        }
        List<String> owned = new ArrayList<>(data.owned());
        owned.remove(ability.id());
        String selected = data.selected();
        if (selected.equals(ability.id()) || !owned.contains(selected)) {
            selected = resolveSelection("", owned, List.of());
        }
        setData(player, new AbilityData(owned, selected));
        ReviewNotifier.notifyIfChanged(player);
        return true;
    }

    public static boolean setSelected(ServerPlayer player, SpiritAbility ability) {
        AbilityData data = getData(player);
        if (!data.has(ability.id()) || !ability.active()) {
            return false;
        }
        setData(player, data.withSelected(ability.id()));
        return true;
    }

    /** 快捷键切换：在已拥有的主动能力中循环切换当前选中能力，并在动作栏提示切换后的能力名。 */
    public static void cycleSelected(ServerPlayer player) {
        AbilityData data = getData(player);
        List<SpiritAbility> actives = new ArrayList<>();
        for (String id : data.owned()) {
            SpiritAbility ability = SpiritAbility.byId(id);
            if (ability != null && ability.active()) {
                actives.add(ability);
            }
        }
        if (actives.isEmpty()) {
            hint(player, "message.win_beings.ability.none_selected");
            return;
        }
        int current = -1;
        for (int i = 0; i < actives.size(); i++) {
            if (actives.get(i).id().equals(data.selected())) {
                current = i;
                break;
            }
        }
        SpiritAbility next = actives.get((current + 1) % actives.size());
        if (!next.id().equals(data.selected())) {
            setData(player, data.withSelected(next.id()));
        }
        player.displayClientMessage(Component.translatable("message.win_beings.ability.switched",
                Component.translatable(next.nameKey())), true);
    }

    /** 命令重置：清空全部能力、冷却与临时状态。 */
    public static void reset(ServerPlayer player) {
        clearTransient(player);
        setData(player, AbilityData.DEFAULT);
        ReviewNotifier.notifyIfChanged(player);
    }

    /** 切换种族时重置（不单独发送审视通知，由切换种族的调用方统一对比）。 */
    public static void resetForRace(ServerPlayer player) {
        clearTransient(player);
        setData(player, AbilityData.DEFAULT);
    }

    private static void clearTransient(ServerPlayer player) {
        COOLDOWNS.remove(player.getUUID());
        FLAME_BLADE_UNTIL.remove(player.getUUID());
    }

    // ==================== 获取规则 ====================

    /**
     * 校正能力获取：补齐已拥有御灵元素的已实装子能力（至多 2 个），并按当前阶段与智力里程碑补发缺失的能力名额。
     * 登录、重生、灵力阶段变化与智力阶段变化时调用，可重复调用。
     */
    public static void ensureEntitlement(ServerPlayer player) {
        if (!RaceService.isChosen(player)) {
            return;
        }
        // 智力不足（低于“简单”）时无法获得灵力能力，待智力达到“简单”后再补发
        if (!MindService.permits(player, MindLevel.SIMPLE)) {
            return;
        }
        AbilityData data = getData(player);
        List<String> owned = new ArrayList<>(data.owned());
        String selected = data.selected();
        boolean changed = false;

        // 已拥有的御灵元素若因后续实装新增子能力，自动补足至两个
        for (AbilityElement element : AbilityElement.values()) {
            int have = ownedImplementedInElement(owned, element).size();
            if (have == 0 || have >= 2) {
                continue;
            }
            List<SpiritAbility> candidates = new ArrayList<>();
            for (SpiritAbility ability : SpiritAbility.values()) {
                if (ability.implemented() && ability.element() == element && !owned.contains(ability.id())) {
                    candidates.add(ability);
                }
            }
            if (candidates.isEmpty()) {
                continue;
            }
            shuffle(candidates, player);
            List<SpiritAbility> gained = new ArrayList<>();
            for (SpiritAbility ability : candidates) {
                if (have >= 2) {
                    break;
                }
                owned.add(ability.id());
                gained.add(ability);
                have++;
            }
            if (!gained.isEmpty()) {
                selected = resolveSelection(selected, owned, gained);
                announceGain(player, gained, element);
                changed = true;
            }
        }

        int entitled = entitledPicks(player);
        boolean god = SpiritService.getStage(player) == SpiritStage.GOD;
        while (ownedPicks(owned) < entitled) {
            SpiritAbility candidate = pickRandomCandidate(player, owned, god);
            if (candidate == null) {
                break;
            }
            List<SpiritAbility> gained = new ArrayList<>();
            if (candidate.element() != null) {
                AbilityElement element = candidate.element();
                List<SpiritAbility> subs = new ArrayList<>();
                for (SpiritAbility ability : SpiritAbility.values()) {
                    if (ability.implemented() && ability.element() == element && !owned.contains(ability.id())) {
                        subs.add(ability);
                    }
                }
                if (subs.isEmpty()) {
                    break;
                }
                shuffle(subs, player);
                for (SpiritAbility sub : subs) {
                    if (gained.size() >= 2) {
                        break;
                    }
                    owned.add(sub.id());
                    gained.add(sub);
                }
                if (!gained.isEmpty()) {
                    selected = resolveSelection(selected, owned, gained);
                    announceGain(player, gained, element);
                    changed = true;
                }
            } else {
                owned.add(candidate.id());
                gained.add(candidate);
                selected = resolveSelection(selected, owned, gained);
                announceGain(player, gained, null);
                changed = true;
            }
        }

        if (changed) {
            setData(player, new AbilityData(owned, selected));
            ReviewNotifier.notifyIfChanged(player);
        }
    }

    /**
     * 当前应获得的能力名额数（智力低于“简单”时恒为 0，创造/旁观除外）：
     * 人类——道士 1、仙 2、半神 3、神 5；
     * 非人类——初心 1、妖精 2、半神 3、神 5。
     */
    public static int entitledPicks(ServerPlayer player) {
        if (!MindService.permits(player, MindLevel.SIMPLE)) {
            return 0;
        }
        boolean nonHuman = RaceService.isNonHuman(player);
        SpiritStage stage = SpiritService.getStage(player);
        if (stage == SpiritStage.GOD) {
            return MAX_PICKS;
        }
        int ordinal = stage.ordinal();
        int picks = 0;
        if (nonHuman) {
            if (ordinal >= SpiritStage.BEGINNER.ordinal()) {
                picks = Math.max(picks, 1);
            }
            if (ordinal >= SpiritStage.YAOGUAI.ordinal()) {
                picks = Math.max(picks, 2);
            }
            if (ordinal >= SpiritStage.DEMIGOD.ordinal()) {
                picks = Math.max(picks, 3);
            }
        } else {
            if (ordinal >= SpiritStage.TAOIST.ordinal()) {
                picks = Math.max(picks, 1);
            }
            if (ordinal >= SpiritStage.IMMORTAL.ordinal()) {
                picks = Math.max(picks, 2);
            }
            if (ordinal >= SpiritStage.DEMIGOD.ordinal()) {
                picks = Math.max(picks, 3);
            }
        }
        return picks;
    }

    /** 已使用名额：非御灵系每个能力占 1 个名额，每个御灵元素整体占 1 个名额。 */
    private static int ownedPicks(List<String> owned) {
        int picks = 0;
        Set<AbilityElement> elements = new LinkedHashSet<>();
        for (String id : owned) {
            SpiritAbility ability = SpiritAbility.byId(id);
            if (ability == null) {
                continue;
            }
            if (ability.element() != null) {
                elements.add(ability.element());
            } else {
                picks++;
            }
        }
        return picks + elements.size();
    }

    private static List<SpiritAbility> ownedImplementedInElement(List<String> owned, AbilityElement element) {
        List<SpiritAbility> result = new ArrayList<>();
        for (String id : owned) {
            SpiritAbility ability = SpiritAbility.byId(id);
            if (ability != null && ability.implemented() && ability.element() == element) {
                result.add(ability);
            }
        }
        return result;
    }

    /** 从可用获取候选中随机一项；御灵系元素以其中任一未拥有的实装子能力为代表。 */
    private static SpiritAbility pickRandomCandidate(ServerPlayer player, List<String> owned, boolean god) {
        List<SpiritAbility> ownedAbilities = new ArrayList<>();
        for (String id : owned) {
            SpiritAbility ability = SpiritAbility.byId(id);
            if (ability != null) {
                ownedAbilities.add(ability);
            }
        }
        boolean hasExclusive = false;
        for (SpiritAbility ability : ownedAbilities) {
            if (ability.exclusive()) {
                hasExclusive = true;
                break;
            }
        }
        // 独占能力成神前与其他任何能力互斥
        if (!god && hasExclusive) {
            return null;
        }
        boolean ownedAny = !ownedAbilities.isEmpty();
        List<SpiritAbility> candidates = new ArrayList<>();
        Set<AbilityElement> seenElements = new LinkedHashSet<>();
        for (SpiritAbility ability : SpiritAbility.values()) {
            if (!ability.implemented() || owned.contains(ability.id())) {
                continue;
            }
            if (!god && ownedAny && ability.exclusive()) {
                continue;
            }
            if (ability.element() != null) {
                boolean ownedElement = false;
                for (SpiritAbility ownedAbility : ownedAbilities) {
                    if (ownedAbility.element() == ability.element()) {
                        ownedElement = true;
                        break;
                    }
                }
                if (ownedElement || !seenElements.add(ability.element())) {
                    continue;
                }
            }
            candidates.add(ability);
        }
        if (candidates.isEmpty()) {
            return null;
        }
        return candidates.get(player.getRandom().nextInt(candidates.size()));
    }

    private static void shuffle(List<SpiritAbility> list, ServerPlayer player) {
        if (list.size() <= 1) {
            return;
        }
        Collections.shuffle(list, new Random(player.getRandom().nextLong()));
    }

    /** 选中能力：优先保留已选中的合法能力，否则取本次新增的主动能力，再否则取任一已拥有的主动能力。 */
    private static String resolveSelection(String selected, List<String> owned, List<SpiritAbility> gained) {
        if (!selected.isEmpty() && owned.contains(selected)) {
            return selected;
        }
        for (SpiritAbility ability : gained) {
            if (ability.active()) {
                return ability.id();
            }
        }
        for (String id : owned) {
            SpiritAbility ability = SpiritAbility.byId(id);
            if (ability != null && ability.active()) {
                return ability.id();
            }
        }
        return "";
    }

    private static void announceGain(ServerPlayer player, List<SpiritAbility> gained, AbilityElement element) {
        if (gained.isEmpty()) {
            return;
        }
        if (element != null) {
            player.sendSystemMessage(Component.translatable("message.win_beings.ability.gained_element",
                    Component.translatable(element.displayKey()), joinAbilityNames(gained)));
        } else {
            for (SpiritAbility ability : gained) {
                player.sendSystemMessage(Component.translatable("message.win_beings.ability.gained",
                        Component.translatable(ability.nameKey())));
            }
        }
    }

    public static MutableComponent joinAbilityNames(List<SpiritAbility> abilities) {
        MutableComponent result = Component.empty();
        for (int i = 0; i < abilities.size(); i++) {
            if (i > 0) {
                result.append(Component.translatable("ability.win_beings.separator"));
            }
            result.append(Component.translatable(abilities.get(i).nameKey()));
        }
        return result;
    }

    // ==================== 施放 ====================

    public static void activate(ServerPlayer player) {
        if (CollarEquipment.isSpiritLockerWorn(player)) {
            hint(player, "message.win_beings.spirit.locked");
            return;
        }
        if (BearTrapEvents.isSpiritRestricted(player)) {
            hint(player, "message.win_beings.spirit.cursed_trap");
            return;
        }
        if (!MindService.permits(player, MindLevel.SIMPLE)) {
            hint(player, "message.win_beings.mind.blocked");
            return;
        }
        AbilityData data = getData(player);
        SpiritAbility selected = SpiritAbility.byId(data.selected());
        if (selected == null || !data.has(selected.id())) {
            List<SpiritAbility> actives = new ArrayList<>();
            for (String id : data.owned()) {
                SpiritAbility ability = SpiritAbility.byId(id);
                if (ability != null && ability.active()) {
                    actives.add(ability);
                }
            }
            if (actives.size() == 1) {
                selected = actives.get(0);
                setData(player, data.withSelected(selected.id()));
            } else {
                hint(player, "message.win_beings.ability.none_selected");
                return;
            }
        }
        if (!selected.active()) {
            hint(player, "message.win_beings.ability.not_active");
            return;
        }
        long remaining = remainingCooldown(player, selected);
        if (remaining > 0) {
            int seconds = (int) ((remaining + 19L) / 20L);
            player.displayClientMessage(Component.translatable("message.win_beings.ability.cooldown", seconds), true);
            return;
        }
        if (!selected.implemented()) {
            hint(player, "message.win_beings.ability.not_implemented");
            return;
        }
        float cost = selected.manaCost();
        if (SpiritMana.getMana(player) < cost) {
            hint(player, "message.win_beings.ability.no_mana");
            return;
        }
        if (!AbilityEffects.execute(player, selected)) {
            return;
        }
        if (cost > 0.0F) {
            SpiritMana.consume(player, cost);
        }
        if (selected.cooldownTicks() > 0) {
            setCooldown(player, selected);
        }
        player.displayClientMessage(Component.translatable("message.win_beings.ability.used",
                Component.translatable(selected.nameKey())), true);
    }

    static void hint(ServerPlayer player, String key) {
        player.displayClientMessage(Component.translatable(key), true);
    }

    // ==================== 冷却与临时增益 ====================

    public static long remainingCooldown(ServerPlayer player, SpiritAbility ability) {
        Map<String, Long> map = COOLDOWNS.get(player.getUUID());
        if (map == null) {
            return 0L;
        }
        Long expiry = map.get(ability.id());
        if (expiry == null) {
            return 0L;
        }
        return Math.max(0L, expiry - player.level().getGameTime());
    }

    private static void setCooldown(ServerPlayer player, SpiritAbility ability) {
        if (ability.cooldownTicks() <= 0) {
            return;
        }
        COOLDOWNS.computeIfAbsent(player.getUUID(), uuid -> new ConcurrentHashMap<>())
                .put(ability.id(), player.level().getGameTime() + ability.cooldownTicks());
    }

    public static void startFlameBlade(ServerPlayer player) {
        FLAME_BLADE_UNTIL.put(player.getUUID(), player.level().getGameTime() + FLAME_BLADE_DURATION_TICKS);
    }

    public static boolean isFlameBladeActive(Player player) {
        if (!MindService.permits(player, MindLevel.SIMPLE)) {
            return false;
        }
        Long until = FLAME_BLADE_UNTIL.get(player.getUUID());
        return until != null && player.level().getGameTime() < until;
    }

    /** 韧化：每点耐久损耗消耗的灵力。 */
    public static final float TOUGHEN_MANA_PER_DURABILITY = 1.0F;

    /**
     * 韧化：按本次实际耐久损耗量消耗灵力抵消该次损耗；返回 true 表示已抵消（由耐久损耗 mixin 调用）。
     */
    public static boolean tryOffsetDurabilityLoss(ServerPlayer player, int durabilityLoss) {
        if (durabilityLoss <= 0 || player.isCreative() || player.isSpectator()) {
            return false;
        }
        if (BearTrapEvents.isSpiritRestricted(player)) {
            return false;
        }
        if (!MindService.permits(player, MindLevel.SIMPLE)) {
            return false;
        }
        if (!has(player, SpiritAbility.TOUGHEN)) {
            return false;
        }
        float cost = durabilityLoss * TOUGHEN_MANA_PER_DURABILITY;
        if (SpiritMana.getMana(player) < cost) {
            return false;
        }
        return SpiritMana.consume(player, cost);
    }
}
