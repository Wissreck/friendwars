package com.friendwars.game;

import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.util.Formatting;

public enum TeamColor {
    RED("Kırmızı", "R", Formatting.RED, 0xFFFF3B30, 0xCC2222, Blocks.RED_WOOL, Blocks.RED_TERRACOTTA, Blocks.RED_STAINED_GLASS, Blocks.RED_BED),
    BLUE("Mavi", "B", Formatting.BLUE, 0xFF007AFF, 0x2244CC, Blocks.BLUE_WOOL, Blocks.BLUE_TERRACOTTA, Blocks.BLUE_STAINED_GLASS, Blocks.BLUE_BED),
    GREEN("Yeşil", "G", Formatting.GREEN, 0xFF34C759, 0x22AA33, Blocks.LIME_WOOL, Blocks.LIME_TERRACOTTA, Blocks.LIME_STAINED_GLASS, Blocks.LIME_BED),
    YELLOW("Sarı", "Y", Formatting.YELLOW, 0xFFFFCC00, 0xDDCC22, Blocks.YELLOW_WOOL, Blocks.YELLOW_TERRACOTTA, Blocks.YELLOW_STAINED_GLASS, Blocks.YELLOW_BED),
    AQUA("Turkuaz", "A", Formatting.AQUA, 0xFF32ADE6, 0x22BBCC, Blocks.CYAN_WOOL, Blocks.CYAN_TERRACOTTA, Blocks.CYAN_STAINED_GLASS, Blocks.CYAN_BED),
    WHITE("Beyaz", "W", Formatting.WHITE, 0xFFF2F2F7, 0xEEEEEE, Blocks.WHITE_WOOL, Blocks.WHITE_TERRACOTTA, Blocks.WHITE_STAINED_GLASS, Blocks.WHITE_BED),
    PINK("Pembe", "P", Formatting.LIGHT_PURPLE, 0xFFFF2D55, 0xEE66AA, Blocks.PINK_WOOL, Blocks.PINK_TERRACOTTA, Blocks.PINK_STAINED_GLASS, Blocks.PINK_BED),
    GRAY("Gri", "S", Formatting.GRAY, 0xFF8E8E93, 0x666677, Blocks.GRAY_WOOL, Blocks.GRAY_TERRACOTTA, Blocks.GRAY_STAINED_GLASS, Blocks.GRAY_BED);

    private final String displayName;
    private final String shortTag;
    private final Formatting formatting;
    private final int argbColor;
    private final int armorColor;
    private final Block wool;
    private final Block terracotta;
    private final Block stainedGlass;
    private final Block bed;

    TeamColor(String displayName, String shortTag, Formatting formatting, int argbColor, int armorColor,
              Block wool, Block terracotta, Block stainedGlass, Block bed) {
        this.displayName = displayName;
        this.shortTag = shortTag;
        this.formatting = formatting;
        this.argbColor = argbColor;
        this.armorColor = armorColor;
        this.wool = wool;
        this.terracotta = terracotta;
        this.stainedGlass = stainedGlass;
        this.bed = bed;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getShortTag() {
        return shortTag;
    }

    public Formatting getFormatting() {
        return formatting;
    }

    public int getArgbColor() {
        return argbColor;
    }

    public int getArmorColor() {
        return armorColor;
    }

    public Block getWool() {
        return wool;
    }

    public Block getTerracotta() {
        return terracotta;
    }

    public Block getStainedGlass() {
        return stainedGlass;
    }

    public Block getBed() {
        return bed;
    }

    public static TeamColor fromName(String name) {
        for (TeamColor color : values()) {
            if (color.name().equalsIgnoreCase(name) || color.displayName.equalsIgnoreCase(name)) {
                return color;
            }
        }
        return null;
    }
}
