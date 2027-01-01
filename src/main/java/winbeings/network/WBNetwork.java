package winbeings.network;

import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import winbeings.WinBeings;

public final class WBNetwork {
    private WBNetwork() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToServer(ChooseRacePayload.TYPE, ChooseRacePayload.STREAM_CODEC, ChooseRacePayload::handleData);
        registrar.playToClient(SyncRacePayload.TYPE, SyncRacePayload.STREAM_CODEC, SyncRacePayload::handleData);
        registrar.playToClient(OpenRaceGuiPayload.TYPE, OpenRaceGuiPayload.STREAM_CODEC, OpenRaceGuiPayload::handleData);
        registrar.playToClient(SyncMindPayload.TYPE, SyncMindPayload.STREAM_CODEC, SyncMindPayload::handleData);
        registrar.playToClient(SyncSpiritPayload.TYPE, SyncSpiritPayload.STREAM_CODEC, SyncSpiritPayload::handleData);
        registrar.playToClient(SyncManaPayload.TYPE, SyncManaPayload.STREAM_CODEC, SyncManaPayload::handleData);
        registrar.playToClient(SyncAppearancePayload.TYPE, SyncAppearancePayload.STREAM_CODEC, SyncAppearancePayload::handleData);
        registrar.playToServer(SaveAppearancePayload.TYPE, SaveAppearancePayload.STREAM_CODEC, SaveAppearancePayload::handleData);
        registrar.playToClient(OpenAppearanceGuiPayload.TYPE, OpenAppearanceGuiPayload.STREAM_CODEC, OpenAppearanceGuiPayload::handleData);
        registrar.playToClient(SyncClawthornPayload.TYPE, SyncClawthornPayload.STREAM_CODEC, SyncClawthornPayload::handleData);
        registrar.playToClient(SyncAbilityPayload.TYPE, SyncAbilityPayload.STREAM_CODEC, SyncAbilityPayload::handleData);
        registrar.playToServer(UseAbilityPayload.TYPE, UseAbilityPayload.STREAM_CODEC, UseAbilityPayload::handleData);
        registrar.playToServer(SwitchAbilityPayload.TYPE, SwitchAbilityPayload.STREAM_CODEC,
                SwitchAbilityPayload::handleData);
        registrar.playToClient(ChronicleStatePayload.TYPE, ChronicleStatePayload.STREAM_CODEC,
                ChronicleStatePayload::handleData);
        registrar.playToServer(ChronicleEditPayload.TYPE, ChronicleEditPayload.STREAM_CODEC,
                ChronicleEditPayload::handleData);
        registrar.playToClient(SyncTrapperGrabPayload.TYPE, SyncTrapperGrabPayload.STREAM_CODEC,
                SyncTrapperGrabPayload::handleData);
        registrar.playToServer(TrapperStrugglePayload.TYPE, TrapperStrugglePayload.STREAM_CODEC,
                TrapperStrugglePayload::handleData);
        registrar.playToClient(SyncTrapperGrabbedPayload.TYPE, SyncTrapperGrabbedPayload.STREAM_CODEC,
                SyncTrapperGrabbedPayload::handleData);
    }
}
