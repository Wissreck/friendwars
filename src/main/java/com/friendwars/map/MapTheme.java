package com.friendwars.map;

import net.minecraft.block.Block;
import net.minecraft.block.Blocks;

/**
 * 16 distinct architectural themes for FriendWars arenas.
 */
public enum MapTheme {
    MEDIEVAL(
            "Ortaçağ Kalesi",
            "Taş surlar, meşe kuleler ve fenerler",
            0xFF8C7B6B,
            Blocks.STONE_BRICKS, Blocks.COBBLESTONE, Blocks.OAK_PLANKS,
            Blocks.OAK_LOG, Blocks.STONE_BRICK_SLAB, Blocks.LANTERN,
            Blocks.MOSSY_STONE_BRICKS, ArchitectureStyle.CASTLE
    ),
    NETHER(
            "Nether Cehennemi",
            "Karataş kaleler, kızıl alevler ve parıltı taşı",
            0xFF8B1E1E,
            Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.NETHER_BRICKS, Blocks.CRIMSON_PLANKS,
            Blocks.BASALT, Blocks.BLACKSTONE_SLAB, Blocks.SHROOMLIGHT,
            Blocks.MAGMA_BLOCK, ArchitectureStyle.FORTRESS
    ),
    END(
            "End Boyutu",
            "End taşı tapınaklar, purpur sütunlar ve ışınlar",
            0xFF9B59B6,
            Blocks.END_STONE_BRICKS, Blocks.PURPUR_BLOCK, Blocks.PURPUR_PILLAR,
            Blocks.OBSIDIAN, Blocks.PURPUR_SLAB, Blocks.END_ROD,
            Blocks.AMETHYST_BLOCK, ArchitectureStyle.OBELISK
    ),
    CANDY(
            "Şeker Diyarı",
            "Pastel renkli adalar ve deniz fenerleri",
            0xFFFF7EB9,
            Blocks.PINK_CONCRETE, Blocks.WHITE_CONCRETE, Blocks.LIGHT_BLUE_CONCRETE,
            Blocks.MAGENTA_TERRACOTTA, Blocks.SMOOTH_QUARTZ_SLAB, Blocks.SEA_LANTERN,
            Blocks.YELLOW_CONCRETE, ArchitectureStyle.PAVILION
    ),
    PIRATE(
            "Korsan Koyu",
            "Koyu meşe güverteler, fıçılar ve liman iskeleleri",
            0xFF6B4226,
            Blocks.DARK_OAK_PLANKS, Blocks.SPRUCE_PLANKS, Blocks.COBBLESTONE,
            Blocks.DARK_OAK_LOG, Blocks.SPRUCE_SLAB, Blocks.LANTERN,
            Blocks.BARREL, ArchitectureStyle.SHIP
    ),
    STEAMPUNK(
            "Steampunk Çarkları",
            "Oksitli bakır, tüf taşları ve mekanik kuleler",
            0xFFB87333,
            Blocks.CUT_COPPER, Blocks.POLISHED_TUFF, Blocks.WAXED_OXIDIZED_COPPER,
            Blocks.TUFF_BRICKS, Blocks.CUT_COPPER_SLAB, Blocks.COPPER_BULB,
            Blocks.IRON_BLOCK, ArchitectureStyle.TOWER
    ),
    JUNGLE(
            "Balta Girmemiş Orman",
            "Yosunlu tapınaklar, bambu ve orman ağaçları",
            0xFF2E8B57,
            Blocks.MOSSY_COBBLESTONE, Blocks.JUNGLE_PLANKS, Blocks.BAMBOO_PLANKS,
            Blocks.JUNGLE_LOG, Blocks.MOSSY_COBBLESTONE_SLAB, Blocks.OCHRE_FROGLIGHT,
            Blocks.MOSS_BLOCK, ArchitectureStyle.TEMPLE
    ),
    GLACIER(
            "Buzul Krallığı",
            "Sıkıştırılmış buz, kar blokları ve kristal kuleler",
            0xFF70D6FF,
            Blocks.SNOW_BLOCK, Blocks.PACKED_ICE, Blocks.BLUE_ICE,
            Blocks.QUARTZ_PILLAR, Blocks.QUARTZ_SLAB, Blocks.SEA_LANTERN,
            Blocks.LIGHT_BLUE_STAINED_GLASS, ArchitectureStyle.OBELISK
    ),
    DESERT(
            "Çöl Piramidi",
            "Kumtaşı piramitler, terakota ve altın detaylar",
            0xFFD4A359,
            Blocks.SMOOTH_SANDSTONE, Blocks.CUT_SANDSTONE, Blocks.ORANGE_TERRACOTTA,
            Blocks.CHISELED_SANDSTONE, Blocks.SANDSTONE_SLAB, Blocks.GLOWSTONE,
            Blocks.GOLD_BLOCK, ArchitectureStyle.PYRAMID
    ),
    CYBERPUNK(
            "Cyberpunk Neon",
            "Siyah beton, cam neon şeritler ve kurbağa ışıkları",
            0xFF00F5D4,
            Blocks.BLACK_CONCRETE, Blocks.GRAY_CONCRETE, Blocks.CYAN_STAINED_GLASS,
            Blocks.POLISHED_DEEPSLATE, Blocks.POLISHED_DEEPSLATE_SLAB, Blocks.PEARLESCENT_FROGLIGHT,
            Blocks.MAGENTA_STAINED_GLASS, ArchitectureStyle.TOWER
    ),
    MUSHROOM(
            "Mantar Adası",
            "Misel zemin, dev kırmızı/kahverengi mantarlar",
            0xFFC84B31,
            Blocks.MYCELIUM, Blocks.RED_MUSHROOM_BLOCK, Blocks.BROWN_MUSHROOM_BLOCK,
            Blocks.MUSHROOM_STEM, Blocks.SMOOTH_STONE_SLAB, Blocks.SHROOMLIGHT,
            Blocks.TERRACOTTA, ArchitectureStyle.PAVILION
    ),
    SAKURA(
            "Sakura Tapınağı",
            "Kiraz ağacı pagodaları, kalsit ve fenerler",
            0xFFFFB7C5,
            Blocks.CALCITE, Blocks.CHERRY_PLANKS, Blocks.WHITE_TERRACOTTA,
            Blocks.CHERRY_LOG, Blocks.CHERRY_SLAB, Blocks.LANTERN,
            Blocks.CHERRY_LEAVES, ArchitectureStyle.PAGODA
    ),
    SPACE(
            "Ay Üssü",
            "Derin taş, pürüzsüz kuvars ve uzay kubbeleri",
            0xFF3A4F7A,
            Blocks.POLISHED_DEEPSLATE, Blocks.SMOOTH_QUARTZ, Blocks.DEEPSLATE_TILES,
            Blocks.IRON_BLOCK, Blocks.SMOOTH_QUARTZ_SLAB, Blocks.SEA_LANTERN,
            Blocks.TINTED_GLASS, ArchitectureStyle.DOME
    ),
    OCEAN(
            "Okyanus Tapınağı",
            "Prizmarin tuğlalar, koyu prizmarin ve deniz fenerleri",
            0xFF1B9AAA,
            Blocks.PRISMARINE_BRICKS, Blocks.DARK_PRISMARINE, Blocks.PRISMARINE,
            Blocks.DARK_PRISMARINE, Blocks.PRISMARINE_BRICK_SLAB, Blocks.SEA_LANTERN,
            Blocks.LIGHT_BLUE_CONCRETE, ArchitectureStyle.TEMPLE
    ),
    WESTERN(
            "Vahşi Batı Kanyonu",
            "Kızıl kumtaşı, akasya salonları ve saman balyaları",
            0xFFC86D3B,
            Blocks.RED_SANDSTONE, Blocks.TERRACOTTA, Blocks.ACACIA_PLANKS,
            Blocks.ACACIA_LOG, Blocks.RED_SANDSTONE_SLAB, Blocks.LANTERN,
            Blocks.HAY_BLOCK, ArchitectureStyle.FORTRESS
    ),
    SKY_TEMPLE(
            "Gökyüzü Tapınağı",
            "Kuvars sütunlar, altın kemerler ve bulut platformlar",
            0xFFF7E7CE,
            Blocks.QUARTZ_BRICKS, Blocks.WHITE_CONCRETE, Blocks.CYAN_TERRACOTTA,
            Blocks.QUARTZ_PILLAR, Blocks.QUARTZ_SLAB, Blocks.VERDANT_FROGLIGHT,
            Blocks.GOLD_BLOCK, ArchitectureStyle.PAGODA
    );

