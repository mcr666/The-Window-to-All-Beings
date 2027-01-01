package winbeings.client.trapper;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 客户端保存的被流浪猎人抱起状态（由 SyncTrapperGrabPayload 更新）。
 */
public final class TrapperGrabClientState {
    private static final Set<Integer> GRABBED_ENTITIES = ConcurrentHashMap.newKeySet();
    private static volatile boolean active;
    private static volatile int currentKey;
    private static volatile float strength;
    private static volatile int ticksGrabbed;

    private TrapperGrabClientState() {
    }

    /** 记录某个实体（玩家）是否正被抱起（所有客户端观察者）。 */
    public static void setEntityGrabbed(int entityId, boolean grabbed) {
        if (grabbed) {
            GRABBED_ENTITIES.add(entityId);
        } else {
            GRABBED_ENTITIES.remove(entityId);
        }
    }

    public static boolean isEntityGrabbed(int entityId) {
        return GRABBED_ENTITIES.contains(entityId);
    }

    public static void update(boolean active, int currentKey, float strength, int ticksGrabbed) {
        TrapperGrabClientState.active = active;
        TrapperGrabClientState.currentKey = currentKey;
        TrapperGrabClientState.strength = strength;
        TrapperGrabClientState.ticksGrabbed = ticksGrabbed;
        if (!active) {
            TrapperGrabClientInput.reset();
        }
    }

    public static boolean isActive() {
        return active;
    }

    public static int getCurrentKey() {
        return currentKey;
    }

    public static float getStrength() {
        return strength;
    }

    public static int getTicksGrabbed() {
        return ticksGrabbed;
    }
}
