package winbeings.item;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import winbeings.clawthorn.ClawthornService;

/**
 * 爪棘果（移植自 ssc-extras 爪棘果 / 魔法肉球，合并合金爪尖与魔法肉球的全部效果）：
 * 食用后在掌心和脚底切换有无肉垫与爪尖（永久状态，存于玩家附件），
 * 效果：徒手近战伤害 +3、徒手挖掘速度 ×4、摔落伤害 -50%、击退抗性 +50%，长着爪尖时无法穿靴子。
 */
public class ClawthornItem extends Item {
    public ClawthornItem(Properties properties) {
        super(properties);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (entity instanceof ServerPlayer player) {
            ClawthornService.toggle(player);
        }
        return super.finishUsingItem(stack, level, entity);
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 24;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        tooltip.add(Component.translatable(getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY));
    }
}
