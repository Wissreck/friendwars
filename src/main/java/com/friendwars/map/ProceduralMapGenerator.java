package com.friendwars.map;

import com.friendwars.FriendWarsMod;
import com.friendwars.dimension.ArenaCleaner;
import com.friendwars.dimension.ArenaDimension;
import com.friendwars.game.IslandStyle;
import com.friendwars.game.PlacedBlockTracker;
import net.minecraft.block.BedBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.enums.BedPart;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.structure.StructurePlacementData;
import net.minecraft.structure.StructureTemplate;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.Optional;

/**
 * Generates any of the 16 themed arenas procedurally inside the void dimension,
 * scaling cleanly between compact single-player Solo islands, Standard team islands,
 * and Mega fortress islands — with optional .nbt structure override support.
 */
public class ProceduralMapGenerator {

    private final ArenaCleaner cleaner;

    public ProceduralMapGenerator(ArenaCleaner cleaner) {
        this.cleaner = cleaner;
    }

    public void buildLobbyPlatform(ServerWorld world, MapTheme theme) {
        int y = ArenaDimension.LOBBY_Y;
        int radius = 9;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                int distSq = dx * dx + dz * dz;
                if (distSq <= radius * radius) {
                    BlockPos floorPos = new BlockPos(dx, y, dz);
                    Block block = (distSq >= (radius - 1) * (radius - 1))
                            ? theme.getPrimaryFloor()
                            : ((dx + dz) % 2 == 0 ? Blocks.TINTED_GLASS : Blocks.WHITE_STAINED_GLASS);
                    place(world, floorPos, block.getDefaultState());

                    if (distSq >= (radius - 1) * (radius - 1) && (Math.abs(dx) == radius || Math.abs(dz) == radius)) {
                        place(world, floorPos.up(), theme.getSlabBlock().getDefaultState());
                    }
                }
            }
        }
        for (int sx : new int[]{-5, 5}) {
            for (int sz : new int[]{-5, 5}) {
                place(world, new BlockPos(sx, y + 1, sz), theme.getPillarBlock().getDefaultState());
                place(world, new BlockPos(sx, y + 2, sz), theme.getPillarBlock().getDefaultState());
                place(world, new BlockPos(sx, y + 3, sz), theme.getLightBlock().getDefaultState());
            }
        }
    }

    public void generateArena(ServerWorld world, MapTheme theme, MapLayout layout) {
        Identifier schematicId = Identifier.of(FriendWarsMod.MOD_ID, "maps/" + theme.getStructureId());
        Optional<StructureTemplate> customTemplate = world.getStructureTemplateManager().getTemplate(schematicId);
        if (customTemplate.isPresent()) {
            StructureTemplate template = customTemplate.get();
            BlockPos origin = layout.getMidCenter().add(-template.getSize().getX() / 2, -4, -template.getSize().getZ() / 2);
            template.place(world, origin, origin, new StructurePlacementData(), world.getRandom(), Block.NOTIFY_LISTENERS);
        } else {
            buildMidIsland(world, theme, layout.getMidCenter(), layout);
            for (BlockPos diamondPos : layout.getDiamondGenerators()) {
                buildDiamondIsland(world, theme, diamondPos.down(), layout.getIslandStyle());
            }
            for (MapLayout.TeamIslandLayout island : layout.getTeamIslands()) {
                buildTeamIsland(world, theme, island, layout.getIslandStyle());
            }
        }
    }

    /**
     * Wraps a bed in a classic 1-layer Oak Planks + Team Wool Rush defense and registers
     * those blocks in PlacedBlockTracker so enemies can mine or blast them.
     */
    public void buildAutoBedDefense(ServerWorld world, MapLayout.TeamIslandLayout island, PlacedBlockTracker tracker) {
        Block wool = island.color().getWool();
        BlockPos[] bedParts = {island.bedFootPos(), island.bedHeadPos()};
        for (BlockPos part : bedParts) {
            for (Direction dir : Direction.values()) {
                if (dir == Direction.DOWN) continue;
                BlockPos target = part.offset(dir);
                if (target.equals(island.bedFootPos()) || target.equals(island.bedHeadPos())) continue;
                if (world.getBlockState(target).isAir()) {
                    Block block = (dir == Direction.UP) ? wool : Blocks.OAK_PLANKS;
                    world.setBlockState(target, block.getDefaultState(), Block.NOTIFY_LISTENERS);
                    tracker.markPlaced(target);
                }
            }
        }
    }

    private void buildTeamIsland(ServerWorld world, MapTheme theme, MapLayout.TeamIslandLayout island, IslandStyle style) {
        BlockPos c = island.center();
        int radius = style.getIslandRadius();
        boolean soloCompact = (style == IslandStyle.SOLO_COMPACT);

        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                int dist = Math.max(Math.abs(dx), Math.abs(dz));
                double euclid = Math.hypot(dx, dz);
                if (euclid <= radius + 0.4) {
                    boolean border = euclid >= radius - 1.1;
                    Block floor = border ? theme.getTrimBlock() : ((dx + dz) % 3 == 0 ? theme.getSecondaryBlock() : theme.getPrimaryFloor());
                    place(world, c.add(dx, 0, dz), floor.getDefaultState());

                    int depth = Math.max(1, (int) Math.round((radius - euclid) * (soloCompact ? 0.75 : 0.85)));
                    for (int dy = 1; dy <= depth; dy++) {
                        Block under = (dy == 1) ? theme.getSecondaryBlock() : theme.getPillarBlock();
                        place(world, c.add(dx, -dy, dz), under.getDefaultState());
                    }

                    if (dist == radius - 2 && (Math.abs(dx) <= 2 || Math.abs(dz) <= 2)) {
                        place(world, c.add(dx, 0, dz), island.color().getTerracotta().getDefaultState());
                    }
                }
            }
        }

        Direction towardMid = island.towardCenter();
        Direction away = towardMid.getOpposite();
        Direction left = towardMid.rotateYCounterclockwise();
        Direction right = towardMid.rotateYClockwise();

        // Forge basin behind spawn
        BlockPos forgeFloor = island.forgePos().down();
        place(world, forgeFloor, Blocks.IRON_BLOCK.getDefaultState());
        for (Direction d : Direction.Type.HORIZONTAL) {
            place(world, forgeFloor.offset(d), theme.getTrimBlock().getDefaultState());
        }

        // Back wall behind forge scaled for solo compact vs standard/mega islands
        int backOffset = soloCompact ? 4 : (style == IslandStyle.MEGA ? 8 : 7);
        int halfWidth = soloCompact ? 2 : (style == IslandStyle.MEGA ? 5 : 4);
        int baseHeight = soloCompact ? 3 : 4;
        BlockPos backCenter = c.offset(away, backOffset);
        for (int side = -halfWidth; side <= halfWidth; side++) {
            BlockPos wallBase = backCenter.offset(right, side);
            int wallHeight = (Math.abs(side) == halfWidth) ? baseHeight + 1 : baseHeight;
            for (int h = 1; h <= wallHeight; h++) {
                Block wallBlock = (Math.abs(side) == halfWidth) ? theme.getPillarBlock()
                        : (h == 2 && Math.abs(side) <= 1 ? island.color().getWool() : theme.getSecondaryBlock());
                place(world, wallBase.up(h), wallBlock.getDefaultState());
            }
            if (Math.abs(side) == halfWidth) {
                place(world, wallBase.up(wallHeight + 1), theme.getLightBlock().getDefaultState());
            }
        }

        // Roof canopy over spawn/forge
        int roofBack = soloCompact ? 3 : 4;
        buildTeamRoofFeature(world, theme, c.offset(away, roofBack), right, halfWidth, baseHeight + 1, island.color().getStainedGlass());

        // Shop pedestals & lighting
        place(world, island.itemShopPos().down(), island.color().getWool().getDefaultState());
        place(world, island.upgradeShopPos().down(), island.color().getWool().getDefaultState());
        place(world, island.itemShopPos().offset(left, 1).up(2), theme.getLightBlock().getDefaultState());
        place(world, island.upgradeShopPos().offset(right, 1).up(2), theme.getLightBlock().getDefaultState());

        // Team chest & Ender chest
        place(world, island.teamChestPos(), Blocks.CHEST.getDefaultState());
        place(world, island.enderChestPos(), Blocks.ENDER_CHEST.getDefaultState());

        // Bed pedestal & actual two-part BedBlock
        place(world, island.bedFootPos().down(), island.color().getWool().getDefaultState());
        place(world, island.bedHeadPos().down(), island.color().getWool().getDefaultState());
        placeBed(world, island.bedFootPos(), island.bedHeadPos(), towardMid, island.color().getBed());
    }

    private void buildTeamRoofFeature(ServerWorld world, MapTheme theme, BlockPos base, Direction right,
                                      int halfWidth, int roofY, Block teamGlass) {
        switch (theme.getStyle()) {
            case PAGODA, PAVILION -> {
                for (int s = -halfWidth; s <= halfWidth; s++) {
                    place(world, base.offset(right, s).up(roofY), theme.getSlabBlock().getDefaultState());
                    if (Math.abs(s) <= Math.max(1, halfWidth - 2)) {
                        place(world, base.offset(right, s).up(roofY + 1), theme.getAccentBlock().getDefaultState());
                    }
                }
            }
            case PYRAMID, OBELISK -> {
                int w = Math.max(2, halfWidth - 1);
                for (int s = -w; s <= w; s++) {
                    place(world, base.offset(right, s).up(roofY), theme.getPrimaryFloor().getDefaultState());
                }
                for (int s = -1; s <= 1; s++) {
                    place(world, base.offset(right, s).up(roofY + 1), theme.getAccentBlock().getDefaultState());
                }
                place(world, base.up(roofY + 2), theme.getLightBlock().getDefaultState());
            }
            case SHIP -> {
                for (int h = 1; h <= roofY + 3; h++) {
                    place(world, base.up(h), theme.getPillarBlock().getDefaultState());
                }
                int sailW = Math.max(2, halfWidth - 1);
                for (int s = -sailW; s <= sailW; s++) {
                    place(world, base.offset(right, s).up(roofY + 1), teamGlass.getDefaultState());
                    place(world, base.offset(right, s).up(roofY + 2), theme.getPrimaryFloor().getDefaultState());
                }
            }
            default -> {
                for (int s = -halfWidth; s <= halfWidth; s++) {
                    place(world, base.offset(right, s).up(roofY), (Math.abs(s) % 2 == 0 ? theme.getTrimBlock() : theme.getSlabBlock()).getDefaultState());
                }
                place(world, base.up(roofY + 1), theme.getLightBlock().getDefaultState());
            }
        }
    }

    private void buildDiamondIsland(ServerWorld world, MapTheme theme, BlockPos center, IslandStyle style) {
        int radius = (style == IslandStyle.SOLO_COMPACT) ? 3 : 4;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                double d = Math.hypot(dx, dz);
                if (d <= radius + 0.3) {
                    Block b = (d >= radius - 0.9) ? theme.getTrimBlock() : theme.getPrimaryFloor();
                    place(world, center.add(dx, 0, dz), b.getDefaultState());
                    int depth = Math.max(1, (int) Math.round((radius - d) * 0.9));
                    for (int dy = 1; dy <= depth; dy++) {
                        place(world, center.add(dx, -dy, dz), theme.getSecondaryBlock().getDefaultState());
                    }
                }
            }
        }

        place(world, center, Blocks.DIAMOND_BLOCK.getDefaultState());

        int pOff = radius - 1;
        for (int sx : new int[]{-pOff, pOff}) {
            for (int sz : new int[]{-pOff, pOff}) {
                place(world, center.add(sx, 1, sz), theme.getPillarBlock().getDefaultState());
                place(world, center.add(sx, 2, sz), theme.getPillarBlock().getDefaultState());
                place(world, center.add(sx, 3, sz), theme.getLightBlock().getDefaultState());
            }
        }
    }

    private void buildMidIsland(ServerWorld world, MapTheme theme, BlockPos center, MapLayout layout) {
        int radius = switch (layout.getIslandStyle()) {
            case SOLO_COMPACT -> 11;
            case MEGA -> 16;
            default -> 14;
        };
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                double d = Math.hypot(dx, dz);
                if (d <= radius + 0.35) {
                    Block floor;
                    if (d >= radius - 1.2) {
                        floor = theme.getTrimBlock();
                    } else if (d <= 4.5) {
                        floor = theme.getAccentBlock();
                    } else if ((Math.abs(dx) <= 1 || Math.abs(dz) <= 1)) {
                        floor = theme.getSecondaryBlock();
                    } else {
                        floor = theme.getPrimaryFloor();
                    }
                    place(world, center.add(dx, 0, dz), floor.getDefaultState());

                    int depth = Math.max(1, (int) Math.round((radius - d) * 0.65));
                    for (int dy = 1; dy <= depth; dy++) {
                        Block under = (dy <= 2) ? theme.getSecondaryBlock() : theme.getPillarBlock();
                        place(world, center.add(dx, -dy, dz), under.getDefaultState());
                    }
                }
            }
        }

        for (BlockPos emPos : layout.getEmeraldGenerators()) {
            BlockPos base = emPos.down();
            place(world, base, Blocks.EMERALD_BLOCK.getDefaultState());
            for (Direction d : Direction.Type.HORIZONTAL) {
                place(world, base.offset(d), theme.getTrimBlock().getDefaultState());
            }
        }

        buildMidLandmark(world, theme, center);
    }

    private void buildMidLandmark(ServerWorld world, MapTheme theme, BlockPos center) {
        switch (theme.getStyle()) {
            case PYRAMID -> {
                for (int y = 1; y <= 6; y++) {
                    int r = 6 - y;
                    for (int x = -r; x <= r; x++) {
                        for (int z = -r; z <= r; z++) {
                            if (Math.abs(x) == r || Math.abs(z) == r) {
                                place(world, center.add(x, y, z), (y % 2 == 0 ? theme.getAccentBlock() : theme.getPrimaryFloor()).getDefaultState());
                            }
                        }
                    }
                }
                place(world, center.up(7), theme.getLightBlock().getDefaultState());
            }
            case PAGODA, TEMPLE -> {
                for (int sx : new int[]{-4, 4}) {
                    for (int sz : new int[]{-4, 4}) {
                        for (int h = 1; h <= 6; h++) {
                            place(world, center.add(sx, h, sz), theme.getPillarBlock().getDefaultState());
                        }
                    }
                }
                for (int x = -5; x <= 5; x++) {
                    for (int z = -5; z <= 5; z++) {
                        if (Math.max(Math.abs(x), Math.abs(z)) >= 4) {
                            place(world, center.add(x, 6, z), theme.getTrimBlock().getDefaultState());
                        }
                    }
                }
                for (int x = -3; x <= 3; x++) {
                    for (int z = -3; z <= 3; z++) {
                        place(world, center.add(x, 7, z), theme.getAccentBlock().getDefaultState());
                    }
                }
                place(world, center.up(8), theme.getLightBlock().getDefaultState());
            }
            case DOME -> {
                int r = 5;
                for (int x = -r; x <= r; x++) {
                    for (int y = 1; y <= r; y++) {
                        for (int z = -r; z <= r; z++) {
                            double dist = Math.sqrt(x * x + y * y + z * z);
                            if (dist >= r - 0.6 && dist <= r + 0.5) {
                                if (y <= 3 && (Math.abs(x) <= 1 || Math.abs(z) <= 1)) continue;
                                Block b = (y >= 4) ? theme.getAccentBlock() : theme.getPrimaryFloor();
                                place(world, center.add(x, y, z), b.getDefaultState());
                            }
                        }
                    }
                }
                place(world, center.up(r + 1), theme.getLightBlock().getDefaultState());
            }
            case OBELISK, TOWER -> {
                for (int h = 1; h <= 11; h++) {
                    int r = h <= 3 ? 2 : (h <= 8 ? 1 : 0);
                    for (int x = -r; x <= r; x++) {
                        for (int z = -r; z <= r; z++) {
                            if (Math.abs(x) == r || Math.abs(z) == r || r == 0) {
                                Block b = (h % 3 == 0) ? theme.getAccentBlock() : theme.getPillarBlock();
                                place(world, center.add(x, h, z), b.getDefaultState());
                            }
                        }
                    }
                }
                place(world, center.up(12), theme.getLightBlock().getDefaultState());
            }
            default -> {
                for (int sx : new int[]{-4, 4}) {
                    for (int sz : new int[]{-4, 4}) {
                        for (int h = 1; h <= 7; h++) {
                            place(world, center.add(sx, h, sz), theme.getPillarBlock().getDefaultState());
                        }
                        place(world, center.add(sx, 8, sz), theme.getLightBlock().getDefaultState());
                    }
                }
                for (int i = -4; i <= 4; i++) {
                    place(world, center.add(i, 6, -4), theme.getTrimBlock().getDefaultState());
                    place(world, center.add(i, 6, 4), theme.getTrimBlock().getDefaultState());
                    place(world, center.add(-4, 6, i), theme.getTrimBlock().getDefaultState());
                    place(world, center.add(4, 6, i), theme.getTrimBlock().getDefaultState());
                }
                place(world, center.up(1), theme.getAccentBlock().getDefaultState());
                place(world, center.up(2), theme.getLightBlock().getDefaultState());
            }
        }
    }

    private void placeBed(ServerWorld world, BlockPos footPos, BlockPos headPos, Direction facing, Block bedBlock) {
        BlockState footState = bedBlock.getDefaultState()
                .with(BedBlock.FACING, facing)
                .with(BedBlock.PART, BedPart.FOOT);
        BlockState headState = bedBlock.getDefaultState()
                .with(BedBlock.FACING, facing)
                .with(BedBlock.PART, BedPart.HEAD);
        place(world, footPos, footState);
        place(world, headPos, headState);
    }

    private void place(ServerWorld world, BlockPos pos, BlockState state) {
        world.setBlockState(pos, state, Block.NOTIFY_LISTENERS);
        cleaner.recordBlock(pos);
    }
}
