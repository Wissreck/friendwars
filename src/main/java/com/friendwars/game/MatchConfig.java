package com.friendwars.game;

import com.friendwars.map.MapTheme;
import net.minecraft.network.PacketByteBuf;

import java.util.EnumMap;
import java.util.Map;

/**
 * Complete configurable match settings editable from MatchConfigScreen or commands.
 * Includes 16 map themes, solo/standard/mega island styles, 12 special game modes,
 * deep physics/combat/economy rules, and per-team modifiers.
 */
public class MatchConfig {
    private String gameModeId = "bedwars";
    private SpecialGameMode specialMode = SpecialGameMode.CLASSIC;
    private MapTheme selectedTheme = MapTheme.MEDIEVAL;
    private boolean randomMap = false;
    private TeamMode teamMode = TeamMode.DYNAMIC;
    private IslandStyle islandStyle = IslandStyle.AUTO;

    // Economy & Timers
    private float globalGeneratorMultiplier = 1.0f;
    private float shopPriceMultiplier = 1.0f;
    private int respawnDelaySeconds = 5;
    private int bedAutoDestroyMinutes = 0; // 0 = off, 5..30 min

    // Physics & Combat Rules
    private int maxHealth = 20;               // 4..40 HP (2..20 hearts)
    private float gravityMultiplier = 1.0f;   // 0.25x..2.0x
    private float speedMultiplier = 1.0f;     // 0.75x..2.0x
    private float knockbackMultiplier = 1.0f; // 0.5x..3.0x
    private boolean fallDamageEnabled = true;
    private boolean keepInventoryOnDeath = false;
    private boolean autoBedDefense = false;
    private boolean allowSoloPractice = true;

    // Starting Resources (for every player on spawn)
    private int startingWoolCount = 0; // 0, 16, 32, 64
    private int startingIronCount = 0; // 0, 8, 16, 32
    private int startingGoldCount = 0; // 0, 4, 8, 16

    private final EnumMap<TeamColor, TeamModifier> teamModifiers = new EnumMap<>(TeamColor.class);

    public MatchConfig() {
        for (TeamColor color : TeamColor.values()) {
            teamModifiers.put(color, new TeamModifier());
        }
    }

    public MatchConfig copy() {
        MatchConfig copy = new MatchConfig();
        copy.gameModeId = this.gameModeId;
        copy.specialMode = this.specialMode;
        copy.selectedTheme = this.selectedTheme;
        copy.randomMap = this.randomMap;
        copy.teamMode = this.teamMode;
        copy.islandStyle = this.islandStyle;
        copy.globalGeneratorMultiplier = this.globalGeneratorMultiplier;
        copy.shopPriceMultiplier = this.shopPriceMultiplier;
        copy.respawnDelaySeconds = this.respawnDelaySeconds;
        copy.bedAutoDestroyMinutes = this.bedAutoDestroyMinutes;
        copy.maxHealth = this.maxHealth;
        copy.gravityMultiplier = this.gravityMultiplier;
        copy.speedMultiplier = this.speedMultiplier;
        copy.knockbackMultiplier = this.knockbackMultiplier;
        copy.fallDamageEnabled = this.fallDamageEnabled;
        copy.keepInventoryOnDeath = this.keepInventoryOnDeath;
        copy.autoBedDefense = this.autoBedDefense;
        copy.allowSoloPractice = this.allowSoloPractice;
        copy.startingWoolCount = this.startingWoolCount;
        copy.startingIronCount = this.startingIronCount;
        copy.startingGoldCount = this.startingGoldCount;
        for (Map.Entry<TeamColor, TeamModifier> entry : this.teamModifiers.entrySet()) {
            copy.teamModifiers.put(entry.getKey(), entry.getValue().copy());
        }
        return copy;
    }

