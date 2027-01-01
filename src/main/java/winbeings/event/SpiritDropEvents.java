package winbeings.event;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

import winbeings.WinBeings;
import winbeings.enchantment.WBEnchantments;
import winbeings.entity.SpiritEntity;
import winbeings.registry.WBItems;

/**
 * 生物死亡时掉落“灵”：总点数为生命值上限 / 10 向上取整。
 * 击杀者主手带有“夺灵者”附魔时，按等级提高灵掉落量，并有概率额外掉落迷失的残魂。
 */
@EventBusSubscriber(modid = WinBeings.MODID)
public final class SpiritDropEvents {
    private static final float HEALTH_PER_SPIRIT = 10.0F;

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity instanceof Player || entity instanceof ArmorStand) {
            return;
        }
        if (!(entity.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        float maxHealth = entity.getMaxHealth();
        if (maxHealth <= 0.0F) {
            return;
        }
        Player killer = entity.getKillCredit() instanceof Player player ? player : null;
        int enchantLevel = killer == null ? 0 : WBEnchantments.getSpiritReaperLevel(serverLevel, killer);
        float multiplier = 1.0F + WBEnchantments.SPIRIT_BONUS_PER_LEVEL * enchantLevel;
        int amount = Mth.ceil(maxHealth / HEALTH_PER_SPIRIT * multiplier);
        SpiritEntity.award(serverLevel, entity.position(), amount);
        if (killer != null && enchantLevel > 0) {
            float chance = WBEnchantments.LOST_SOUL_CHANCE_PER_LEVEL * enchantLevel;
            if (killer.getRandom().nextFloat() < chance) {
                entity.spawnAtLocation(new ItemStack(WBItems.LOST_REMNANT_SOUL.get()));
            }
        }
    }

    private SpiritDropEvents() {
    }
}
