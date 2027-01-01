package winbeings.item;

import java.util.List;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import winbeings.appearance.AppearanceService;
import winbeings.race.RaceService;

/**
 * 彩虹之花：使用后打开调色与体型界面，确认时由服务端校验并消耗该物品；
 * 名称与描述为逐字彩虹渐变动画，贴图为动态彩虹帧。
 */
public class RainbowFlowerItem extends Item {
    public RainbowFlowerItem(Properties properties) {
        super(properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        return RainbowText.rainbow(Component.translatable(getDescriptionId()).getString());
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            return InteractionResultHolder.success(stack);
        }
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResultHolder.pass(stack);
        }
        if (!RaceService.isNonHuman(serverPlayer)) {
            serverPlayer.displayClientMessage(Component.translatable("message.win_beings.rainbow_flower.not_fae"), true);
            return InteractionResultHolder.fail(stack);
        }
        AppearanceService.openAppearance(serverPlayer, true);
        return InteractionResultHolder.success(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        tooltip.add(RainbowText.rainbow(Component.translatable(getDescriptionId() + ".desc").getString()));
    }
}
