package com.friendwars.item;

import com.friendwars.game.MatchManager;
import com.friendwars.game.TeamColor;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.LadderBlock;
import net.minecraft.item.Item;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

/**
 * Builds an instant 5x5x6 BedWars Compact Pop-up Tower with an interior ladder and crenellated top.
 */
public class PopupTowerItem extends Item {
    public PopupTowerItem(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        if (context.getWorld().isClient) {
            return ActionResult.SUCCESS;
        }
        if (!(context.getWorld() instanceof ServerWorld world) || !(context.getPlayer() instanceof ServerPlayerEntity player)) {
            return ActionResult.PASS;
        }

        MatchManager manager = MatchManager.getInstance();
        TeamColor team = manager.getPlayerTeam(player.getUuid());
        Block wool = team != null ? team.getWool() : Blocks.WHITE_WOOL;
        Direction facing = player.getHorizontalFacing();
        Direction back = facing.getOpposite();
        Direction right = facing.rotateYClockwise();

        BlockPos origin = context.getBlockPos().offset(context.getSide());

        // Build 5x5 tower walls (height 0..4) + floor at y=4 + battlements at y=5
        for (int y = 0; y <= 5; y++) {
            for (int f = 0; f <= 4; f++) {
                for (int s = -2; s <= 2; s++) {
                    boolean edge = (f == 0 || f == 4 || Math.abs(s) == 2);
                    BlockPos pos = origin.offset(facing, f).offset(right, s).up(y);

                    // Doorway on the side facing the player (f == 0, s == 0, y <= 1)
                    if (f == 0 && s == 0 && y <= 1) {
                        continue;
                    }
                    // Battlements on y == 5
                    if (y == 5) {
                        if (edge && (f + s) % 2 == 0) {
                            placeIfAir(world, manager, pos, wool.getDefaultState());
                        }
                        continue;
                    }
                    // Roof platform at y == 4 (leave ladder opening at f == 1, s == 0)
                    if (y == 4) {
                        if (!(f == 1 && s == 0)) {
                            placeIfAir(world, manager, pos, wool.getDefaultState());
                        }
                        continue;
                    }
                    // Outer walls for y = 0..3
                    if (edge) {
                        placeIfAir(world, manager, pos, wool.getDefaultState());
                    }
                }
            }
        }

        // Interior ladder column at f == 1, s == 0 against the front wall (f == 0)
        for (int y = 0; y <= 4; y++) {
            BlockPos ladderPos = origin.offset(facing, 1).up(y);
            BlockPos supportPos = origin.up(y);
            if (y >= 2) {
                placeIfAir(world, manager, supportPos, wool.getDefaultState());
            }
            if (world.getBlockState(ladderPos).isAir() && y >= 2) {
                BlockState ladderState = Blocks.LADDER.getDefaultState().with(LadderBlock.FACING, facing);
                world.setBlockState(ladderPos, ladderState, Block.NOTIFY_LISTENERS);
                manager.getPlacedBlockTracker().markPlaced(ladderPos);
            }
        }
        // Lower ladders attached to back of entrance pillar (f == 3 -> wall at f == 4)
        for (int y = 0; y <= 4; y++) {
            BlockPos ladderPos = origin.offset(facing, 3).up(y);
            if (world.getBlockState(ladderPos).isAir()) {
                BlockState ladderState = Blocks.LADDER.getDefaultState().with(LadderBlock.FACING, back);
                world.setBlockState(ladderPos, ladderState, Block.NOTIFY_LISTENERS);
                manager.getPlacedBlockTracker().markPlaced(ladderPos);
            }
        }

        world.playSound(null, origin, SoundEvents.BLOCK_WOOL_PLACE, SoundCategory.BLOCKS, 1.0F, 1.0F);
        if (!player.getAbilities().creativeMode) {
            context.getStack().decrement(1);
        }
        return ActionResult.CONSUME;
    }

    private void placeIfAir(ServerWorld world, MatchManager manager, BlockPos pos, BlockState state) {
        if (world.getBlockState(pos).isAir()) {
            world.setBlockState(pos, state, Block.NOTIFY_LISTENERS);
            manager.getPlacedBlockTracker().markPlaced(pos);
        }
    }
}
