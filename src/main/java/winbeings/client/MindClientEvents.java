package winbeings.client;

import java.util.List;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

import winbeings.WinBeings;
import winbeings.mind.MindLevel;
import winbeings.mind.MindRequirements;
import winbeings.mind.MindService;
import winbeings.mind.UnreadableText;
import winbeings.race.RaceService;
import winbeings.registry.WBItems;

/**
 * 客户端低智力文本表现：物品名与物品提示的乱码/食物简称。
 */
@EventBusSubscriber(modid = WinBeings.MODID, value = Dist.CLIENT)
public final class MindClientEvents {
    @SubscribeEvent
    public static void onItemTooltip(ItemTooltipEvent event) {
        Player player = event.getEntity();
        if (player == null) {
            return;
        }
        ItemStack stack = event.getItemStack();
        if (stack.is(WBItems.SPIRIT_TELLER.get())) {
            return;
        }
        if (MindService.permits(player, MindLevel.SIMPLE)) {
            return;
        }
        List<Component> tooltip = event.getToolTip();
        if (!MindService.permits(player, MindLevel.PRIMAL)) {
            if (stack.get(DataComponents.FOOD) != null) {
                tooltip.clear();
                tooltip.add(Component.translatable("item.win_beings.food.generic"));
                boolean tasty = RaceService.isFoodTasty(player, stack);
                tooltip.add(Component.translatable(tasty
                        ? "item.win_beings.food.tasty"
                        : "item.win_beings.food.not_tasty"));
            } else {
                replaceWithGibberish(tooltip, stack);
            }
            return;
        }
        if (!MindRequirements.isReadableAtPrimal(stack)) {
            replaceWithGibberish(tooltip, stack);
        }
    }

    private static void replaceWithGibberish(List<Component> tooltip, ItemStack stack) {
        Component originalName = stack.get(DataComponents.CUSTOM_NAME);
        if (originalName == null) {
            originalName = stack.getItem().getName(stack);
        }
        tooltip.clear();
        tooltip.add(UnreadableText.gibberish(originalName));
    }

    private MindClientEvents() {
    }
}
