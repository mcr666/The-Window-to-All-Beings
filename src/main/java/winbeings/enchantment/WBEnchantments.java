package winbeings.enchantment;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

import winbeings.WinBeings;

/**
 * 本模组附魔定义与读取辅助。附魔本体由数据包 JSON（data/win_beings/enchantment）定义。
 */
public final class WBEnchantments {
    /** 夺灵者：击杀生物时每级 +2.5% 概率掉落迷失的残魂，并 +5% 灵掉落。 */
    public static final ResourceKey<Enchantment> SOUL_FLAYER = ResourceKey.create(Registries.ENCHANTMENT,
            ResourceLocation.fromNamespaceAndPath(WinBeings.MODID, "soul_flayer"));

    public static final float LOST_SOUL_CHANCE_PER_LEVEL = 0.025F;
    public static final float SPIRIT_BONUS_PER_LEVEL = 0.05F;

    /** 薛定谔：附魔盔甲不渲染，可被兽形与爪尖玩家穿戴；耐久额外消耗概率 = 基础 - 等级×每级。 */
    public static final ResourceKey<Enchantment> SCHRODINGER = ResourceKey.create(Registries.ENCHANTMENT,
            ResourceLocation.fromNamespaceAndPath(WinBeings.MODID, "schrodinger"));
    public static final float SCHRODINGER_EXTRA_LOSS_BASE = 0.4F;
    public static final float SCHRODINGER_EXTRA_LOSS_PER_LEVEL = 0.1F;

    /** 读取生物主手物品上的夺灵者等级。 */
    public static int getSoulFlayerLevel(ServerLevel level, LivingEntity entity) {
        Holder<Enchantment> holder = level.registryAccess()
                .lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(SOUL_FLAYER);
        return EnchantmentHelper.getItemEnchantmentLevel(holder, entity.getMainHandItem());
    }

    /** 读取物品上的薛定谔等级（无需注册表访问，客户端/服务端通用）。 */
    public static int getSchrodingerLevel(ItemStack stack) {
        for (var entry : stack.getEnchantments().entrySet()) {
            if (entry.getKey().is(SCHRODINGER)) {
                return entry.getIntValue();
            }
        }
        return 0;
    }

    private WBEnchantments() {
    }
}
