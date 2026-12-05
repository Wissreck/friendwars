package com.friendwars.client;

import com.friendwars.game.GameState;
import com.friendwars.game.MatchConfig;
import com.friendwars.game.TeamColor;
import com.friendwars.network.SyncMatchStatePayload;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import java.util.List;

public final class ClientMatchState {
    private static SyncMatchStatePayload latest = new SyncMatchStatePayload(
            GameState.IDLE,
            new MatchConfig(),
            "Ortaçağ Kalesi",
            "Elmas II",
            0,
            1,
            1,
            List.of(),
            -1,
            0,
            0,
            0,
            0,
            0,
            0,
            0,
            false
    );

    private ClientMatchState() {
    }

    public static void update(SyncMatchStatePayload payload) {
        latest = payload;
    }

    public static SyncMatchStatePayload get() {
        return latest;
    }

    public static SyncMatchStatePayload.TeamHudEntry getSelfTeamEntry() {
        TeamColor self = latest.getSelfTeam();
        if (self == null) return null;
        for (SyncMatchStatePayload.TeamHudEntry entry : latest.teams()) {
            if (entry.color() == self) {
                return entry;
            }
        }
        return null;
    }

    public static int countItem(PlayerEntity player, Item item) {
        if (player == null) return 0;
        int total = 0;
        for (int i = 0; i < player.getInventory().size(); i++) {
            ItemStack s = player.getInventory().getStack(i);
            if (s.isOf(item)) {
                total += s.getCount();
            }
        }
        return total;
    }
}
