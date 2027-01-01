package winbeings.spirit;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;

import winbeings.event.BearTrapEvents;
import winbeings.item.CollarEquipment;
import winbeings.network.SyncManaPayload;
import winbeings.race.RaceService;
import winbeings.registry.WBAttachments;

/**
 * 灵力值（法力值）：上限由灵力总等级推导，服务端权威，自动回复。
 * 数值公式与回复速度均为可调常量，后续能力系统通过 {@link #consume} 消耗灵力。
 */
public final class SpiritMana {
    public static final float BASE_MAX_MANA = 100.0F;
    public static final float MANA_PER_TOTAL_LEVEL = 10.0F;
    /** 停止消耗灵力后等待 3 秒（60 tick）才开始回复。 */
    public static final int REGEN_DELAY_TICKS = 60;
    /** 每 tick 回复总上限的 0.25%（即每秒 5%）。 */
    public static final float REGEN_FRACTION_PER_TICK = 0.0025F;
    private static final int SYNC_INTERVAL_TICKS = 10;
    /** 客户端显示用的平滑速率（每秒），把每 10 tick 同步一次的跳变插值成逐帧连续增长。 */
    private static final float CLIENT_SMOOTH_RATE = 12.0F;

    private static final Map<Integer, float[]> CLIENT_MANA = new ConcurrentHashMap<>();
    private static final Map<Integer, ClientDisplay> CLIENT_DISPLAY = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> LAST_MANA_USE_TICKS = new ConcurrentHashMap<>();

    private SpiritMana() {
    }

    public static float maxMana(Player player) {
        return maxMana(SpiritService.getData(player), RaceService.isNonHuman(player));
    }

    public static float maxMana(SpiritData data, boolean nonHuman) {
        return BASE_MAX_MANA + Math.max(0, data.totalLevel(nonHuman)) * MANA_PER_TOTAL_LEVEL;
    }

    public static float getMana(Player player) {
        if (CollarEquipment.isSpiritLockerWorn(player)) {
            return 0.0F;
        }
        if (player.level().isClientSide) {
            float[] cached = CLIENT_MANA.get(player.getId());
            return cached != null ? smoothClientMana(player.getId(), cached[0]) : maxMana(player);
        }
        float mana = SpiritService.getData(player).currentMana();
        float max = maxMana(player);
        return mana < 0.0F ? max : Math.min(mana, max);
    }

    public static float getMaxMana(Player player) {
        if (player.level().isClientSide) {
            float[] cached = CLIENT_MANA.get(player.getId());
            return cached != null ? cached[1] : maxMana(player);
        }
        return maxMana(player);
    }

    public static void setMana(ServerPlayer player, float mana) {
        if (CollarEquipment.isSpiritLockerWorn(player)) {
            return;
        }
        SpiritData data = SpiritService.getData(player);
        float max = maxMana(player);
        float clamped = Math.max(0.0F, Math.min(max, mana));
        player.setData(WBAttachments.SPIRIT, data.withCurrentMana(clamped));
        sync(player);
    }

    public static void addMana(ServerPlayer player, float delta) {
        setMana(player, getMana(player) + delta);
    }

    /** 消耗灵力；不足时返回 false。供后续能力系统使用。 */
    public static boolean consume(ServerPlayer player, float cost) {
        if (cost <= 0.0F) {
            return true;
        }
        if (CollarEquipment.isSpiritLockerWorn(player) || BearTrapEvents.isSpiritRestricted(player)) {
            return false;
        }
        float current = getMana(player);
        if (current < cost) {
            return false;
        }
        LAST_MANA_USE_TICKS.put(player.getUUID(), player.level().getGameTime());
        setMana(player, current - cost);
        return true;
    }

    /** 服务端每 tick 调用：佩戴缚灵项圈时灵力锁定为 0；否则停止消耗 3 秒后每 tick 回复总上限的 0.25%，并定期同步当前值。 */
    public static void tickRegen(ServerPlayer player) {
        SpiritData data = SpiritService.getData(player);
        if (CollarEquipment.isSpiritLockerWorn(player)) {
            boolean changed = data.currentMana() != 0.0F;
            if (changed) {
                player.setData(WBAttachments.SPIRIT, data.withCurrentMana(0.0F));
            }
            if (changed || player.tickCount % SYNC_INTERVAL_TICKS == 0) {
                sync(player);
            }
            return;
        }
        float max = maxMana(player);
        float current = data.currentMana() < 0.0F ? max : Math.min(data.currentMana(), max);
        if (current >= max) {
            if (data.currentMana() != current) {
                player.setData(WBAttachments.SPIRIT, data.withCurrentMana(current));
                sync(player);
            }
            return;
        }
        Long lastUse = LAST_MANA_USE_TICKS.get(player.getUUID());
        if (lastUse != null && player.level().getGameTime() - lastUse < REGEN_DELAY_TICKS) {
            return;
        }
        float next = Math.min(max, current + max * REGEN_FRACTION_PER_TICK);
        player.setData(WBAttachments.SPIRIT, data.withCurrentMana(next));
        if (next >= max || player.tickCount % SYNC_INTERVAL_TICKS == 0) {
            sync(player);
        }
    }

    public static void sync(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player,
                new SyncManaPayload(player.getId(), getMana(player), maxMana(player)));
    }

    public static void rememberClientMana(int entityId, float currentMana, float maxMana) {
        CLIENT_MANA.put(entityId, new float[]{currentMana, maxMana});
    }

    /** 客户端显示值：按真实时间指数逼近同步到的目标值，使每 tick 恢复在界面上逐帧连续增长。 */
    private static float smoothClientMana(int entityId, float target) {
        long now = System.currentTimeMillis();
        ClientDisplay state = CLIENT_DISPLAY.get(entityId);
        if (state == null) {
            CLIENT_DISPLAY.put(entityId, new ClientDisplay(target, now));
            return target;
        }
        long elapsedMs = now - state.lastMillis;
        state.lastMillis = now;
        if (elapsedMs > 0L) {
            double seconds = Math.min(elapsedMs / 1000.0, 0.5);
            double factor = 1.0 - Math.exp(-seconds * CLIENT_SMOOTH_RATE);
            state.mana += (float) ((target - state.mana) * factor);
            if (Math.abs(target - state.mana) < 0.01F) {
                state.mana = target;
            }
        }
        return state.mana;
    }

    /** 客户端灵力显示状态；时间戳必须用 long 保存，float 存不下毫秒时间戳会丢精度导致显示卡死。 */
    private static final class ClientDisplay {
        private float mana;
        private long lastMillis;

        private ClientDisplay(float mana, long lastMillis) {
            this.mana = mana;
            this.lastMillis = lastMillis;
        }
    }
}
