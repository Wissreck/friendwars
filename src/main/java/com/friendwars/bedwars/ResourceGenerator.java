package com.friendwars.bedwars;

import com.friendwars.game.MatchConfig;
import com.friendwars.game.TeamColor;
import com.friendwars.game.TeamState;
import com.friendwars.map.MapLayout;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Handles Team Forges (Iron, Gold, and optional Emerald via upgrade or custom TeamModifier)
 * plus Diamond and Mid Emerald generators with timed tier upgrades.
 */
public class ResourceGenerator {
    private static final int BASE_IRON_TICKS = 30;       // 1.5s
    private static final int BASE_GOLD_TICKS = 140;      // 7.0s
    private static final int BASE_FORGE_EMERALD_TICKS = 480; // 24.0s

    // Tier timestamps (in ticks)
    private static final long DIAMOND_TIER_2_TICK = 360 * 20L; // 6 min
    private static final long EMERALD_TIER_2_TICK = 540 * 20L; // 9 min
    private static final long DIAMOND_TIER_3_TICK = 720 * 20L; // 12 min
    private static final long EMERALD_TIER_3_TICK = 900 * 20L; // 15 min

    private final Map<TeamColor, Double> ironAccum = new EnumMap<>(TeamColor.class);
    private final Map<TeamColor, Double> goldAccum = new EnumMap<>(TeamColor.class);
    private final Map<TeamColor, Double> forgeEmeraldAccum = new EnumMap<>(TeamColor.class);

    private double diamondAccum = 0.0;
    private double emeraldAccum = 0.0;

    private int diamondTier = 1;
    private int emeraldTier = 1;

    public void reset() {
        ironAccum.clear();
        goldAccum.clear();
        forgeEmeraldAccum.clear();
        diamondAccum = 0.0;
        emeraldAccum = 0.0;
        diamondTier = 1;
        emeraldTier = 1;
    }

    public void tick(ServerWorld world, MatchConfig config, MapLayout layout, Map<TeamColor, TeamState> teams, long matchTick) {
        updateTiers(matchTick, config.getSpecialMode());

        boolean globalEmeraldForge = config.getSpecialMode() == com.friendwars.game.SpecialGameMode.ULTIMATE_CHAOS
                || config.getSpecialMode() == com.friendwars.game.SpecialGameMode.MID_EMERALD_FRENZY;

        // Team Forges
        for (TeamState team : teams.values()) {
            if (team.isEliminated() || team.getForgePos() == null) continue;
            float mult = team.getEffectiveForgeMultiplier();

            double iron = ironAccum.getOrDefault(team.getColor(), 0.0) + mult;
            if (iron >= BASE_IRON_TICKS) {
                iron -= BASE_IRON_TICKS;
                spawnCapped(world, team.getForgePos(), Items.IRON_INGOT, 48);
            }
            ironAccum.put(team.getColor(), iron);

            double gold = goldAccum.getOrDefault(team.getColor(), 0.0) + mult;
            if (gold >= BASE_GOLD_TICKS) {
                gold -= BASE_GOLD_TICKS;
                spawnCapped(world, team.getForgePos(), Items.GOLD_INGOT, 16);
            }
            goldAccum.put(team.getColor(), gold);

            if (team.isEmeraldForgeEnabled() || globalEmeraldForge) {
                double em = forgeEmeraldAccum.getOrDefault(team.getColor(), 0.0) + mult;
                if (em >= BASE_FORGE_EMERALD_TICKS) {
                    em -= BASE_FORGE_EMERALD_TICKS;
                    spawnCapped(world, team.getForgePos(), Items.EMERALD, 6);
                }
                forgeEmeraldAccum.put(team.getColor(), em);
            }
        }

        // Diamond Generators
        int diamondInterval = switch (diamondTier) {
            case 1 -> 30 * 20;
            case 2 -> 20 * 20;
            default -> 12 * 20;
        };
        diamondAccum += config.getGlobalGeneratorMultiplier();
        if (diamondAccum >= diamondInterval) {
            diamondAccum -= diamondInterval;
            for (BlockPos pos : layout.getDiamondGenerators()) {
                spawnCapped(world, pos, Items.DIAMOND, 4);
            }
        }

        // Mid Emerald Generators
        int emeraldInterval = switch (emeraldTier) {
            case 1 -> 65 * 20;
            case 2 -> 45 * 20;
            default -> 30 * 20;
        };
        emeraldAccum += config.getGlobalGeneratorMultiplier();
        if (emeraldAccum >= emeraldInterval) {
            emeraldAccum -= emeraldInterval;
            for (BlockPos pos : layout.getEmeraldGenerators()) {
                spawnCapped(world, pos, Items.EMERALD, 4);
            }
        }
    }

    private void updateTiers(long matchTick, com.friendwars.game.SpecialGameMode specialMode) {
        int minTier = (specialMode == com.friendwars.game.SpecialGameMode.MID_EMERALD_FRENZY) ? 2 : 1;
        if (matchTick >= DIAMOND_TIER_3_TICK) {
            diamondTier = 3;
        } else if (matchTick >= DIAMOND_TIER_2_TICK) {
            diamondTier = 2;
        } else {
            diamondTier = minTier;
        }

        if (matchTick >= EMERALD_TIER_3_TICK) {
            emeraldTier = 3;
        } else if (matchTick >= EMERALD_TIER_2_TICK) {
            emeraldTier = 2;
        } else {
            emeraldTier = minTier;
        }
    }

    private void spawnCapped(ServerWorld world, BlockPos pos, Item item, int maxNearby) {
        Box box = new Box(pos).expand(2.5);
        List<ItemEntity> existing = world.getEntitiesByClass(ItemEntity.class, box,
                e -> e.getStack().isOf(item));
        int totalCount = 0;
        for (ItemEntity entity : existing) {
            totalCount += entity.getStack().getCount();
        }
        if (totalCount >= maxNearby) {
            return;
        }

        Vec3d spawnPos = Vec3d.ofCenter(pos).add(0, 0.25, 0);
        ItemEntity drop = new ItemEntity(world, spawnPos.x, spawnPos.y, spawnPos.z, new ItemStack(item, 1));
        drop.setVelocity(0, 0.05, 0);
        drop.setPickupDelay(5);
        world.spawnEntity(drop);
    }

    public int getDiamondTier() {
        return diamondTier;
    }

    public int getEmeraldTier() {
        return emeraldTier;
    }

    public String getNextEventLabel(long matchTick) {
        if (matchTick < DIAMOND_TIER_2_TICK) return "Elmas II";
        if (matchTick < EMERALD_TIER_2_TICK) return "Zümrüt II";
        if (matchTick < DIAMOND_TIER_3_TICK) return "Elmas III";
        if (matchTick < EMERALD_TIER_3_TICK) return "Zümrüt III";
        return "Maks. Seviye";
    }

    public int getSecondsUntilNextEvent(long matchTick) {
        long target = -1;
        if (matchTick < DIAMOND_TIER_2_TICK) target = DIAMOND_TIER_2_TICK;
        else if (matchTick < EMERALD_TIER_2_TICK) target = EMERALD_TIER_2_TICK;
        else if (matchTick < DIAMOND_TIER_3_TICK) target = DIAMOND_TIER_3_TICK;
        else if (matchTick < EMERALD_TIER_3_TICK) target = EMERALD_TIER_3_TICK;
        if (target < 0) return 0;
        return (int) Math.max(0, (target - matchTick) / 20L);
    }
}
