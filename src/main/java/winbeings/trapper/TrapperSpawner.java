package winbeings.trapper;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

import winbeings.entity.WanderingTrapperEntity;
import winbeings.registry.WBEntities;

/**
 * 流浪猎人的自然生成（移植自 WanderingTrapper 的 WanderingTrapperSpawner）：
 * 类似流浪商人的定时生成，仅在寒冷生物群系出现，生成后停留一段时间再离开。
 */
public final class TrapperSpawner {
    private static final int TICK_DELAY = 1200;
    private static final int SPAWN_DELAY = 2400;
    private static final int MIN_SPAWN_CHANCE = 25;
    private static final int MAX_SPAWN_CHANCE = 75;
    private static final int SPAWN_CHANCE_INCREASE = 25;
    private static final int SPAWN_ONE_IN_X_CHANCE = 10;
    private static final int SPAWN_RADIUS = 48;
    private static final int NUMBER_OF_SPAWN_ATTEMPTS = 10;

    private static final Map<ResourceKey<Level>, SpawnState> STATES = new ConcurrentHashMap<>();

    private TrapperSpawner() {
    }

    private static final class SpawnState {
        private int tickDelay = TICK_DELAY;
        private int spawnDelay = SPAWN_DELAY;
        private int spawnChance = MIN_SPAWN_CHANCE;
    }

    public static void tick(ServerLevel level) {
        if (!level.getGameRules().getBoolean(GameRules.RULE_DO_TRADER_SPAWNING)) {
            return;
        }
        SpawnState state = STATES.computeIfAbsent(level.dimension(), key -> new SpawnState());
        if (--state.tickDelay > 0) {
            return;
        }
        state.tickDelay = TICK_DELAY;
        state.spawnDelay -= TICK_DELAY;
        if (state.spawnDelay > 0) {
            return;
        }
        state.spawnDelay = SPAWN_DELAY;
        if (!level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) {
            return;
        }
        int chance = state.spawnChance;
        state.spawnChance = Mth.clamp(state.spawnChance + SPAWN_CHANCE_INCREASE, MIN_SPAWN_CHANCE, MAX_SPAWN_CHANCE);
        if (level.random.nextInt(100) > chance) {
            return;
        }
        if (spawnTrapper(level)) {
            state.spawnChance = MIN_SPAWN_CHANCE;
        }
    }

    private static boolean spawnTrapper(ServerLevel level) {
        Player player = level.getRandomPlayer();
        if (player == null) {
            return true;
        }
        if (level.random.nextInt(SPAWN_ONE_IN_X_CHANCE) != 0) {
            return false;
        }
        BlockPos targetPos = player.blockPosition();
        BlockPos spawnPos = findSpawnPositionNear(level, targetPos, SPAWN_RADIUS);
        if (spawnPos == null || !hasEnoughSpace(level, spawnPos)) {
            return false;
        }
        if (level.getBiome(spawnPos).value().getBaseTemperature() > 0.0F) {
            return false;
        }
        WanderingTrapperEntity trapper = WBEntities.WANDERING_TRAPPER.get().spawn(level, spawnPos, MobSpawnType.EVENT);
        if (trapper != null) {
            trapper.setDespawnDelay(48000);
            trapper.setWanderTarget(targetPos);
            trapper.restrictTo(targetPos, 16);
            return true;
        }
        return false;
    }

    private static BlockPos findSpawnPositionNear(ServerLevel level, BlockPos pos, int radius) {
        for (int i = 0; i < NUMBER_OF_SPAWN_ATTEMPTS; i++) {
            int x = pos.getX() + level.random.nextInt(radius * 2) - radius;
            int z = pos.getZ() + level.random.nextInt(radius * 2) - radius;
            int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
            BlockPos candidate = new BlockPos(x, y, z);
            if (hasEnoughSpace(level, candidate)
                    && !level.getBlockState(candidate.below()).getCollisionShape(level, candidate.below()).isEmpty()) {
                return candidate;
            }
        }
        return null;
    }

    private static boolean hasEnoughSpace(Level level, BlockPos pos) {
        for (BlockPos temp : BlockPos.betweenClosed(pos, pos.offset(1, 2, 1))) {
            if (!level.getBlockState(temp).getCollisionShape(level, temp).isEmpty()) {
                return false;
            }
        }
        return true;
    }
}
