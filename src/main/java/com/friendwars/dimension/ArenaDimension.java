package com.friendwars.dimension;

import com.friendwars.FriendWarsMod;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;

public final class ArenaDimension {
    public static final RegistryKey<World> ARENA_WORLD_KEY = RegistryKey.of(
            RegistryKeys.WORLD,
            Identifier.of(FriendWarsMod.MOD_ID, "arena")
    );

    public static final int ARENA_Y = 64;
    public static final int LOBBY_Y = 140;
    public static final int VOID_DEATH_Y = 20;

    private ArenaDimension() {
    }

    public static ServerWorld getArenaWorld(MinecraftServer server) {
        return server.getWorld(ARENA_WORLD_KEY);
    }
}
