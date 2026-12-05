package com.friendwars.game;

public enum GameState {
    IDLE("Beklemede"),
    LOBBY("Lobi"),
    STARTING("Başlıyor"),
    ACTIVE("Aktif Maç"),
    ENDING("Bitiş"),
    RESETTING("Sıfırlanıyor");

    private final String displayName;

    GameState(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public boolean isInArena() {
        return this == LOBBY || this == STARTING || this == ACTIVE || this == ENDING;
    }
}
