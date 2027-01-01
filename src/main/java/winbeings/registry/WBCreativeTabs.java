package winbeings.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import winbeings.WinBeings;

/**
 * 本模组的创造模式物品分类栏，使用述灵作为图标。
 */
public final class WBCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> REGISTRY =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, WinBeings.MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN = REGISTRY.register("main",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.win_beings.main"))
                    .icon(() -> new ItemStack(WBItems.SPIRIT_TELLER.get()))
                    .displayItems((parameters, output) -> {
                        output.accept(WBItems.SPIRIT_TELLER.get());
                        output.accept(WBItems.CHRONICLE.get());
                        output.accept(WBItems.CLAWTHORN.get());
                        output.accept(WBItems.RAINBOW_FLOWER.get());
                        output.accept(WBItems.FERALIZING_COLLAR.get());
                        output.accept(WBItems.SPIRIT_LOCKER_COLLAR.get());
                        output.accept(WBItems.COLLAR.get());
                        output.accept(WBItems.TAMING_COLLAR.get());
                        output.accept(WBItems.FERAL_NECK_SUPPORT.get());
                        output.accept(WBItems.LOST_REMNANT_SOUL.get());
                        output.accept(WBItems.BROKEN_REMNANT_SOUL.get());
                        output.accept(WBItems.BEAST_SOUL.get());
                        output.accept(WBItems.CURSE_ESSENCE.get());
                        output.accept(WBItems.SOUL_FLAYER.get());
                        output.accept(WBItems.SPIRIT_BOTTLE.get());
                        output.accept(WBItems.BEAR_TRAP.get());
                        output.accept(WBItems.CURSED_BEAR_TRAP.get());
                        output.accept(WBItems.WANDERING_TRAPPER_SPAWN_EGG.get());
                        output.accept(PotionContents.createItemStack(Items.POTION, WBPotions.CULTIVATION));
                        output.accept(PotionContents.createItemStack(Items.SPLASH_POTION, WBPotions.CULTIVATION));
                        output.accept(PotionContents.createItemStack(Items.LINGERING_POTION, WBPotions.CULTIVATION));
                        output.accept(PotionContents.createItemStack(Items.TIPPED_ARROW, WBPotions.CULTIVATION));
                    })
                    .build());

    private WBCreativeTabs() {
    }
}
