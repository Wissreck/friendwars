package com.friendwars.map;

import com.friendwars.dimension.ArenaDimension;
import com.friendwars.game.IslandStyle;
import com.friendwars.game.TeamColor;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Pure deterministic layout geometry for 2, 4, or 8 team BedWars arenas,
 * supporting compact single-player Solo islands, Standard islands, and Mega fortress islands.
 */
public class MapLayout {
    public record TeamIslandLayout(
            TeamColor color,
            BlockPos center,
            Direction towardCenter,
            BlockPos spawnPos,
            BlockPos bedFootPos,
            BlockPos bedHeadPos,
            BlockPos forgePos,
            BlockPos itemShopPos,
            BlockPos upgradeShopPos,
            BlockPos teamChestPos,
            BlockPos enderChestPos
    ) {
    }

    private final int islandCount;
    private final IslandStyle islandStyle;
    private final BlockPos midCenter;
    private final List<TeamIslandLayout> teamIslands;
    private final List<BlockPos> diamondGenerators;
    private final List<BlockPos> emeraldGenerators;

    private MapLayout(int islandCount, IslandStyle islandStyle, BlockPos midCenter,
                      List<TeamIslandLayout> teamIslands, List<BlockPos> diamondGenerators,
                      List<BlockPos> emeraldGenerators) {
        this.islandCount = islandCount;
        this.islandStyle = islandStyle;
        this.midCenter = midCenter;
        this.teamIslands = Collections.unmodifiableList(teamIslands);
        this.diamondGenerators = Collections.unmodifiableList(diamondGenerators);
        this.emeraldGenerators = Collections.unmodifiableList(emeraldGenerators);
    }

    public static MapLayout create(List<TeamColor> activeTeams, int requestedIslandCount) {
        return create(activeTeams, requestedIslandCount, IslandStyle.STANDARD);
    }

    public static MapLayout create(List<TeamColor> activeTeams, int requestedIslandCount, IslandStyle style) {
        IslandStyle resolvedStyle = (style == null || style == IslandStyle.AUTO) ? IslandStyle.STANDARD : style;
        int count = requestedIslandCount <= 2 ? 2 : (requestedIslandCount <= 4 ? 4 : 8);
        int baseY = ArenaDimension.ARENA_Y;
        BlockPos mid = new BlockPos(0, baseY, 0);

        List<TeamColor> orderedColors = new ArrayList<>();
        for (TeamColor c : activeTeams) {
            if (!orderedColors.contains(c) && orderedColors.size() < count) {
                orderedColors.add(c);
            }
        }
        for (TeamColor fallback : TeamColor.values()) {
            if (orderedColors.size() >= count) break;
            if (!orderedColors.contains(fallback)) {
                orderedColors.add(fallback);
            }
        }

        List<TeamIslandLayout> islands = new ArrayList<>();
        double teamRadius = resolvedStyle.getTeamDistance(count);
        boolean soloCompact = (resolvedStyle == IslandStyle.SOLO_COMPACT);
        boolean mega = (resolvedStyle == IslandStyle.MEGA);

        int bedDist = soloCompact ? 2 : (mega ? 5 : 4);
        int spawnBack = soloCompact ? 1 : 2;
        int forgeBack = soloCompact ? 3 : (mega ? 6 : 5);
        int shopSide = soloCompact ? 3 : (mega ? 6 : 5);
        int chestSide = soloCompact ? 2 : 3;
        int chestBack = soloCompact ? 2 : 3;

        for (int i = 0; i < count; i++) {
            double angle = (2.0 * Math.PI * i) / count;
            int cx = (int) Math.round(Math.cos(angle) * teamRadius);
            int cz = (int) Math.round(Math.sin(angle) * teamRadius);
            BlockPos center = new BlockPos(cx, baseY, cz);

            Direction towardMid = computeCardinalTowardMid(cx, cz);
            Direction awayFromMid = towardMid.getOpposite();
            Direction right = towardMid.rotateYClockwise();
            Direction left = towardMid.rotateYCounterclockwise();

            BlockPos spawnPos = center.offset(awayFromMid, spawnBack).up();
            BlockPos bedFootPos = center.offset(towardMid, bedDist).up();
            BlockPos bedHeadPos = bedFootPos.offset(towardMid, 1);
            BlockPos forgePos = center.offset(awayFromMid, forgeBack).up();
            BlockPos itemShopPos = center.offset(left, shopSide).up();
            BlockPos upgradeShopPos = center.offset(right, shopSide).up();
            BlockPos teamChestPos = center.offset(left, chestSide).offset(awayFromMid, chestBack).up();
            BlockPos enderChestPos = center.offset(right, chestSide).offset(awayFromMid, chestBack).up();

            islands.add(new TeamIslandLayout(
                    orderedColors.get(i),
                    center,
                    towardMid,
                    spawnPos,
                    bedFootPos,
                    bedHeadPos,
                    forgePos,
                    itemShopPos,
                    upgradeShopPos,
                    teamChestPos,
                    enderChestPos
            ));
        }

        List<BlockPos> diamonds = new ArrayList<>();
        int diamondCount = (count == 2) ? 2 : 4;
        double diamondRadius = soloCompact
                ? (count == 8 ? 38.0 : 32.0)
                : (mega ? (count == 8 ? 56.0 : 48.0) : (count == 8 ? 50.0 : 44.0));
        double diamondAngleOffset = (count == 2) ? (Math.PI / 2.0) : (Math.PI / 4.0);
        for (int i = 0; i < diamondCount; i++) {
            double angle = diamondAngleOffset + (2.0 * Math.PI * i) / diamondCount;
            int dx = (int) Math.round(Math.cos(angle) * diamondRadius);
            int dz = (int) Math.round(Math.sin(angle) * diamondRadius);
            diamonds.add(new BlockPos(dx, baseY + 1, dz));
        }

        int emDist = soloCompact ? 7 : (mega ? 11 : 9);
        List<BlockPos> emeralds = List.of(
                new BlockPos(emDist, baseY + 1, 0),
                new BlockPos(-emDist, baseY + 1, 0),
                new BlockPos(0, baseY + 1, emDist),
                new BlockPos(0, baseY + 1, -emDist)
        );

        return new MapLayout(count, resolvedStyle, mid, islands, diamonds, emeralds);
    }

    private static Direction computeCardinalTowardMid(int cx, int cz) {
        if (Math.abs(cx) >= Math.abs(cz)) {
            return cx > 0 ? Direction.WEST : Direction.EAST;
        }
        return cz > 0 ? Direction.NORTH : Direction.SOUTH;
    }

    public int getIslandCount() {
        return islandCount;
    }

    public IslandStyle getIslandStyle() {
        return islandStyle;
    }

    public BlockPos getMidCenter() {
        return midCenter;
    }

    public List<TeamIslandLayout> getTeamIslands() {
        return teamIslands;
    }

    public List<BlockPos> getDiamondGenerators() {
        return diamondGenerators;
    }

    public List<BlockPos> getEmeraldGenerators() {
        return emeraldGenerators;
    }

    public BlockPos getLobbySpawn() {
        return new BlockPos(0, ArenaDimension.LOBBY_Y + 1, 0);
    }
}
