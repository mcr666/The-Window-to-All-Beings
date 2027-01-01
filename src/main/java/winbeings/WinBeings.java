package winbeings;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import winbeings.compat.CuriosCompat;
import winbeings.entity.WanderingTrapperEntity;
import winbeings.config.WBConfig;
import winbeings.config.WBServerConfig;
import winbeings.network.WBNetwork;
import winbeings.registry.WBAttachments;
import winbeings.registry.WBBlocks;
import winbeings.registry.WBCreativeTabs;
import winbeings.registry.WBEntities;
import winbeings.registry.WBItems;
import winbeings.registry.WBMobEffects;
import winbeings.registry.WBParticles;
import winbeings.registry.WBPotions;

@Mod(WinBeings.MODID)
public class WinBeings {
    public static final String MODID = "win_beings";
    public static final Logger LOGGER = LogManager.getLogger(WinBeings.class);

    public WinBeings(IEventBus modEventBus, ModContainer modContainer) {
        modContainer.registerConfig(ModConfig.Type.CLIENT, WBConfig.SPEC);
        modContainer.registerConfig(ModConfig.Type.SERVER, WBServerConfig.SPEC);
        WBBlocks.BLOCKS.register(modEventBus);
        WBBlocks.BLOCK_ENTITIES.register(modEventBus);
        WBItems.REGISTRY.register(modEventBus);
        WBEntities.REGISTRY.register(modEventBus);
        WBCreativeTabs.REGISTRY.register(modEventBus);
        WBMobEffects.REGISTRY.register(modEventBus);
        WBPotions.REGISTRY.register(modEventBus);
        WBParticles.REGISTRY.register(modEventBus);
        WBAttachments.REGISTRY.register(modEventBus);
        modEventBus.addListener(WBNetwork::register);
        modEventBus.addListener(WinBeings::commonSetup);
        modEventBus.addListener(WinBeings::registerAttributes);
    }

    private static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(WBEntities.WANDERING_TRAPPER.get(), WanderingTrapperEntity.createAttributes().build());
    }

    private static void commonSetup(FMLCommonSetupEvent event) {
        if (ModList.get().isLoaded("curios")) {
            event.enqueueWork(CuriosCompat::register);
        }
    }
}
