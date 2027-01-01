package winbeings.registry;

import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import winbeings.WinBeings;
import winbeings.item.ChronicleItem;
import winbeings.item.ClawthornItem;
import winbeings.item.CollarItem;
import winbeings.item.RainbowFlowerItem;
import winbeings.item.SpiritBottleItem;
import winbeings.item.SpiritTellerItem;

public final class WBItems {
    public static final DeferredRegister.Items REGISTRY = DeferredRegister.createItems(WinBeings.MODID);

    public static final DeferredItem<Item> SPIRIT_TELLER = REGISTRY.register(
            "spirit_teller",
            () -> new SpiritTellerItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    /** 迷失的残魂（移植自 Murmol），用于酿造修炼药水。 */
    public static final DeferredItem<Item> LOST_REMNANT_SOUL = REGISTRY.register(
            "lost_remnant_soul",
            () -> new Item(new Item.Properties().stacksTo(16).rarity(Rarity.RARE)));

    /** 野性项圈：佩戴时智力不再自然增长，并以每秒 0.1 点减少。 */
    public static final DeferredItem<Item> FERALIZING_COLLAR = REGISTRY.register(
            "feralizing_collar",
            () -> new CollarItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE), true));

    /** 缚灵项圈：佩戴时灵力不会以任何方式增长，也不会减少。 */
    public static final DeferredItem<Item> SPIRIT_LOCKER_COLLAR = REGISTRY.register(
            "spirit_locker_collar",
            () -> new CollarItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE), true));

    /** 普通项圈：无诅咒、无特殊效果，可由皮革与铁锭合成。 */
    public static final DeferredItem<Item> COLLAR = REGISTRY.register(
            "collar",
            () -> new CollarItem(new Item.Properties().stacksTo(1), false));

    /** 驯服项圈：自带绑定诅咒，可被其他玩家用拴绳牵走并拴在栅栏上。 */
    public static final DeferredItem<Item> TAMING_COLLAR = REGISTRY.register(
            "taming_collar",
            () -> new CollarItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE), true));

    /** 妖兽的残魂（移植自 Murmol），由 8 个迷失的残魂合成。 */
    public static final DeferredItem<Item> BEAST_SOUL = REGISTRY.register(
            "beast_soul",
            () -> new Item(new Item.Properties().stacksTo(16).rarity(Rarity.RARE)));

    /** 生灵之瓶：类似原版附魔之瓶，投掷后生成 1~10 点的“灵”实体。 */
    public static final DeferredItem<Item> SPIRIT_BOTTLE = REGISTRY.register(
            "spirit_bottle",
            () -> new SpiritBottleItem(new Item.Properties().stacksTo(64)));

    /** 爪棘果（合并移植自合金爪尖与魔法肉球）：食用后切换掌 / 脚底的肉垫与爪尖。 */
    public static final DeferredItem<Item> CLAWTHORN = REGISTRY.register(
            "claw_fruit",
            () -> new ClawthornItem(new Item.Properties().stacksTo(16).food(new FoodProperties.Builder()
                    .nutrition(0).saturationModifier(0.0F).alwaysEdible().build())));

    /** 捕兽夹：困住非人类生物与兽形玩家的陷阱方块。 */
    public static final DeferredItem<BlockItem> BEAR_TRAP = REGISTRY.register(
            "bear_trap",
            () -> new BlockItem(WBBlocks.BEAR_TRAP.get(), new Item.Properties()));

    /** 彩虹之花：使用后打开调色界面，确认时消耗；名称、描述与贴图彩虹渐变。 */
    public static final DeferredItem<Item> RAINBOW_FLOWER = REGISTRY.register(
            "rainbow_flower",
            () -> new RainbowFlowerItem(new Item.Properties().stacksTo(16).rarity(Rarity.RARE)));

    /** 岁月史书：史诗稀有度管理员物品，可打开目标玩家的种族、智力、灵力与能力设置界面。 */
    public static final DeferredItem<Item> CHRONICLE = REGISTRY.register(
            "chronicle",
            () -> new ChronicleItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    private WBItems() {
    }
}