    /**
     * Applies signature rules for any of the 12 SpecialGameModes while allowing the user
     * to further customize individual sliders/toggles afterward.
     */
    public void applySpecialModePreset(SpecialGameMode mode) {
        this.specialMode = mode != null ? mode : SpecialGameMode.CLASSIC;
        // Reset global gameplay knobs to clean baseline first
        this.globalGeneratorMultiplier = 1.0f;
        this.shopPriceMultiplier = 1.0f;
        this.respawnDelaySeconds = 5;
        this.bedAutoDestroyMinutes = 0;
        this.maxHealth = 20;
        this.gravityMultiplier = 1.0f;
        this.speedMultiplier = 1.0f;
        this.knockbackMultiplier = 1.0f;
        this.fallDamageEnabled = true;
        this.keepInventoryOnDeath = false;
        this.autoBedDefense = false;
        this.startingWoolCount = 0;
        this.startingIronCount = 0;
        this.startingGoldCount = 0;

        switch (this.specialMode) {
            case CLASSIC -> {
                // Standard baseline
            }
            case RUSH -> {
                this.globalGeneratorMultiplier = 2.5f;
                this.respawnDelaySeconds = 2;
                this.autoBedDefense = true;
                this.startingWoolCount = 64;
                this.speedMultiplier = 1.15f;
            }
            case LOW_GRAVITY -> {
                this.gravityMultiplier = 0.35f;
                this.fallDamageEnabled = false;
                this.knockbackMultiplier = 1.25f;
                this.startingWoolCount = 16;
            }
            case ULTIMATE_CHAOS -> {
                this.globalGeneratorMultiplier = 4.0f;
                this.shopPriceMultiplier = 0.5f;
                this.speedMultiplier = 1.4f;
                this.respawnDelaySeconds = 2;
                this.startingWoolCount = 32;
                this.startingIronCount = 16;
            }
            case ONE_HIT -> {
                this.maxHealth = 4; // 2 hearts
                this.respawnDelaySeconds = 2;
                this.globalGeneratorMultiplier = 1.5f;
                this.speedMultiplier = 1.15f;
            }
            case TANK_WARS -> {
                this.maxHealth = 40; // 20 hearts
                this.globalGeneratorMultiplier = 1.5f;
                this.knockbackMultiplier = 0.8f;
            }
            case FIREBALL_MADNESS -> {
                this.globalGeneratorMultiplier = 1.5f;
                this.fallDamageEnabled = false;
                this.knockbackMultiplier = 1.4f;
                this.startingWoolCount = 32;
            }
            case NO_BEDS -> {
                this.maxHealth = 30; // 15 hearts
                this.globalGeneratorMultiplier = 2.0f;
                this.startingWoolCount = 32;
                this.startingIronCount = 16;
                this.startingGoldCount = 4;
            }
            case LUCKY_DROPS -> {
                this.globalGeneratorMultiplier = 1.5f;
                this.startingWoolCount = 16;
            }
            case KNOCKBACK_ARENA -> {
                this.knockbackMultiplier = 2.0f;
                this.islandStyle = IslandStyle.SOLO_COMPACT;
                this.respawnDelaySeconds = 3;
                this.startingWoolCount = 32;
            }
            case MID_EMERALD_FRENZY -> {
                this.globalGeneratorMultiplier = 3.0f;
                this.shopPriceMultiplier = 0.75f;
                this.startingGoldCount = 8;
            }
            case VAMPIRIC -> {
                this.maxHealth = 20;
                this.globalGeneratorMultiplier = 1.5f;
                this.respawnDelaySeconds = 3;
            }
        }
    }

    public String getGameModeId() {
        return gameModeId;
    }

    public void setGameModeId(String gameModeId) {
        this.gameModeId = gameModeId == null || gameModeId.isBlank() ? "bedwars" : gameModeId;
    }

    public SpecialGameMode getSpecialMode() {
        return specialMode;
    }

    public void setSpecialMode(SpecialGameMode specialMode) {
        this.specialMode = specialMode != null ? specialMode : SpecialGameMode.CLASSIC;
    }

    public MapTheme getSelectedTheme() {
        return selectedTheme;
    }

    public void setSelectedTheme(MapTheme selectedTheme) {
        this.selectedTheme = selectedTheme != null ? selectedTheme : MapTheme.MEDIEVAL;
    }