    public enum ArchitectureStyle {
        CASTLE, FORTRESS, OBELISK, PAVILION, SHIP, TOWER, TEMPLE, PYRAMID, PAGODA, DOME
    }

    private final String displayName;
    private final String description;
    private final int accentColor;
    private final Block primaryFloor;
    private final Block secondaryBlock;
    private final Block trimBlock;
    private final Block pillarBlock;
    private final Block slabBlock;
    private final Block lightBlock;
    private final Block accentBlock;
    private final ArchitectureStyle style;

    MapTheme(String displayName, String description, int accentColor,
             Block primaryFloor, Block secondaryBlock, Block trimBlock,
             Block pillarBlock, Block slabBlock, Block lightBlock,
             Block accentBlock, ArchitectureStyle style) {
        this.displayName = displayName;
        this.description = description;
        this.accentColor = accentColor;
        this.primaryFloor = primaryFloor;
        this.secondaryBlock = secondaryBlock;
        this.trimBlock = trimBlock;
        this.pillarBlock = pillarBlock;
        this.slabBlock = slabBlock;
        this.lightBlock = lightBlock;
        this.accentBlock = accentBlock;
        this.style = style;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getDescription() {
        return description;
    }

    public int getAccentColor() {
        return accentColor;
    }

    public Block getPrimaryFloor() {
        return primaryFloor;
    }

    public Block getSecondaryBlock() {
        return secondaryBlock;
    }

    public Block getTrimBlock() {
        return trimBlock;
    }

    public Block getPillarBlock() {
        return pillarBlock;
    }

    public Block getSlabBlock() {
        return slabBlock;
    }

    public Block getLightBlock() {
        return lightBlock;
    }

    public Block getAccentBlock() {
        return accentBlock;
    }

    public ArchitectureStyle getStyle() {
        return style;
    }

    public String getStructureId() {
        return name().toLowerCase();
    }

    public static MapTheme fromName(String name) {
        for (MapTheme theme : values()) {
            if (theme.name().equalsIgnoreCase(name) || theme.displayName.equalsIgnoreCase(name)) {
                return theme;
            }
        }
        return null;
    }
}
