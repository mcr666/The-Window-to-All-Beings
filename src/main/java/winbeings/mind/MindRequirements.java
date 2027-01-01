package winbeings.mind;

import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.BrushItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.FlintAndSteelItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.SpyglassItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.level.block.AbstractCandleBlock;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.BasePressurePlateBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BrewingStandBlock;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.CakeBlock;
import net.minecraft.world.level.block.CartographyTableBlock;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.block.CraftingTableBlock;
import net.minecraft.world.level.block.CrafterBlock;
import net.minecraft.world.level.block.DaylightDetectorBlock;
import net.minecraft.world.level.block.DiodeBlock;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.DropperBlock;
import net.minecraft.world.level.block.EnchantingTableBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.GrindstoneBlock;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.JukeboxBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.LoomBlock;
import net.minecraft.world.level.block.NoteBlock;
import net.minecraft.world.level.block.ObserverBlock;
import net.minecraft.world.level.block.SculkSensorBlock;
import net.minecraft.world.level.block.SculkShriekerBlock;
import net.minecraft.world.level.block.SmithingTableBlock;
import net.minecraft.world.level.block.StonecutterBlock;
import net.minecraft.world.level.block.TargetBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.TripWireHookBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 智力阶段的物品与方块判定规则（纯规则，无副作用）。
 */
public final class MindRequirements {
    private MindRequirements() {
    }

    /** 是否为工具类物品（含武器、盾、弓、鱼竿等）。 */
    public static boolean isTool(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        Item item = stack.getItem();
        return item instanceof TieredItem
                || item instanceof ShearsItem
                || item instanceof FlintAndSteelItem
                || item instanceof FishingRodItem
                || item instanceof BowItem
                || item instanceof CrossbowItem
                || item instanceof TridentItem
                || item instanceof ShieldItem
                || item instanceof MaceItem
                || item instanceof BrushItem
                || item instanceof SpyglassItem;
    }

    /** 简单阶段可使用的基本工具：木、石、金、铁质工具，以及基础非分级工具。 */
    public static boolean isBasicTool(ItemStack stack) {
        Item item = stack.getItem();
        if (item instanceof TieredItem tiered) {
            Tier tier = tiered.getTier();
            return tier == Tiers.WOOD || tier == Tiers.STONE || tier == Tiers.IRON || tier == Tiers.GOLD;
        }
        return item instanceof ShearsItem
                || item instanceof FlintAndSteelItem
                || item instanceof FishingRodItem
                || item instanceof BowItem
                || item instanceof CrossbowItem
                || item instanceof ShieldItem
                || item instanceof BrushItem
                || item instanceof SpyglassItem;
    }

    public static boolean isBook(ItemStack stack) {
        Item item = stack.getItem();
        return item == Items.BOOK
                || item == Items.WRITABLE_BOOK
                || item == Items.WRITTEN_BOOK
                || item == Items.ENCHANTED_BOOK
                || item == Items.KNOWLEDGE_BOOK;
    }

    public static boolean isPotion(ItemStack stack) {
        Item item = stack.getItem();
        return item == Items.POTION || item == Items.SPLASH_POTION || item == Items.LINGERING_POTION;
    }

    /** 原始阶段可读：非工具、非药水、不带耐久、稀有度为普通。 */
    public static boolean isReadableAtPrimal(ItemStack stack) {
        return !isTool(stack) && !isPotion(stack) && !stack.isDamageableItem()
                && stack.getRarity() == Rarity.COMMON;
    }

    /** 是否为可交互的功能性方块。 */
    public static boolean isFunctionalBlock(BlockState state) {
        Block block = state.getBlock();
        if (block instanceof EntityBlock) {
            return true;
        }
        return block instanceof DoorBlock
                || block instanceof TrapDoorBlock
                || block instanceof FenceGateBlock
                || block instanceof ButtonBlock
                || block instanceof LeverBlock
                || block instanceof CakeBlock
                || block instanceof AbstractCandleBlock
                || block instanceof FlowerPotBlock
                || block instanceof CraftingTableBlock
                || block instanceof StonecutterBlock
                || block instanceof GrindstoneBlock
                || block instanceof LoomBlock
                || block instanceof CartographyTableBlock
                || block instanceof NoteBlock
                || block instanceof ComposterBlock
                || block instanceof AnvilBlock
                || block instanceof BasePressurePlateBlock
                || block instanceof TripWireHookBlock
                || block instanceof TargetBlock
                || block instanceof ObserverBlock;
    }

    /** 简单阶段禁止交互、需灵智及以上的方块：红石类、附魔台、锻造台、酿造台。 */
    public static boolean isForbiddenAtSimple(BlockState state) {
        Block block = state.getBlock();
        return block instanceof ButtonBlock
                || block instanceof LeverBlock
                || block instanceof DiodeBlock
                || block instanceof ObserverBlock
                || block instanceof DaylightDetectorBlock
                || block instanceof BasePressurePlateBlock
                || block instanceof TripWireHookBlock
                || block instanceof NoteBlock
                || block instanceof JukeboxBlock
                || block instanceof HopperBlock
                || block instanceof DispenserBlock
                || block instanceof DropperBlock
                || block instanceof TargetBlock
                || block instanceof SculkSensorBlock
                || block instanceof SculkShriekerBlock
                || block instanceof CrafterBlock
                || block instanceof EnchantingTableBlock
                || block instanceof SmithingTableBlock
                || block instanceof BrewingStandBlock;
    }

    /** 交互该方块所需的最低智力阶段；非功能方块返回 null（不限制）。 */
    public static MindLevel requiredForBlockInteraction(BlockState state) {
        if (!isFunctionalBlock(state)) {
            return null;
        }
        return isForbiddenAtSimple(state) ? MindLevel.WISE : MindLevel.SIMPLE;
    }
}
