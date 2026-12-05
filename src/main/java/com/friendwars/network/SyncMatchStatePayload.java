package com.friendwars.network;

import com.friendwars.FriendWarsMod;
import com.friendwars.game.GameState;
import com.friendwars.game.MatchConfig;
import com.friendwars.game.TeamColor;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;

public record SyncMatchStatePayload(
        GameState state,
        MatchConfig config,
        String activeMapName,
        String nextEventLabel,
        int secondsUntilNextEvent,
        int diamondTier,
        int emeraldTier,
        List<TeamHudEntry> teams,
        int selfTeamOrdinal,
        int kills,
        int finalKills,
        int bedsBroken,
        int respawnSeconds,
        int armorTier,
        int pickaxeTier,
        int axeTier,
        boolean hasShears
) implements CustomPayload {

    public record TeamHudEntry(
            TeamColor color,
            boolean bedAlive,
            int aliveCount,
            boolean eliminated,
            int sharpnessLevel,
            int protectionLevel,
            int hasteLevel,
            int forgeLevel,
            boolean healPool,
            boolean emeraldForge,
            int trapCount
    ) {
        public void write(RegistryByteBuf buf) {
            buf.writeEnumConstant(color);
            buf.writeBoolean(bedAlive);
            buf.writeVarInt(aliveCount);
            buf.writeBoolean(eliminated);
            buf.writeVarInt(sharpnessLevel);
            buf.writeVarInt(protectionLevel);
            buf.writeVarInt(hasteLevel);
            buf.writeVarInt(forgeLevel);
            buf.writeBoolean(healPool);
            buf.writeBoolean(emeraldForge);
            buf.writeVarInt(trapCount);
        }

        public static TeamHudEntry read(RegistryByteBuf buf) {
            return new TeamHudEntry(
                    buf.readEnumConstant(TeamColor.class),
                    buf.readBoolean(),
                    buf.readVarInt(),
                    buf.readBoolean(),
                    buf.readVarInt(),
                    buf.readVarInt(),
                    buf.readVarInt(),
                    buf.readVarInt(),
                    buf.readBoolean(),
                    buf.readBoolean(),
                    buf.readVarInt()
            );
        }
    }

    public static final CustomPayload.Id<SyncMatchStatePayload> ID =
            new CustomPayload.Id<>(Identifier.of(FriendWarsMod.MOD_ID, "sync_match_state"));

    public static final PacketCodec<RegistryByteBuf, SyncMatchStatePayload> CODEC =
            PacketCodec.of(SyncMatchStatePayload::write, SyncMatchStatePayload::read);

    private void write(RegistryByteBuf buf) {
        buf.writeEnumConstant(state);
        config.writeBuf(buf);
        buf.writeString(activeMapName);
        buf.writeString(nextEventLabel);
        buf.writeVarInt(secondsUntilNextEvent);
        buf.writeVarInt(diamondTier);
        buf.writeVarInt(emeraldTier);
        buf.writeVarInt(teams.size());
        for (TeamHudEntry entry : teams) {
            entry.write(buf);
        }
        buf.writeVarInt(selfTeamOrdinal);
        buf.writeVarInt(kills);
        buf.writeVarInt(finalKills);
        buf.writeVarInt(bedsBroken);
        buf.writeVarInt(respawnSeconds);
        buf.writeVarInt(armorTier);
        buf.writeVarInt(pickaxeTier);
        buf.writeVarInt(axeTier);
        buf.writeBoolean(hasShears);
    }

    private static SyncMatchStatePayload read(RegistryByteBuf buf) {
        GameState state = buf.readEnumConstant(GameState.class);
        MatchConfig config = MatchConfig.readBuf(buf);
        String activeMapName = buf.readString();
        String nextEventLabel = buf.readString();
        int secondsUntilNext = buf.readVarInt();
        int diamondTier = buf.readVarInt();
        int emeraldTier = buf.readVarInt();
        int count = buf.readVarInt();
        List<TeamHudEntry> teams = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            teams.add(TeamHudEntry.read(buf));
        }
        int selfTeamOrd = buf.readVarInt();
        int kills = buf.readVarInt();
        int finalKills = buf.readVarInt();
        int bedsBroken = buf.readVarInt();
        int respawnSeconds = buf.readVarInt();
        int armorTier = buf.readVarInt();
        int pickaxeTier = buf.readVarInt();
        int axeTier = buf.readVarInt();
        boolean hasShears = buf.readBoolean();
        return new SyncMatchStatePayload(
                state, config, activeMapName, nextEventLabel, secondsUntilNext,
                diamondTier, emeraldTier, teams, selfTeamOrd,
                kills, finalKills, bedsBroken, respawnSeconds,
                armorTier, pickaxeTier, axeTier, hasShears
        );
    }

    public TeamColor getSelfTeam() {
        TeamColor[] all = TeamColor.values();
        return (selfTeamOrdinal >= 0 && selfTeamOrdinal < all.length) ? all[selfTeamOrdinal] : null;
    }

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
