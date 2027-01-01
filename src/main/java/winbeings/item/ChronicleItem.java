package winbeings.item;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

import winbeings.network.ChronicleStatePayload;

/**
 * 岁月史书：稀有度史诗的管理员物品（权限等级 ≥ 2）。
 * 使用时若瞄准其他玩家则以该玩家为目标，否则以自己为目标，打开设置界面。
 */
public class ChronicleItem extends Item {
    private static final double TARGET_RANGE = 8.0D;

    public ChronicleItem(Properties properties) {
        super(properties);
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
        if (!serverPlayer.hasPermissions(2)) {
            serverPlayer.displayClientMessage(Component.translatable("message.win_beings.chronicle.no_permission"), true);
            return InteractionResultHolder.fail(stack);
        }
        ServerPlayer target = findAimedPlayer(serverPlayer);
        if (target == null) {
            target = serverPlayer;
        }
        PacketDistributor.sendToPlayer(serverPlayer, ChronicleStatePayload.of(target));
        return InteractionResultHolder.success(stack);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (player.level().isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResult.PASS;
        }
        if (!serverPlayer.hasPermissions(2)) {
            serverPlayer.displayClientMessage(Component.translatable("message.win_beings.chronicle.no_permission"), true);
            return InteractionResult.FAIL;
        }
        ServerPlayer targetPlayer = target instanceof ServerPlayer other && other != serverPlayer ? other : serverPlayer;
        PacketDistributor.sendToPlayer(serverPlayer, ChronicleStatePayload.of(targetPlayer));
        return InteractionResult.CONSUME;
    }

    private static ServerPlayer findAimedPlayer(ServerPlayer player) {
        Vec3 start = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 end = start.add(look.scale(TARGET_RANGE));
        BlockHitResult blockHit = player.level().clip(new ClipContext(
                start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        double maxDistSqr = TARGET_RANGE * TARGET_RANGE;
        if (blockHit.getType() != HitResult.Type.MISS) {
            maxDistSqr = blockHit.getLocation().distanceToSqr(start);
        }
        AABB area = player.getBoundingBox().expandTowards(look.scale(TARGET_RANGE)).inflate(1.0D);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(player, start, end, area,
                entity -> entity instanceof ServerPlayer other && other != player
                        && other.isAlive() && !other.isSpectator() && other.isPickable(),
                maxDistSqr);
        if (hit != null && hit.getEntity() instanceof ServerPlayer target) {
            return target;
        }
        return null;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        tooltip.add(Component.translatable("item.win_beings.chronicle.desc").withStyle(ChatFormatting.GRAY));
    }
}
