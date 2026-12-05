package com.friendwars;

import com.friendwars.game.IslandStyle;
import com.friendwars.game.TeamColor;
import com.friendwars.game.TeamMode;
import com.friendwars.map.MapLayout;
import com.friendwars.map.MapTheme;
import net.minecraft.Bootstrap;
import net.minecraft.SharedConstants;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class MapLayoutSymmetryTest {

    @BeforeAll
    static void initMinecraft() {
        SharedConstants.createGameVersion();
        Bootstrap.initialize();
    }

    @Test
    void allSixteenMapThemesExistWithUniqueStructureIds() {
        MapTheme[] themes = MapTheme.values();
        assertEquals(16, themes.length, "Mod must provide exactly 16 custom themed maps");
        Set<String> ids = new HashSet<>();
        for (MapTheme theme : themes) {
            assertTrue(ids.add(theme.getStructureId()), "Duplicate theme id: " + theme.getStructureId());
            assertNotNull(theme.getPrimaryFloor());
            assertNotNull(theme.getLightBlock());
        }
    }

    @Test
    void soloCompactIslandsAreTighterAndAutoResolvesForSoloMode() {
        assertEquals(IslandStyle.SOLO_COMPACT, IslandStyle.AUTO.resolve(TeamMode.SOLO));
        assertEquals(IslandStyle.STANDARD, IslandStyle.AUTO.resolve(TeamMode.DUO));

        MapLayout soloLayout = MapLayout.create(List.of(TeamColor.RED, TeamColor.BLUE), 8, IslandStyle.SOLO_COMPACT);
        MapLayout standardLayout = MapLayout.create(List.of(TeamColor.RED, TeamColor.BLUE), 8, IslandStyle.STANDARD);

        double soloDist = Math.hypot(soloLayout.getTeamIslands().get(0).center().getX(),
                soloLayout.getTeamIslands().get(0).center().getZ());
        double standardDist = Math.hypot(standardLayout.getTeamIslands().get(0).center().getX(),
                standardLayout.getTeamIslands().get(0).center().getZ());

        assertTrue(soloDist < standardDist, "Solo compact islands must be closer to mid than standard islands");
        assertEquals(8, soloLayout.getTeamIslands().size());
    }

    @Test
    void layoutsForAllIslandStylesAndTeamCountsAreSymmetricAndNonOverlapping() {
        IslandStyle[] styles = {IslandStyle.SOLO_COMPACT, IslandStyle.STANDARD, IslandStyle.MEGA};
        for (IslandStyle style : styles) {
            for (int requested : new int[]{2, 4, 8}) {
                MapLayout layout = MapLayout.create(List.of(TeamColor.RED, TeamColor.BLUE), requested, style);
                assertEquals(requested, layout.getTeamIslands().size());
                assertEquals(4, layout.getEmeraldGenerators().size());
                assertEquals(requested == 2 ? 2 : 4, layout.getDiamondGenerators().size());

                double expectedDist = Math.hypot(
                        layout.getTeamIslands().get(0).center().getX(),
                        layout.getTeamIslands().get(0).center().getZ()
                );

                Set<BlockPos> keyPositions = new HashSet<>();
                for (MapLayout.TeamIslandLayout island : layout.getTeamIslands()) {
                    double dist = Math.hypot(island.center().getX(), island.center().getZ());
                    assertEquals(expectedDist, dist, 1.5, "Islands must be equidistant from mid");

                    assertTrue(keyPositions.add(island.spawnPos()), "Overlapping spawn pos in " + style);
                    assertTrue(keyPositions.add(island.bedFootPos()), "Overlapping bed foot pos in " + style);
                    assertTrue(keyPositions.add(island.bedHeadPos()), "Overlapping bed head pos in " + style);
                    assertTrue(keyPositions.add(island.forgePos()), "Overlapping forge pos in " + style);
                    assertTrue(keyPositions.add(island.itemShopPos()), "Overlapping item shop pos in " + style);
                    assertTrue(keyPositions.add(island.upgradeShopPos()), "Overlapping upgrade shop pos in " + style);
                }
            }
        }
    }
}
