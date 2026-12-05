package com.friendwars.game;

import net.minecraft.network.PacketByteBuf;

import java.util.Objects;

/**
 * Per-team customizable rules configured before a match via MatchConfigScreen.
 */
public class TeamModifier {
    public static final float MIN_MULTIPLIER = 0.5f;
    public static final float MAX_MULTIPLIER = 5.0f;

    private float resourceMultiplier = 1.0f;
    private boolean forgeSpawnsEmerald = false;
    private int startingSharpness = 0;   // 0..2
    private int startingProtection = 0;  // 0..4
    private int startingHaste = 0;       // 0..2
    private boolean startingHealPool = false;
    private boolean startWithIronArmor = false;
    private boolean startWithTools = false;
    private int bonusHearts = 0;         // 0..10 extra hearts (0..20 HP)
    private boolean startWithFireball = false;
    private boolean startWithBridgeEgg = false;

    public TeamModifier() {
    }

    public TeamModifier(float resourceMultiplier, boolean forgeSpawnsEmerald, int startingSharpness,
                        int startingProtection, int startingHaste, boolean startingHealPool,
                        boolean startWithIronArmor, boolean startWithTools,
                        int bonusHearts, boolean startWithFireball, boolean startWithBridgeEgg) {
        setResourceMultiplier(resourceMultiplier);
        this.forgeSpawnsEmerald = forgeSpawnsEmerald;
        setStartingSharpness(startingSharpness);
        setStartingProtection(startingProtection);
        setStartingHaste(startingHaste);
        this.startingHealPool = startingHealPool;
        this.startWithIronArmor = startWithIronArmor;
        this.startWithTools = startWithTools;
        setBonusHearts(bonusHearts);
        this.startWithFireball = startWithFireball;
        this.startWithBridgeEgg = startWithBridgeEgg;
    }

    public TeamModifier copy() {
        return new TeamModifier(
                resourceMultiplier,
                forgeSpawnsEmerald,
                startingSharpness,
                startingProtection,
                startingHaste,
                startingHealPool,
                startWithIronArmor,
                startWithTools,
                bonusHearts,
                startWithFireball,
                startWithBridgeEgg
        );
    }

    public float getResourceMultiplier() {
        return resourceMultiplier;
    }

    public void setResourceMultiplier(float resourceMultiplier) {
        this.resourceMultiplier = Math.max(MIN_MULTIPLIER, Math.min(MAX_MULTIPLIER, resourceMultiplier));
    }

    public boolean isForgeSpawnsEmerald() {
        return forgeSpawnsEmerald;
    }

    public void setForgeSpawnsEmerald(boolean forgeSpawnsEmerald) {
        this.forgeSpawnsEmerald = forgeSpawnsEmerald;
    }

    public int getStartingSharpness() {
        return startingSharpness;
    }

    public void setStartingSharpness(int startingSharpness) {
        this.startingSharpness = Math.max(0, Math.min(2, startingSharpness));
    }

    public int getStartingProtection() {
        return startingProtection;
    }

    public void setStartingProtection(int startingProtection) {
        this.startingProtection = Math.max(0, Math.min(4, startingProtection));
    }

    public int getStartingHaste() {
        return startingHaste;
    }

    public void setStartingHaste(int startingHaste) {
        this.startingHaste = Math.max(0, Math.min(2, startingHaste));
    }

    public boolean isStartingHealPool() {
        return startingHealPool;
    }

    public void setStartingHealPool(boolean startingHealPool) {
        this.startingHealPool = startingHealPool;
    }

    public boolean isStartWithIronArmor() {
        return startWithIronArmor;
    }

    public void setStartWithIronArmor(boolean startWithIronArmor) {
        this.startWithIronArmor = startWithIronArmor;
    }

    public boolean isStartWithTools() {
        return startWithTools;
    }

    public void setStartWithTools(boolean startWithTools) {
        this.startWithTools = startWithTools;
    }

    public int getBonusHearts() {
        return bonusHearts;
    }

    public void setBonusHearts(int bonusHearts) {
        this.bonusHearts = Math.max(0, Math.min(10, bonusHearts));
    }

    public boolean isStartWithFireball() {
        return startWithFireball;
    }

    public void setStartWithFireball(boolean startWithFireball) {
        this.startWithFireball = startWithFireball;
    }

    public boolean isStartWithBridgeEgg() {
        return startWithBridgeEgg;
    }

    public void setStartWithBridgeEgg(boolean startWithBridgeEgg) {
        this.startWithBridgeEgg = startWithBridgeEgg;
    }

    public boolean hasAnyCustomModifier() {
        return Math.abs(resourceMultiplier - 1.0f) > 0.01f
                || forgeSpawnsEmerald
                || startingSharpness > 0
                || startingProtection > 0
                || startingHaste > 0
                || startingHealPool
                || startWithIronArmor
                || startWithTools
                || bonusHearts > 0
                || startWithFireball
                || startWithBridgeEgg;
    }

    public void writeBuf(PacketByteBuf buf) {
        buf.writeFloat(resourceMultiplier);
        buf.writeBoolean(forgeSpawnsEmerald);
        buf.writeVarInt(startingSharpness);
        buf.writeVarInt(startingProtection);
        buf.writeVarInt(startingHaste);
        buf.writeBoolean(startingHealPool);
        buf.writeBoolean(startWithIronArmor);
        buf.writeBoolean(startWithTools);
        buf.writeVarInt(bonusHearts);
        buf.writeBoolean(startWithFireball);
        buf.writeBoolean(startWithBridgeEgg);
    }

    public static TeamModifier readBuf(PacketByteBuf buf) {
        return new TeamModifier(
                buf.readFloat(),
                buf.readBoolean(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readVarInt(),
                buf.readBoolean(),
                buf.readBoolean()
        );
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof TeamModifier that)) return false;
        return Float.compare(that.resourceMultiplier, resourceMultiplier) == 0
                && forgeSpawnsEmerald == that.forgeSpawnsEmerald
                && startingSharpness == that.startingSharpness
                && startingProtection == that.startingProtection
                && startingHaste == that.startingHaste
                && startingHealPool == that.startingHealPool
                && startWithIronArmor == that.startWithIronArmor
                && startWithTools == that.startWithTools
                && bonusHearts == that.bonusHearts
                && startWithFireball == that.startWithFireball
                && startWithBridgeEgg == that.startWithBridgeEgg;
    }

    @Override
    public int hashCode() {
        return Objects.hash(resourceMultiplier, forgeSpawnsEmerald, startingSharpness, startingProtection,
                startingHaste, startingHealPool, startWithIronArmor, startWithTools,
                bonusHearts, startWithFireball, startWithBridgeEgg);
    }
}