    public boolean isRandomMap() {
        return randomMap;
    }

    public void setRandomMap(boolean randomMap) {
        this.randomMap = randomMap;
    }

    public TeamMode getTeamMode() {
        return teamMode;
    }

    public void setTeamMode(TeamMode teamMode) {
        this.teamMode = teamMode != null ? teamMode : TeamMode.DYNAMIC;
    }

    public IslandStyle getIslandStyle() {
        return islandStyle;
    }

    public void setIslandStyle(IslandStyle islandStyle) {
        this.islandStyle = islandStyle != null ? islandStyle : IslandStyle.AUTO;
    }

    public IslandStyle resolveIslandStyle() {
        return islandStyle.resolve(teamMode);
    }

    public float getGlobalGeneratorMultiplier() {
        return globalGeneratorMultiplier;
    }

    public void setGlobalGeneratorMultiplier(float globalGeneratorMultiplier) {
        this.globalGeneratorMultiplier = Math.max(TeamModifier.MIN_MULTIPLIER,
                Math.min(TeamModifier.MAX_MULTIPLIER, globalGeneratorMultiplier));
    }

    public float getShopPriceMultiplier() {
        return shopPriceMultiplier;
    }

    public void setShopPriceMultiplier(float shopPriceMultiplier) {
        this.shopPriceMultiplier = Math.max(0.25f, Math.min(2.0f, shopPriceMultiplier));
    }

    public int getRespawnDelaySeconds() {
        return respawnDelaySeconds;
    }

    public void setRespawnDelaySeconds(int respawnDelaySeconds) {
        this.respawnDelaySeconds = Math.max(1, Math.min(15, respawnDelaySeconds));
    }

    public int getBedAutoDestroyMinutes() {
        return bedAutoDestroyMinutes;
    }

    public void setBedAutoDestroyMinutes(int bedAutoDestroyMinutes) {
        if (bedAutoDestroyMinutes <= 0) {
            this.bedAutoDestroyMinutes = 0;
        } else {
            this.bedAutoDestroyMinutes = Math.max(5, Math.min(30, bedAutoDestroyMinutes));
        }
    }

    public int getMaxHealth() {
        return maxHealth;
    }

    public void setMaxHealth(int maxHealth) {
        this.maxHealth = Math.max(4, Math.min(40, maxHealth));
    }

    public float getGravityMultiplier() {
        return gravityMultiplier;
    }

    public void setGravityMultiplier(float gravityMultiplier) {
        this.gravityMultiplier = Math.max(0.25f, Math.min(2.0f, gravityMultiplier));
    }

    public float getSpeedMultiplier() {
        return speedMultiplier;
    }

    public void setSpeedMultiplier(float speedMultiplier) {
        this.speedMultiplier = Math.max(0.75f, Math.min(2.0f, speedMultiplier));
    }

    public float getKnockbackMultiplier() {
        return knockbackMultiplier;
    }

    public void setKnockbackMultiplier(float knockbackMultiplier) {
        this.knockbackMultiplier = Math.max(0.5f, Math.min(3.0f, knockbackMultiplier));
    }

    public boolean isFallDamageEnabled() {
        return fallDamageEnabled;
    }

    public void setFallDamageEnabled(boolean fallDamageEnabled) {
        this.fallDamageEnabled = fallDamageEnabled;
    }

    public boolean isKeepInventoryOnDeath() {
        return keepInventoryOnDeath;
    }

    public void setKeepInventoryOnDeath(boolean keepInventoryOnDeath) {
        this.keepInventoryOnDeath = keepInventoryOnDeath;
    }

    public boolean isAutoBedDefense() {
        return autoBedDefense;
    }

    public void setAutoBedDefense(boolean autoBedDefense) {
        this.autoBedDefense = autoBedDefense;
    }

    public boolean isAllowSoloPractice() {
        return allowSoloPractice;
    }

    public void setAllowSoloPractice(boolean allowSoloPractice) {
        this.allowSoloPractice = allowSoloPractice;
    }

