package winbeings.enchantment;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

import winbeings.WinBeings;

/**
 * 本模组附魔定义与读取辅助。附魔本体由数据包 JSON（data/win_beings/enchantment）定义。
 */
public final class WBEnchantments {
    /** 夺灵者：击杀生物时每级 +2.5% 概率掉落迷失的残魂，并 +5% 灵掉落。 */
    public static final ResourceKey<Enchantment> SPIRIT_REAPER = ResourceKey.create(Registries.ENCHANTMENT,
            ResourceLocation.fromNamespaceAndPath(WinBeings.MODID, "spirit_reaper"));

    public static final float LOST_SOUL_CHANCE_PER_LEVEL = 0.025F;
    public static final float SPIRIT_BONUS_PER_LEVEL = 0.05F;

    /** 读取生物主手物品上的夺灵者等级。 */
    public static int getSpiritReaperLevel(ServerLevel level, LivingEntity entity) {
        Holder<Enchantment> holder = level.registryAccess()
                .lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(SPIRIT_REAPER);
        return EnchantmentHelper.getItemEnchantmentLevel(holder, entity.getMainHandItem());
    }

    private WBEnchantments() {
    }
}
