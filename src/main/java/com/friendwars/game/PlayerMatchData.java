package com.friendwars.game;

import net.minecraft.registry.RegistryKey;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.UUID;

public class PlayerMatchData {
    public enum ArmorTier {
        LEATHER(0),
        CHAINMAIL(1),
        IRON(2),
        DIAMOND(3);

        private final int level;

        ArmorTier(int level) {
            this.level = level;
        }

        public int getLevel() {
            return level;
        }
    }

    private final UUID playerId;
    private TeamColor team;

    // Saved return point when player leaves match
    private RegistryKey<World> returnDimension;
    private Vec3d returnPos;

    // Persistent match upgrades
    private ArmorTier armorTier = ArmorTier.LEATHER;
    private int pickaxeTier = 0; // 0=none, 1=wood, 2=iron, 3=gold, 4=diamond
    private int axeTier = 0;     // 0=none, 1=wood, 2=stone, 3=iron, 4=diamond
    private boolean hasShears = false;

    // Match stats
    private int kills = 0;
    private int finalKills = 0;
    private int bedsBroken = 0;
    private int deaths = 0;

    // Transient timers
    private int respawnTicksRemaining = 0;
    private long magicMilkUntilTick = 0;
    private UUID lastAttackerId;
    private long lastDamagedTick = 0;
    private boolean eliminated = false;
    private int vampiricBonusHp = 0;

    public PlayerMatchData(UUID playerId) {
        this.playerId = playerId;
    }

    public UUID getPlayerId() {
        return playerId;
    }

    public TeamColor getTeam() {
        return team;
    }

    public void setTeam(TeamColor team) {
        this.team = team;
    }

    public RegistryKey<World> getReturnDimension() {
        return returnDimension;
    }

    public void setReturnDimension(RegistryKey<World> returnDimension) {
        this.returnDimension = returnDimension;
    }

    public Vec3d getReturnPos() {
        return returnPos;
    }

    public void setReturnPos(Vec3d returnPos) {
        this.returnPos = returnPos;
    }

    public ArmorTier getArmorTier() {
        return armorTier;
    }

    public void setArmorTier(ArmorTier armorTier) {
        this.armorTier = armorTier;
    }

    public int getPickaxeTier() {
        return pickaxeTier;
    }

    public void setPickaxeTier(int pickaxeTier) {
        this.pickaxeTier = Math.max(0, Math.min(4, pickaxeTier));
    }

    public int getAxeTier() {
        return axeTier;
    }

    public void setAxeTier(int axeTier) {
        this.axeTier = Math.max(0, Math.min(4, axeTier));
    }

    public boolean hasShears() {
        return hasShears;
    }

    public void setHasShears(boolean hasShears) {
        this.hasShears = hasShears;
    }

    public void downgradeToolsOnDeath() {
        if (pickaxeTier > 1) {
            pickaxeTier--;
        }
        if (axeTier > 1) {
            axeTier--;
        }
    }

    public int getKills() {
        return kills;
    }

    public void addKill() {
        kills++;
    }

    public int getFinalKills() {
        return finalKills;
    }

    public void addFinalKill() {
        finalKills++;
    }

    public int getBedsBroken() {
        return bedsBroken;
    }

    public void addBedBroken() {
        bedsBroken++;
    }

    public int getDeaths() {
        return deaths;
    }

    public void addDeath() {
        deaths++;
    }

    public int getRespawnTicksRemaining() {
        return respawnTicksRemaining;
    }

    public void setRespawnTicksRemaining(int respawnTicksRemaining) {
        this.respawnTicksRemaining = Math.max(0, respawnTicksRemaining);
    }

    public boolean isRespawning() {
        return respawnTicksRemaining > 0;
    }

    public long getMagicMilkUntilTick() {
        return magicMilkUntilTick;
    }

    public void setMagicMilkUntilTick(long magicMilkUntilTick) {
        this.magicMilkUntilTick = magicMilkUntilTick;
    }

    public boolean hasMagicMilk(long currentTick) {
        return currentTick < magicMilkUntilTick;
    }

    public UUID getLastAttackerId() {
        return lastAttackerId;
    }

    public long getLastDamagedTick() {
        return lastDamagedTick;
    }

    public void recordDamage(UUID attackerId, long tick) {
        this.lastAttackerId = attackerId;
        this.lastDamagedTick = tick;
    }

    public boolean isEliminated() {
        return eliminated;
    }

    public void setEliminated(boolean eliminated) {
        this.eliminated = eliminated;
    }

    public int getVampiricBonusHp() {
        return vampiricBonusHp;
    }

    public void setVampiricBonusHp(int vampiricBonusHp) {
        this.vampiricBonusHp = Math.max(0, Math.min(20, vampiricBonusHp));
    }

    public void addVampiricHeart() {
        setVampiricBonusHp(this.vampiricBonusHp + 2);
    }
}
