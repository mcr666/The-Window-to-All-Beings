package winbeings.trapper;

import java.util.Optional;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.ItemLike;

import winbeings.enchantment.WBEnchantments;
import winbeings.registry.WBItems;

/**
 * 流浪猎人的交易列表（移植自 WanderingTrapper 的 TrapperTrades，改用本模组与原版物品）。
 */
public final class TrapperTrades {
    public static final VillagerTrades.ItemListing[] LEVEL_1 = new VillagerTrades.ItemListing[] {
            sell(Items.ARROW, 16, 1, 12, 3),
            sell(Items.LEATHER, 2, 5, 12, 3),
            buy(Items.RABBIT_FOOT, 1, 3, 5, 5)
    };

    public static final VillagerTrades.ItemListing[] LEVEL_2 = new VillagerTrades.ItemListing[] {
            sell(Items.BOW, 1, 5, 3, 10),
            sell(Items.LEAD, 1, 2, 5, 8),
            sell(WBItems.BEAR_TRAP.get(), 1, 6, 3, 10)
    };

    public static final VillagerTrades.ItemListing[] LEVEL_3 = new VillagerTrades.ItemListing[] {
            sell(WBItems.SPIRIT_BOTTLE.get(), 1, 8, 12, 10),
            buy(WBItems.BEAST_SOUL.get(), 1, 2, 12, 5),
            soulFlayerBook(5)
    };

    private TrapperTrades() {
    }

    /** 玩家用绿宝石购买猎人的物资。 */
    private static VillagerTrades.ItemListing sell(ItemLike result, int count, int emeraldCost, int maxUses, int xp) {
        Item item = result.asItem();
        return (entity, random) -> new MerchantOffer(
                new ItemCost(Items.EMERALD, emeraldCost),
                new ItemStack(item, count),
                maxUses, xp, 0.05F);
    }

    /** 玩家把物品卖给猎人换取绿宝石。 */
    private static VillagerTrades.ItemListing buy(Item item, int count, int emeralds, int maxUses, int xp) {
        return (entity, random) -> new MerchantOffer(
                new ItemCost(item, count),
                new ItemStack(Items.EMERALD, emeralds),
                maxUses, xp, 0.05F);
    }

    /** 64 绿宝石 + 1 本书 -> 夺灵者附魔书。 */
    private static VillagerTrades.ItemListing soulFlayerBook(int level) {
        return (entity, random) -> {
            ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
            Holder<Enchantment> holder = entity.level().registryAccess()
                    .lookupOrThrow(Registries.ENCHANTMENT)
                    .getOrThrow(WBEnchantments.SOUL_FLAYER);
            EnchantmentHelper.updateEnchantments(book, mutable -> mutable.set(holder, level));
            return new MerchantOffer(
                    new ItemCost(Items.EMERALD, 64),
                    Optional.of(new ItemCost(Items.BOOK, 1)),
                    book, 3, 15, 0.05F);
        };
    }
}
