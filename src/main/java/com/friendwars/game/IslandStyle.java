package com.friendwars.game;

/**
 * Controls the physical island size, spacing, and layout style generated in the void arena.
 */
public enum IslandStyle {
    AUTO("Otomatik", 8, 62.0, 74.0),
    SOLO_COMPACT("Tek Kişilik Ada", 5, 46.0, 56.0),
    STANDARD("Standart Ada", 8, 62.0, 74.0),
    MEGA("Büyük Kale Adası", 10, 72.0, 84.0);

    private final String displayName;
    private final int islandRadius;
    private final double baseTeamRadius;
    private final double eightTeamRadius;

    IslandStyle(String displayName, int islandRadius, double baseTeamRadius, double eightTeamRadius) {
        this.displayName = displayName;
        this.islandRadius = islandRadius;
        this.baseTeamRadius = baseTeamRadius;
        this.eightTeamRadius = eightTeamRadius;
    }

    public String getDisplayName() {
        return displayName;
    }

    public int getIslandRadius() {
        return islandRadius;
    }

    public double getTeamDistance(int islandCount) {
        return islandCount >= 8 ? eightTeamRadius : baseTeamRadius;
    }

    public IslandStyle resolve(TeamMode teamMode) {
        if (this == AUTO) {
            return teamMode == TeamMode.SOLO ? SOLO_COMPACT : STANDARD;
        }
        return this;
    }
}
