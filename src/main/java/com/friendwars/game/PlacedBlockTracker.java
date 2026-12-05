package com.friendwars.game;

import net.minecraft.util.math.BlockPos;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * Tracks blocks placed by players during a match so only player-built blocks (and enemy beds) can be broken.
 */
public class PlacedBlockTracker {
    private final Set<BlockPos> placedBlocks = new HashSet<>();

    public void markPlaced(BlockPos pos) {
        placedBlocks.add(pos.toImmutable());
    }

    public void unmark(BlockPos pos) {
        placedBlocks.remove(pos);
    }

    public boolean isPlayerPlaced(BlockPos pos) {
        return placedBlocks.contains(pos);
    }

    public Set<BlockPos> getAllPlaced() {
        return Collections.unmodifiableSet(placedBlocks);
    }

    public void clear() {
        placedBlocks.clear();
    }
}
