package com.friendwars.client;

import com.friendwars.client.hud.BedWarsHudOverlay;
import com.friendwars.client.screen.ItemShopScreen;
import com.friendwars.client.screen.MatchConfigScreen;
import com.friendwars.client.screen.TeamUpgradeScreen;
import com.friendwars.network.OpenScreenPayload;
import com.friendwars.network.SyncMatchStatePayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;

public class FriendWarsClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        HudRenderCallback.EVENT.register(new BedWarsHudOverlay());

        ClientPlayNetworking.registerGlobalReceiver(SyncMatchStatePayload.ID, (payload, context) ->
                context.client().execute(() -> ClientMatchState.update(payload)));

        ClientPlayNetworking.registerGlobalReceiver(OpenScreenPayload.ID, (payload, context) ->
                context.client().execute(() -> {
                    switch (payload.kind()) {
                        case ITEM_SHOP -> context.client().setScreen(new ItemShopScreen());
                        case TEAM_UPGRADES -> context.client().setScreen(new TeamUpgradeScreen());
                        case MATCH_CONFIG -> context.client().setScreen(new MatchConfigScreen());
                    }
                }));
    }
}
