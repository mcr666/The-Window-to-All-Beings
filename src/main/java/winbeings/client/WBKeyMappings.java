package winbeings.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import org.lwjgl.glfw.GLFW;
import winbeings.WinBeings;

@EventBusSubscriber(modid = WinBeings.MODID, value = Dist.CLIENT)
public final class WBKeyMappings {
    public static final String CATEGORY = "key.categories.win_beings";

    public static final KeyMapping SPIRIT_TELLER = new KeyMapping(
            "key.win_beings.spirit_teller",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_Y,
            CATEGORY);

    public static final KeyMapping ABILITY = new KeyMapping(
            "key.win_beings.ability",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_R,
            CATEGORY);

    public static final KeyMapping SWITCH_ABILITY = new KeyMapping(
            "key.win_beings.switch_ability",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_G,
            CATEGORY);

    @SubscribeEvent
    public static void register(RegisterKeyMappingsEvent event) {
        event.register(SPIRIT_TELLER);
        event.register(ABILITY);
        event.register(SWITCH_ABILITY);
    }

    private WBKeyMappings() {
    }
}
