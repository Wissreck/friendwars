package com.friendwars.game;

/**
 * 12 special BedWars game modes with distinct physics, economy, and combat mutators.
 */
public enum SpecialGameMode {
    CLASSIC(
            "Klasik BedWars",
            "Klasik",
            "Standart dengeli BedWars kuralları, klasik ekonomi ve 1.21 PvP.",
            0xFFFFC107
    ),
    RUSH(
            "Hızlı Oyun (Rush)",
            "Rush",
            "2.5x jeneratör, 64 yün + aletlerle doğuş, oto yatak koruması ve 2sn doğuş!",
            0xFFFF5722
    ),
    LOW_GRAVITY(
            "Düşük Yerçekimi",
            "Ay Modu",
            "0.35x yerçekimi, düşme hasarı kapalı ve yüksek zıplama ile hava savaşları!",
            0xFF4DD0E1
    ),
    ULTIMATE_CHAOS(
            "Süper Hız & Kaos",
            "Overdrive",
            "4.0x jeneratör, tüm fırınlarda Zümrüt, 1.4x hız ve %50 indirimli mağaza!",
            0xFFE040FB
    ),
    ONE_HIT(
            "Tek Vuruş (Cam)",
            "Glass",
            "Herkes 2 kalp (4 HP) ile başlar, 2sn yeniden doğuş — ultra hızlı refleks modu!",
            0xFFFF1744
    ),
    TANK_WARS(
            "Dev Tanklar",
            "Tank",
            "20 kalp (40 HP), başlangıç Demir Zırh + Koruma II ve ağır kuşatma savaşları!",
            0xFF607D8B
    ),
    FIREBALL_MADNESS(
            "Ateş Topu Çılgınlığı",
            "Fireball",
            "Her 12sn bedava Ateş Topu, yarı bekleme süresi ve süper ateş topu zıplaması!",
            0xFFFF9100
    ),
    NO_BEDS(
            "Yataksız Hayatta Kalma",
            "Yataksız",
            "Yatak yok, tek can! 15 kalp, Demir Zırh ve 2x kaynakla taktiksel final savaşı.",
            0xFFD50000
    ),
    LUCKY_DROPS(
            "Şanslı Yağmur",
            "Şanslı",
            "Her 25sn tüm oyunculara rastgele özel BedWars eşyası (İnci, Kule, TNT...) düşer!",
            0xFFFFEA00
    ),
    KNOCKBACK_ARENA(
            "Savurma Arenası",
            "Sumo Sky",
            "Savurma II çubukla doğuş, 2.0x geri tepme çarpanı — rakipleri boşluğa uçur!",
            0xFF00E676
    ),
    MID_EMERALD_FRENZY(
            "Zümrüt Fırtınası",
            "Zümrüt+",
            "Fırınlardan Zümrüt çıkar, Elmas/Zümrüt jeneratörleri Tier II ve 3x hızlı başlar!",
            0xFF00C853
    ),
    VAMPIRIC(
            "Vampir Savaşları",
            "Vampir",
            "Öldürmede tam can + kalıcı +1 kalp (maks +10) + 6sn Hız II & Güç I!",
            0xFFB71C1C
    );

    private final String displayName;
    private final String shortName;
    private final String description;
    private final int accentColor;

    SpecialGameMode(String displayName, String shortName, String description, int accentColor) {
        this.displayName = displayName;
        this.shortName = shortName;
        this.description = description;
        this.accentColor = accentColor;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getShortName() {
        return shortName;
    }

    public String getDescription() {
        return description;
    }

    public int getAccentColor() {
        return accentColor;
    }

    public static SpecialGameMode fromName(String name) {
        for (SpecialGameMode mode : values()) {
            if (mode.name().equalsIgnoreCase(name)
                    || mode.shortName.equalsIgnoreCase(name)
                    || mode.displayName.equalsIgnoreCase(name)) {
                return mode;
            }
        }
        return null;
    }
}
