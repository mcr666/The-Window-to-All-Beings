package winbeings.event;

import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import winbeings.WinBeings;
import winbeings.neck.FeralNeckSupportService;

/**
 * 兽性颈托：每 tick 将佩戴者的头部俯仰夹回锁定范围（覆盖形态切换、装备变化等场景）。
 */
@EventBusSubscriber(modid = WinBeings.MODID)
public final class FeralNeckSupportEvents {
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (!FeralNeckSupportService.isNeckLocked(player)) {
            return;
        }
        float clamped = FeralNeckSupportService.clampPitch(player, player.getXRot());
        if (clamped != player.getXRot()) {
            player.setXRot(clamped);
        }
        float oldClamped = FeralNeckSupportService.clampPitch(player, player.xRotO);
        if (oldClamped != player.xRotO) {
            player.xRotO = oldClamped;
        }
    }

    private FeralNeckSupportEvents() {
    }
}
