package winbeings.entity;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;

import winbeings.registry.WBEntities;
import winbeings.registry.WBItems;

/**
 * 生灵之瓶投掷物：破碎后在落点生成 1~10 点的“灵”实体。
 */
public class ThrownSpiritBottle extends ThrowableItemProjectile {
    private static final int MIN_SPIRIT = 1;
    private static final int MAX_SPIRIT = 10;

    public ThrownSpiritBottle(EntityType<? extends ThrownSpiritBottle> type, Level level) {
        super(type, level);
    }

    public ThrownSpiritBottle(Level level, LivingEntity owner) {
        super(WBEntities.SPIRIT_BOTTLE.get(), owner, level);
    }

    public ThrownSpiritBottle(Level level, double x, double y, double z) {
        super(WBEntities.SPIRIT_BOTTLE.get(), x, y, z, level);
    }

    @Override
    protected Item getDefaultItem() {
        return WBItems.SPIRIT_BOTTLE.get();
    }

    @Override
    protected double getDefaultGravity() {
        return 0.07;
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (this.level() instanceof ServerLevel serverLevel) {
            serverLevel.levelEvent(2002, this.blockPosition(), PotionContents.getColor(Potions.WATER));
            int value = MIN_SPIRIT + serverLevel.random.nextInt(MAX_SPIRIT - MIN_SPIRIT + 1);
            SpiritEntity.award(serverLevel, this.position(), value);
            this.discard();
        }
    }
}
