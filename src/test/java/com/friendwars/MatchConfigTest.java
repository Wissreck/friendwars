package com.friendwars;

import com.friendwars.game.IslandStyle;
import com.friendwars.game.MatchConfig;
import com.friendwars.game.SpecialGameMode;
import com.friendwars.game.TeamColor;
import com.friendwars.game.TeamMode;
import com.friendwars.game.TeamModifier;
import com.friendwars.game.TeamState;
import com.friendwars.map.MapTheme;
import io.netty.buffer.Unpooled;
import net.minecraft.Bootstrap;
import net.minecraft.SharedConstants;
import net.minecraft.network.PacketByteBuf;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MatchConfigTest {

    @BeforeAll
    static void initMinecraft() {
        SharedConstants.createGameVersion();
        Bootstrap.initialize();
    }

    @Test
    void allTwelveSpecialGameModesExistAndApplyPresets() {
        assertEquals(12, SpecialGameMode.values().length, "Must define exactly 12 special game modes");

        MatchConfig cfg = new MatchConfig();
        cfg.applySpecialModePreset(SpecialGameMode.LOW_GRAVITY);
        assertEquals(0.35f, cfg.getGravityMultiplier(), 0.01f);
        assertFalse(cfg.isFallDamageEnabled());

        cfg.applySpecialModePreset(SpecialGameMode.RUSH);
        assertEquals(2.5f, cfg.getGlobalGeneratorMultiplier(), 0.01f);
        assertTrue(cfg.isAutoBedDefense());
        assertEquals(64, cfg.getStartingWoolCount());

        cfg.applySpecialModePreset(SpecialGameMode.ULTIMATE_CHAOS);
        assertEquals(4.0f, cfg.getGlobalGeneratorMultiplier(), 0.01f);
        assertEquals(0.5f, cfg.getShopPriceMultiplier(), 0.01f);

        cfg.applySpecialModePreset(SpecialGameMode.ONE_HIT);
        assertEquals(4, cfg.getMaxHealth());

        cfg.applySpecialModePreset(SpecialGameMode.TANK_WARS);
        assertEquals(40, cfg.getMaxHealth());

        cfg.applySpecialModePreset(SpecialGameMode.KNOCKBACK_ARENA);
        assertEquals(2.0f, cfg.getKnockbackMultiplier(), 0.01f);
        assertEquals(IslandStyle.SOLO_COMPACT, cfg.getIslandStyle());
    }

    @Test
    void roundTripSerializationPreservesAllAdvancedRulesAndTeamModifiers() {
        MatchConfig original = new MatchConfig();
        original.setSpecialMode(SpecialGameMode.LOW_GRAVITY);
        original.setSelectedTheme(MapTheme.CYBERPUNK);
        original.setRandomMap(false);
        original.setTeamMode(TeamMode.SOLO);
        original.setIslandStyle(IslandStyle.SOLO_COMPACT);
        original.setGlobalGeneratorMultiplier(1.5f);
        original.setShopPriceMultiplier(0.75f);
        original.setRespawnDelaySeconds(3);
        original.setBedAutoDestroyMinutes(15);
        original.setMaxHealth(30);
        original.setGravityMultiplier(0.35f);
        original.setSpeedMultiplier(1.25f);
        original.setKnockbackMultiplier(1.75f);
        original.setFallDamageEnabled(false);
        original.setKeepInventoryOnDeath(true);
        original.setAutoBedDefense(true);
        original.setAllowSoloPractice(true);
        original.setStartingWoolCount(32);
        original.setStartingIronCount(16);
        original.setStartingGoldCount(8);

        TeamModifier red = original.getTeamModifier(TeamColor.RED);
        red.setResourceMultiplier(2.5f);
        red.setForgeSpawnsEmerald(true);
        red.setStartingSharpness(2);
        red.setStartingProtection(3);
        red.setStartingHaste(1);
        red.setStartingHealPool(true);
        red.setStartWithIronArmor(true);
        red.setStartWithTools(true);
        red.setBonusHearts(5);
        red.setStartWithFireball(true);
        red.setStartWithBridgeEgg(true);

        PacketByteBuf buf = new PacketByteBuf(Unpooled.buffer());
        original.writeBuf(buf);
        MatchConfig restored = MatchConfig.readBuf(buf);

        assertEquals(SpecialGameMode.LOW_GRAVITY, restored.getSpecialMode());
        assertEquals(MapTheme.CYBERPUNK, restored.getSelectedTheme());
        assertEquals(TeamMode.SOLO, restored.getTeamMode());
        assertEquals(IslandStyle.SOLO_COMPACT, restored.getIslandStyle());
        assertEquals(1.5f, restored.getGlobalGeneratorMultiplier(), 0.001f);
        assertEquals(0.75f, restored.getShopPriceMultiplier(), 0.001f);
        assertEquals(3, restored.getRespawnDelaySeconds());
        assertEquals(15, restored.getBedAutoDestroyMinutes());
        assertEquals(30, restored.getMaxHealth());
        assertEquals(0.35f, restored.getGravityMultiplier(), 0.001f);
        assertEquals(1.25f, restored.getSpeedMultiplier(), 0.001f);
        assertEquals(1.75f, restored.getKnockbackMultiplier(), 0.001f);
        assertFalse(restored.isFallDamageEnabled());
        assertTrue(restored.isKeepInventoryOnDeath());
        assertTrue(restored.isAutoBedDefense());
        assertTrue(restored.isAllowSoloPractice());
        assertEquals(32, restored.getStartingWoolCount());
        assertEquals(16, restored.getStartingIronCount());
        assertEquals(8, restored.getStartingGoldCount());
        assertEquals(red, restored.getTeamModifier(TeamColor.RED));
        assertFalse(restored.getTeamModifier(TeamColor.BLUE).hasAnyCustomModifier());
    }

    @Test
    void teamStateAppliesCustomResourceBoostAndEmeraldForge() {
        MatchConfig cfg = new MatchConfig();
        cfg.setGlobalGeneratorMultiplier(2.0f);
        TeamModifier blueMod = cfg.getTeamModifier(TeamColor.BLUE);
        blueMod.setResourceMultiplier(2.0f);
        blueMod.setForgeSpawnsEmerald(true);
        blueMod.setStartingSharpness(1);
        blueMod.setStartingProtection(2);

        TeamState teamState = new TeamState(TeamColor.BLUE);
        teamState.applyModifier(blueMod, cfg.getGlobalGeneratorMultiplier());

        assertEquals(4.0f, teamState.getEffectiveForgeMultiplier(), 0.001f);
        assertTrue(teamState.isEmeraldForgeEnabled());
        assertEquals(1, teamState.getSharpnessLevel());
        assertEquals(2, teamState.getProtectionLevel());
    }

    @Test
    void clampingPreventsOutOfBoundsValues() {
        TeamModifier mod = new TeamModifier();
        mod.setResourceMultiplier(99.0f);
        assertEquals(TeamModifier.MAX_MULTIPLIER, mod.getResourceMultiplier(), 0.001f);
        mod.setResourceMultiplier(-5.0f);
        assertEquals(TeamModifier.MIN_MULTIPLIER, mod.getResourceMultiplier(), 0.001f);
        mod.setBonusHearts(50);
        assertEquals(10, mod.getBonusHearts());

        MatchConfig cfg = new MatchConfig();
        cfg.setGravityMultiplier(0.01f);
        assertEquals(0.25f, cfg.getGravityMultiplier(), 0.001f);
        cfg.setMaxHealth(100);
        assertEquals(40, cfg.getMaxHealth());
    }
}
