package com.friendwars.dimension;

import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

/**
 * Tracks all blocks placed during map generation and gameplay in the void arena
 * so resets are instant and leave zero leftover blocks or entities.
 */
public class ArenaCleaner {
    private final Set<BlockPos> arenaBlocks = new HashSet<>();

    public void recordBlock(BlockPos pos) {
        arenaBlocks.add(pos.toImmutable());
    }

    public void clearAll(ServerWorld world, Collection<BlockPos> extraPlacedBlocks) {
        BlockPos.Mutable mutable = new BlockPos.Mutable();
        for (BlockPos pos : extraPlacedBlocks) {
            mutable.set(pos);
            if (!world.getBlockState(mutable).isAir()) {
                world.setBlockState(mutable, Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS);
            }
        }
        for (BlockPos pos : arenaBlocks) {
            mutable.set(pos);
            if (!world.getBlockState(mutable).isAir()) {
                world.setBlockState(mutable, Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS);
            }
        }
        arenaBlocks.clear();

        // Remove all non-player entities inside the arena bounding box
        Box arenaBox = new Box(-160, 0, -160, 160, 200, 160);
        for (Entity entity : world.getEntitiesByClass(Entity.class, arenaBox, e -> !(e instanceof PlayerEntity))) {
            entity.discard();
        }
    }
}
