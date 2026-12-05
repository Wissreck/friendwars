package com.friendwars.game;

import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.Optional;

/**
 * Modular game-mode contract so BedWars is implemented now while EggWars and SkyWars
 * can plug into the same 16-theme arena and match engine later.
 */
public interface GameMode {
    String getId();

    String getDisplayName();

    void onMatchStart(MatchManager manager, ServerWorld arenaWorld);

    void onTick(MatchManager manager, ServerWorld arenaWorld, long matchTick);

    boolean onBlockBreak(MatchManager manager, ServerWorld arenaWorld, ServerPlayerEntity player, BlockPos pos);

    void onPlayerDeath(MatchManager manager, ServerWorld arenaWorld, ServerPlayerEntity victim, ServerPlayerEntity killer);

    Optional<TeamColor> checkWinner(MatchManager manager);

    void onMatchEnd(MatchManager manager, ServerWorld arenaWorld);
}
