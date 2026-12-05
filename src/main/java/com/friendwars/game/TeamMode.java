package com.friendwars.game;

public enum TeamMode {
    DYNAMIC("Dinamik", 4, 4),
    SOLO("Solo (1v1..8)", 1, 8),
    DUO("Duo (2v2..4x2)", 2, 4),
    TRIO("Trio (3v3)", 3, 4),
    SQUAD("Squad (4v4)", 4, 4);

    private final String displayName;
    private final int maxPlayersPerTeam;
    private final int defaultIslandCount;

    TeamMode(String displayName, int maxPlayersPerTeam, int defaultIslandCount) {
        this.displayName = displayName;
        this.maxPlayersPerTeam = maxPlayersPerTeam;
        this.defaultIslandCount = defaultIslandCount;
    }

    public String getDisplayName() {
        return displayName;
    }

    public int getMaxPlayersPerTeam() {
        return maxPlayersPerTeam;
    }

    public int getDefaultIslandCount() {
        return defaultIslandCount;
    }

    public int resolveIslandCount(int activeTeamCount) {
        if (this == SOLO) {
            return activeTeamCount > 4 ? 8 : 4;
        }
        if (this == DYNAMIC) {
            if (activeTeamCount <= 2) {
                return 2;
            }
            return activeTeamCount <= 4 ? 4 : 8;
        }
        return activeTeamCount > 4 ? 8 : defaultIslandCount;
    }
}
