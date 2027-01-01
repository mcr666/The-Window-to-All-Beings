package winbeings.network;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import winbeings.ability.AbilityService;
import winbeings.appearance.AppearanceData;
import winbeings.appearance.AppearanceService;
import winbeings.clawthorn.ClawthornService;
import winbeings.client.gui.AppearanceScreen;
import winbeings.client.gui.ChronicleScreen;
import winbeings.client.gui.RaceSelectionScreen;
import winbeings.client.gui.SpiritTellerScreen;
import winbeings.client.trapper.TrapperGrabClientState;
import winbeings.mind.MindService;
import winbeings.race.RaceService;
import winbeings.spirit.SpiritService;
import winbeings.spirit.SpiritMana;

/**
 * 客户端网络包处理入口。仅客户端线程调用。
 */
@OnlyIn(Dist.CLIENT)
public final class WinBeingsClientHooks {
    private WinBeingsClientHooks() {
    }

    public static void handleSync(SyncRacePayload message) {
        RaceService.rememberClientRace(message.entityId(), message.raceId());
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player != null && player.getId() == message.entityId()) {
            player.refreshDimensions();
            if (RaceService.isChosen(player) && minecraft.screen instanceof RaceSelectionScreen) {
                minecraft.setScreen(new SpiritTellerScreen());
            }
        }
    }

    public static void handleOpenRaceGui() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null) {
            minecraft.setScreen(new RaceSelectionScreen());
        }
    }

    public static void handleMindSync(SyncMindPayload message) {
        MindService.rememberClientMind(message.entityId(), message.points());
        if (message.showPopup()) {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.player != null && minecraft.player.getId() == message.entityId()) {
                winbeings.client.hud.MindChangeHud.trigger();
            }
        }
    }

    public static void handleSpiritSync(SyncSpiritPayload message) {
        boolean visualChanged = SpiritService.rememberClientSpirit(message.entityId(), message.stageId(),
                message.levelInStage(), message.cultivationProgress(), message.humanForm());
        if (!visualChanged) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null) {
            net.minecraft.world.entity.Entity entity = minecraft.level.getEntity(message.entityId());
            if (entity != null) {
                entity.refreshDimensions();
            }
        }
    }

    public static void handleManaSync(SyncManaPayload message) {
        SpiritMana.rememberClientMana(message.entityId(), message.currentMana(), message.maxMana());
    }

    public static void handleAppearanceSync(SyncAppearancePayload message) {
        AppearanceService.rememberClientAppearance(message.entityId(), new AppearanceData(
                message.primary(), message.secondary(), message.third(), message.iris(), message.pupil(), message.pawPads(), message.size()));
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && minecraft.player.getId() == message.entityId()) {
            minecraft.player.refreshDimensions();
        }
    }

    public static void handleOpenAppearanceGui(OpenAppearanceGuiPayload message) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null) {
            minecraft.setScreen(new AppearanceScreen(message.consumeRainbowFlower()));
        }
    }

    public static void handleClawthornSync(SyncClawthornPayload message) {
        ClawthornService.rememberClientState(message.entityId(), message.active());
    }

    public static void handleAbilitySync(SyncAbilityPayload message) {
        AbilityService.rememberClientAbility(message.entityId(), message.owned(), message.selected());
    }

    public static void handleTrapperGrabSync(SyncTrapperGrabPayload message) {
        TrapperGrabClientState.update(message.active(), message.currentKey(), message.strength(),
                message.ticksGrabbed());
    }

    public static void handleTrapperGrabbedSync(SyncTrapperGrabbedPayload message) {
        TrapperGrabClientState.setEntityGrabbed(message.entityId(), message.grabbed());
    }

    public static void handleChronicleState(ChronicleStatePayload message) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return;
        }
        if (minecraft.screen instanceof ChronicleScreen screen
                && screen.targetUuid().equals(message.targetUuid())) {
            screen.updateState(message);
        } else {
            minecraft.setScreen(new ChronicleScreen(message));
        }
    }
}
