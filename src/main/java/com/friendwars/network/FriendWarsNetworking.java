package com.friendwars.network;

import com.friendwars.game.MatchManager;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.network.ServerPlayerEntity;

public final class FriendWarsNetworking {
    private FriendWarsNetworking() {
    }

    public static void registerPayloadsAndServerReceivers() {
        // S2C
        PayloadTypeRegistry.playS2C().register(SyncMatchStatePayload.ID, SyncMatchStatePayload.CODEC);
        PayloadTypeRegistry.playS2C().register(OpenScreenPayload.ID, OpenScreenPayload.CODEC);

        // C2S
        PayloadTypeRegistry.playC2S().register(UpdateMatchConfigPayload.ID, UpdateMatchConfigPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(BuyShopItemPayload.ID, BuyShopItemPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(BuyTeamUpgradePayload.ID, BuyTeamUpgradePayload.CODEC);
        PayloadTypeRegistry.playC2S().register(SelectTeamPayload.ID, SelectTeamPayload.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(UpdateMatchConfigPayload.ID, (payload, context) -> {
            ServerPlayerEntity player = context.player();
            context.server().execute(() -> {
                MatchManager manager = MatchManager.getInstance();
                manager.applyConfigUpdate(player, payload.config());
                if (payload.startImmediately()) {
                    manager.startMatch(context.server(), player);
                }
            });
        });

        ServerPlayNetworking.registerGlobalReceiver(BuyShopItemPayload.ID, (payload, context) -> {
            ServerPlayerEntity player = context.player();
            context.server().execute(() -> MatchManager.getInstance().handleShopPurchase(player, payload.entryId()));
        });

        ServerPlayNetworking.registerGlobalReceiver(BuyTeamUpgradePayload.ID, (payload, context) -> {
            ServerPlayerEntity player = context.player();
            context.server().execute(() -> MatchManager.getInstance().handleTeamUpgradePurchase(player, payload.upgradeId()));
        });

        ServerPlayNetworking.registerGlobalReceiver(SelectTeamPayload.ID, (payload, context) -> {
            ServerPlayerEntity player = context.player();
            context.server().execute(() -> MatchManager.getInstance().assignPlayerTeam(player, payload.color()));
        });
    }

    public static void sendOpenScreen(ServerPlayerEntity player, OpenScreenPayload.ScreenKind kind) {
        MatchManager.getInstance().syncStateToPlayer(player);
        if (ServerPlayNetworking.canSend(player, OpenScreenPayload.ID)) {
            ServerPlayNetworking.send(player, new OpenScreenPayload(kind));
        }
    }

    public static void sendSyncState(ServerPlayerEntity player, SyncMatchStatePayload payload) {
        if (ServerPlayNetworking.canSend(player, SyncMatchStatePayload.ID)) {
            ServerPlayNetworking.send(player, payload);
        }
    }
}
