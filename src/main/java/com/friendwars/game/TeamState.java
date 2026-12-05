package com.friendwars.game;

import net.minecraft.util.math.BlockPos;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class TeamState {
    public enum TrapType {
        BLINDNESS_SLOWNESS("Körlük & Yavaşlık Tuzağı", 1),
        MINER_FATIGUE("Madenci Yorgunluğu Tuzağı", 1),
        ALARM("Alarm Tuzağı (Görünmezlik Bozar)", 1);

        private final String displayName;
        private final int baseCost;

        TrapType(String displayName, int baseCost) {
            this.displayName = displayName;
            this.baseCost = baseCost;
        }

        public String getDisplayName() {
            return displayName;
        }

        public int getBaseCost() {
            return baseCost;
        }
    }

    private final TeamColor color;
    private final Set<UUID> members = new HashSet<>();
    private final Set<UUID> aliveMembers = new HashSet<>();

    private BlockPos islandCenter;
    private BlockPos spawnPos;
    private BlockPos bedHeadPos;
    private BlockPos bedFootPos;
    private BlockPos forgePos;
    private BlockPos itemShopPos;
    private BlockPos upgradeShopPos;

    private boolean bedAlive = true;
    private boolean eliminated = false;

    // Team upgrades (can be seeded by TeamModifier at match start)
    private int sharpnessLevel = 0;    // 0..2
    private int protectionLevel = 0;   // 0..4
    private int hasteLevel = 0;        // 0..2
    private int forgeLevel = 0;        // 0..4
    private boolean healPoolUnlocked = false;
    private boolean emeraldForgeEnabled = false;
    private float resourceMultiplier = 1.0f;

    private final Deque<TrapType> activeTraps = new ArrayDeque<>();
    private long trapCooldownUntilTick = 0;

    public TeamState(TeamColor color) {
        this.color = color;
    }

    public void applyModifier(TeamModifier modifier, float globalMultiplier) {
        this.resourceMultiplier = globalMultiplier * modifier.getResourceMultiplier();
        this.emeraldForgeEnabled = modifier.isForgeSpawnsEmerald();
        this.sharpnessLevel = modifier.getStartingSharpness();
        this.protectionLevel = modifier.getStartingProtection();
        this.hasteLevel = modifier.getStartingHaste();
        this.healPoolUnlocked = modifier.isStartingHealPool();
    }

    public TeamColor getColor() {
        return color;
    }

    public Set<UUID> getMembers() {
        return members;
    }

    public Set<UUID> getAliveMembers() {
        return aliveMembers;
    }

    public BlockPos getIslandCenter() {
        return islandCenter;
    }

    public void setIslandCenter(BlockPos islandCenter) {
        this.islandCenter = islandCenter;
    }

    public BlockPos getSpawnPos() {
        return spawnPos;
    }

    public void setSpawnPos(BlockPos spawnPos) {
        this.spawnPos = spawnPos;
    }

    public BlockPos getBedHeadPos() {
        return bedHeadPos;
    }

    public void setBedHeadPos(BlockPos bedHeadPos) {
        this.bedHeadPos = bedHeadPos;
    }

    public BlockPos getBedFootPos() {
        return bedFootPos;
    }

    public void setBedFootPos(BlockPos bedFootPos) {
        this.bedFootPos = bedFootPos;
    }

    public boolean isBedPos(BlockPos pos) {
        return pos != null && (pos.equals(bedHeadPos) || pos.equals(bedFootPos));
    }

    public BlockPos getForgePos() {
        return forgePos;
    }

    public void setForgePos(BlockPos forgePos) {
        this.forgePos = forgePos;
    }

    public BlockPos getItemShopPos() {
        return itemShopPos;
    }

    public void setItemShopPos(BlockPos itemShopPos) {
        this.itemShopPos = itemShopPos;
    }

    public BlockPos getUpgradeShopPos() {
        return upgradeShopPos;
    }

    public void setUpgradeShopPos(BlockPos upgradeShopPos) {
        this.upgradeShopPos = upgradeShopPos;
    }

    public boolean isBedAlive() {
        return bedAlive;
    }

    public void setBedAlive(boolean bedAlive) {
        this.bedAlive = bedAlive;
    }

    public boolean isEliminated() {
        return eliminated;
    }

    public void setEliminated(boolean eliminated) {
        this.eliminated = eliminated;
    }

    public int getSharpnessLevel() {
        return sharpnessLevel;
    }

    public void setSharpnessLevel(int sharpnessLevel) {
        this.sharpnessLevel = Math.max(0, Math.min(2, sharpnessLevel));
    }

    public int getProtectionLevel() {
        return protectionLevel;
    }

    public void setProtectionLevel(int protectionLevel) {
        this.protectionLevel = Math.max(0, Math.min(4, protectionLevel));
    }

    public int getHasteLevel() {
        return hasteLevel;
    }

    public void setHasteLevel(int hasteLevel) {
        this.hasteLevel = Math.max(0, Math.min(2, hasteLevel));
    }

    public int getForgeLevel() {
        return forgeLevel;
    }

    public void setForgeLevel(int forgeLevel) {
        this.forgeLevel = Math.max(0, Math.min(4, forgeLevel));
    }

    public boolean isHealPoolUnlocked() {
        return healPoolUnlocked;
    }

    public void setHealPoolUnlocked(boolean healPoolUnlocked) {
        this.healPoolUnlocked = healPoolUnlocked;
    }

    public boolean isEmeraldForgeEnabled() {
        return emeraldForgeEnabled || forgeLevel >= 3;
    }

    public void setEmeraldForgeEnabled(boolean emeraldForgeEnabled) {
        this.emeraldForgeEnabled = emeraldForgeEnabled;
    }

    public float getEffectiveForgeMultiplier() {
        float forgeBonus = 1.0f + (forgeLevel * 0.5f);
        return resourceMultiplier * forgeBonus;
    }

    public Deque<TrapType> getActiveTraps() {
        return activeTraps;
    }

    public boolean addTrap(TrapType trap) {
        if (activeTraps.size() >= 3) {
            return false;
        }
        activeTraps.addLast(trap);
        return true;
    }

    public int getNextTrapCost() {
        return switch (activeTraps.size()) {
            case 0 -> 1;
            case 1 -> 2;
            case 2 -> 4;
            default -> 999;
        };
    }

    public long getTrapCooldownUntilTick() {
        return trapCooldownUntilTick;
    }

    public void setTrapCooldownUntilTick(long trapCooldownUntilTick) {
        this.trapCooldownUntilTick = trapCooldownUntilTick;
    }
}