    public int getStartingWoolCount() {
        return startingWoolCount;
    }

    public void setStartingWoolCount(int startingWoolCount) {
        this.startingWoolCount = Math.max(0, Math.min(64, startingWoolCount));
    }

    public int getStartingIronCount() {
        return startingIronCount;
    }

    public void setStartingIronCount(int startingIronCount) {
        this.startingIronCount = Math.max(0, Math.min(64, startingIronCount));
    }

    public int getStartingGoldCount() {
        return startingGoldCount;
    }

    public void setStartingGoldCount(int startingGoldCount) {
        this.startingGoldCount = Math.max(0, Math.min(32, startingGoldCount));
    }

    public TeamModifier getTeamModifier(TeamColor color) {
        return teamModifiers.computeIfAbsent(color, c -> new TeamModifier());
    }

    public Map<TeamColor, TeamModifier> getTeamModifiers() {
        return teamModifiers;
    }

    public float getEffectiveResourceMultiplier(TeamColor color) {
        return globalGeneratorMultiplier * getTeamModifier(color).getResourceMultiplier();
    }

    public void writeBuf(PacketByteBuf buf) {
        buf.writeString(gameModeId);
        buf.writeEnumConstant(specialMode);
        buf.writeEnumConstant(selectedTheme);
        buf.writeBoolean(randomMap);
        buf.writeEnumConstant(teamMode);
        buf.writeEnumConstant(islandStyle);
        buf.writeFloat(globalGeneratorMultiplier);
        buf.writeFloat(shopPriceMultiplier);
        buf.writeVarInt(respawnDelaySeconds);
        buf.writeVarInt(bedAutoDestroyMinutes);
        buf.writeVarInt(maxHealth);
        buf.writeFloat(gravityMultiplier);
        buf.writeFloat(speedMultiplier);
        buf.writeFloat(knockbackMultiplier);
        buf.writeBoolean(fallDamageEnabled);
        buf.writeBoolean(keepInventoryOnDeath);
        buf.writeBoolean(autoBedDefense);
        buf.writeBoolean(allowSoloPractice);
        buf.writeVarInt(startingWoolCount);
        buf.writeVarInt(startingIronCount);
        buf.writeVarInt(startingGoldCount);
        for (TeamColor color : TeamColor.values()) {
            getTeamModifier(color).writeBuf(buf);
        }
    }

    public static MatchConfig readBuf(PacketByteBuf buf) {
        MatchConfig config = new MatchConfig();
        config.setGameModeId(buf.readString());
        config.setSpecialMode(buf.readEnumConstant(SpecialGameMode.class));
        config.setSelectedTheme(buf.readEnumConstant(MapTheme.class));
        config.setRandomMap(buf.readBoolean());
        config.setTeamMode(buf.readEnumConstant(TeamMode.class));
        config.setIslandStyle(buf.readEnumConstant(IslandStyle.class));
        config.setGlobalGeneratorMultiplier(buf.readFloat());
        config.setShopPriceMultiplier(buf.readFloat());
        config.setRespawnDelaySeconds(buf.readVarInt());
        config.setBedAutoDestroyMinutes(buf.readVarInt());
        config.setMaxHealth(buf.readVarInt());
        config.setGravityMultiplier(buf.readFloat());
        config.setSpeedMultiplier(buf.readFloat());
        config.setKnockbackMultiplier(buf.readFloat());
        config.setFallDamageEnabled(buf.readBoolean());
        config.setKeepInventoryOnDeath(buf.readBoolean());
        config.setAutoBedDefense(buf.readBoolean());
        config.setAllowSoloPractice(buf.readBoolean());
        config.setStartingWoolCount(buf.readVarInt());
        config.setStartingIronCount(buf.readVarInt());
        config.setStartingGoldCount(buf.readVarInt());
        for (TeamColor color : TeamColor.values()) {
            config.teamModifiers.put(color, TeamModifier.readBuf(buf));
        }
        return config;
    }
}
