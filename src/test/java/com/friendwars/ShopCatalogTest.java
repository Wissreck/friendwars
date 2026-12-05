package com.friendwars;

import com.friendwars.bedwars.ShopCatalog;
import com.friendwars.game.PlayerMatchData;
import com.friendwars.game.TeamColor;
import com.friendwars.game.TeamState;
import net.minecraft.Bootstrap;
import net.minecraft.SharedConstants;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ShopCatalogTest {

    @BeforeAll
    static void initMinecraft() {
        SharedConstants.createGameVersion();
        Bootstrap.initialize();
    }

    @Test
    void quickBuyAndAllCategoriesContainEntries() {
        for (ShopCatalog.ShopCategory category : ShopCatalog.ShopCategory.values()) {
            assertFalse(ShopCatalog.getEntries(category).isEmpty(), "Empty category: " + category);
        }
        assertTrue(ShopCatalog.findById("fireball").isPresent());
        assertTrue(ShopCatalog.findById("bridge_egg").isPresent());
        assertTrue(ShopCatalog.findById("popup_tower").isPresent());
        assertTrue(ShopCatalog.findById("magic_milk").isPresent());
    }

    @Test
    void pickaxeTierProgressionAndDeathDowngradeWorkCorrectly() {
        ShopCatalog.ShopEntry pickaxe = ShopCatalog.findById("pickaxe").orElseThrow();
        PlayerMatchData data = new PlayerMatchData(UUID.randomUUID());

        assertEquals(10, ShopCatalog.getEffectiveCost(pickaxe, data));
        assertEquals(ShopCatalog.Currency.IRON, ShopCatalog.getEffectiveCurrency(pickaxe, data));

        data.setPickaxeTier(2);
        assertEquals(3, ShopCatalog.getEffectiveCost(pickaxe, data));
        assertEquals(ShopCatalog.Currency.GOLD, ShopCatalog.getEffectiveCurrency(pickaxe, data));

        data.setPickaxeTier(4);
        assertEquals(-1, ShopCatalog.getEffectiveCost(pickaxe, data));

        data.downgradeToolsOnDeath();
        assertEquals(3, data.getPickaxeTier());
        data.setPickaxeTier(1);
        data.downgradeToolsOnDeath();
        assertEquals(1, data.getPickaxeTier(), "Wooden tier 1 pickaxe must persist after death");
    }

    @Test
    void teamUpgradeAndTrapCostsScaleProperly() {
        TeamState team = new TeamState(TeamColor.RED);
        assertEquals(4, ShopCatalog.getTeamUpgradeCost(ShopCatalog.TeamUpgradeId.SHARPNESS, team));
        team.setSharpnessLevel(1);
        assertEquals(8, ShopCatalog.getTeamUpgradeCost(ShopCatalog.TeamUpgradeId.SHARPNESS, team));
        team.setSharpnessLevel(2);
        assertEquals(-1, ShopCatalog.getTeamUpgradeCost(ShopCatalog.TeamUpgradeId.SHARPNESS, team));

        assertEquals(1, ShopCatalog.getTeamUpgradeCost(ShopCatalog.TeamUpgradeId.TRAP_ALARM, team));
        assertTrue(team.addTrap(TeamState.TrapType.ALARM));
        assertEquals(2, ShopCatalog.getTeamUpgradeCost(ShopCatalog.TeamUpgradeId.TRAP_BLINDNESS, team));
        assertTrue(team.addTrap(TeamState.TrapType.BLINDNESS_SLOWNESS));
        assertEquals(4, ShopCatalog.getTeamUpgradeCost(ShopCatalog.TeamUpgradeId.TRAP_FATIGUE, team));
        assertTrue(team.addTrap(TeamState.TrapType.MINER_FATIGUE));
        assertEquals(-1, ShopCatalog.getTeamUpgradeCost(ShopCatalog.TeamUpgradeId.TRAP_ALARM, team));
    }

    @Test
    void shopPriceMultiplierScalesCostsCleanlyWithMinimumOfOne() {
        ShopCatalog.ShopEntry fireball = ShopCatalog.findById("fireball").orElseThrow();
        PlayerMatchData data = new PlayerMatchData(UUID.randomUUID());

        assertEquals(40, ShopCatalog.getEffectiveCost(fireball, data, 1.0f));
        assertEquals(20, ShopCatalog.getEffectiveCost(fireball, data, 0.5f));
        assertEquals(80, ShopCatalog.getEffectiveCost(fireball, data, 2.0f));

        ShopCatalog.ShopEntry speed = ShopCatalog.findById("speed_potion").orElseThrow();
        assertEquals(1, ShopCatalog.getEffectiveCost(speed, data, 0.25f), "Scaled cost must never drop below 1");
    }
}
