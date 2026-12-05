package com.friendwars.bedwars;

import com.friendwars.game.PlayerMatchData;
import com.friendwars.game.TeamColor;
import com.friendwars.game.TeamState;
import com.friendwars.item.BedWarsItems;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.PotionContentsComponent;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class ShopCatalog {
    public enum Currency {
        IRON("Demir", Items.IRON_INGOT, Formatting.WHITE, 0xFFE6E6E6),
        GOLD("Altın", Items.GOLD_INGOT, Formatting.GOLD, 0xFFFFD54F),
        DIAMOND("Elmas", Items.DIAMOND, Formatting.AQUA, 0xFF4DD0E1),
        EMERALD("Zümrüt", Items.EMERALD, Formatting.GREEN, 0xFF66BB6A);

        private final String displayName;
        private final Item item;
        private final Formatting formatting;
        private final int color;

        Currency(String displayName, Item item, Formatting formatting, int color) {
            this.displayName = displayName;
            this.item = item;
            this.formatting = formatting;
            this.color = color;
        }

        public String getDisplayName() {
            return displayName;
        }

        public Item getItem() {
            return item;
        }

        public Formatting getFormatting() {
            return formatting;
        }

        public int getColor() {
            return color;
        }
    }

    public enum ShopCategory {
        QUICK_BUY("Hızlı Al"),
        BLOCKS("Bloklar"),
        MELEE("Yakın Dövüş"),
        ARMOR("Zırh"),
        TOOLS("Aletler"),
        RANGED("Ok & Yay"),
        POTIONS("İksirler"),
        UTILITY("Özel Eşyalar");

        private final String displayName;

        ShopCategory(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    public enum EntryKind {
        NORMAL,
        TEAM_WOOL,
        TEAM_TERRACOTTA,
        TEAM_GLASS,
        ARMOR_CHAINMAIL,
        ARMOR_IRON,
        ARMOR_DIAMOND,
        PICKAXE_UPGRADE,
        AXE_UPGRADE,
        SHEARS_UPGRADE,
        KNOCKBACK_STICK,
        INVIS_POTION,
        JUMP_POTION,
        SPEED_POTION
    }

    public record ShopEntry(
            String id,
            String displayName,
            ShopCategory category,
            boolean quickBuy,
            Currency currency,
            int cost,
            int count,
            Item icon,
            EntryKind kind
    ) {
    }

    public enum TeamUpgradeId {
        SHARPNESS("Keskinlik Kılıç", "Takım kılıçlarına Keskinlik verir (Maks II)", 2),
        PROTECTION("Güçlendirilmiş Zırh", "Takım zırhlarına Koruma verir (Maks IV)", 4),
        HASTE("Manyak Madenci", "Takıma kalıcı Acele efekti verir (Maks II)", 2),
        FORGE("Demir Fırını", "Ada kaynak hızını artırır (Sv.3 Zümrüt açar)", 4),
        HEAL_POOL("İyileştirme Havuzu", "Ada çevresinde Yenilenme I sağlar", 1),
        TRAP_BLINDNESS("Körlük Tuzağı", "Üsse giren rakibe Körlük + Yavaşlık verir", 3),
        TRAP_FATIGUE("Yorgunluk Tuzağı", "Üsse giren rakibe Madenci Yorgunluğu verir", 3),
        TRAP_ALARM("Alarm Tuzağı", "Görünmez rakibi açığa çıkarır ve uyarır", 3);

        private final String displayName;
        private final String description;
        private final int maxLevel;

        TeamUpgradeId(String displayName, String description, int maxLevel) {
            this.displayName = displayName;
            this.description = description;
            this.maxLevel = maxLevel;
        }

        public String getDisplayName() {
            return displayName;
        }

        public String getDescription() {
            return description;
        }

        public int getMaxLevel() {
            return maxLevel;
        }
    }

    private static final Map<String, ShopEntry> ENTRIES = new LinkedHashMap<>();

    static {
        // Blocks
        add(new ShopEntry("wool", "Yün x16", ShopCategory.BLOCKS, true, Currency.IRON, 4, 16, Items.WHITE_WOOL, EntryKind.TEAM_WOOL));
        add(new ShopEntry("terracotta", "Sert Kil x16", ShopCategory.BLOCKS, true, Currency.IRON, 12, 16, Items.TERRACOTTA, EntryKind.TEAM_TERRACOTTA));
        add(new ShopEntry("blast_glass", "Patlamaz Cam x4", ShopCategory.BLOCKS, false, Currency.IRON, 12, 4, Items.WHITE_STAINED_GLASS, EntryKind.TEAM_GLASS));
        add(new ShopEntry("end_stone", "End Taşı x12", ShopCategory.BLOCKS, true, Currency.IRON, 24, 12, Items.END_STONE, EntryKind.NORMAL));
        add(new ShopEntry("oak_planks", "Meşe Tahta x16", ShopCategory.BLOCKS, false, Currency.GOLD, 4, 16, Items.OAK_PLANKS, EntryKind.NORMAL));
        add(new ShopEntry("obsidian", "Obsidyen x4", ShopCategory.BLOCKS, false, Currency.EMERALD, 4, 4, Items.OBSIDIAN, EntryKind.NORMAL));
        add(new ShopEntry("ladder", "Merdiven x8", ShopCategory.BLOCKS, false, Currency.IRON, 4, 8, Items.LADDER, EntryKind.NORMAL));

        // Melee
        add(new ShopEntry("stone_sword", "Taş Kılıç", ShopCategory.MELEE, true, Currency.IRON, 10, 1, Items.STONE_SWORD, EntryKind.NORMAL));
        add(new ShopEntry("iron_sword", "Demir Kılıç", ShopCategory.MELEE, true, Currency.GOLD, 7, 1, Items.IRON_SWORD, EntryKind.NORMAL));
        add(new ShopEntry("diamond_sword", "Elmas Kılıç", ShopCategory.MELEE, false, Currency.EMERALD, 4, 1, Items.DIAMOND_SWORD, EntryKind.NORMAL));
        add(new ShopEntry("kb_stick", "Savurma Çubuğu (KB I)", ShopCategory.MELEE, true, Currency.GOLD, 5, 1, Items.STICK, EntryKind.KNOCKBACK_STICK));

        // Armor (permanent)
        add(new ShopEntry("chain_armor", "Kalıcı Zincir Zırh", ShopCategory.ARMOR, false, Currency.IRON, 40, 1, Items.CHAINMAIL_BOOTS, EntryKind.ARMOR_CHAINMAIL));
        add(new ShopEntry("iron_armor", "Kalıcı Demir Zırh", ShopCategory.ARMOR, true, Currency.GOLD, 12, 1, Items.IRON_BOOTS, EntryKind.ARMOR_IRON));
        add(new ShopEntry("diamond_armor", "Kalıcı Elmas Zırh", ShopCategory.ARMOR, false, Currency.EMERALD, 6, 1, Items.DIAMOND_BOOTS, EntryKind.ARMOR_DIAMOND));

        // Tools (permanent / tier-based)
        add(new ShopEntry("shears", "Kalıcı Makas", ShopCategory.TOOLS, true, Currency.IRON, 20, 1, Items.SHEARS, EntryKind.SHEARS_UPGRADE));
        add(new ShopEntry("pickaxe", "Kazma Yükseltme", ShopCategory.TOOLS, true, Currency.IRON, 10, 1, Items.WOODEN_PICKAXE, EntryKind.PICKAXE_UPGRADE));
        add(new ShopEntry("axe", "Balta Yükseltme", ShopCategory.TOOLS, false, Currency.IRON, 10, 1, Items.WOODEN_AXE, EntryKind.AXE_UPGRADE));

        // Ranged
        add(new ShopEntry("bow", "Yay", ShopCategory.RANGED, false, Currency.GOLD, 12, 1, Items.BOW, EntryKind.NORMAL));
        add(new ShopEntry("arrows", "Ok x6", ShopCategory.RANGED, false, Currency.GOLD, 2, 6, Items.ARROW, EntryKind.NORMAL));

        // Potions
        add(new ShopEntry("speed_potion", "Hız II İksiri (45s)", ShopCategory.POTIONS, false, Currency.EMERALD, 1, 1, Items.POTION, EntryKind.SPEED_POTION));
        add(new ShopEntry("jump_potion", "Zıplama V İksiri (45s)", ShopCategory.POTIONS, false, Currency.EMERALD, 1, 1, Items.POTION, EntryKind.JUMP_POTION));
        add(new ShopEntry("invis_potion", "Görünmezlik İksiri (30s)", ShopCategory.POTIONS, true, Currency.EMERALD, 2, 1, Items.POTION, EntryKind.INVIS_POTION));

        // Utility / Special BedWars Items
        add(new ShopEntry("golden_apple", "Altın Elma", ShopCategory.UTILITY, true, Currency.GOLD, 3, 1, Items.GOLDEN_APPLE, EntryKind.NORMAL));
        add(new ShopEntry("fireball", "Ateş Topu", ShopCategory.UTILITY, true, Currency.IRON, 40, 1, BedWarsItems.FIREBALL, EntryKind.NORMAL));
        add(new ShopEntry("instant_tnt", "Anlık TNT", ShopCategory.UTILITY, true, Currency.GOLD, 4, 1, BedWarsItems.INSTANT_TNT, EntryKind.NORMAL));
        add(new ShopEntry("bridge_egg", "Köprü Yumurtası", ShopCategory.UTILITY, true, Currency.EMERALD, 1, 1, BedWarsItems.BRIDGE_EGG, EntryKind.NORMAL));
        add(new ShopEntry("popup_tower", "Hızlı Kule", ShopCategory.UTILITY, false, Currency.IRON, 24, 1, BedWarsItems.POPUP_TOWER, EntryKind.NORMAL));
        add(new ShopEntry("bedbug", "Yatak Böceği", ShopCategory.UTILITY, false, Currency.IRON, 30, 1, BedWarsItems.BEDBUG, EntryKind.NORMAL));
        add(new ShopEntry("dream_defender", "Rüya Muhafızı (Golem)", ShopCategory.UTILITY, false, Currency.IRON, 120, 1, BedWarsItems.DREAM_DEFENDER, EntryKind.NORMAL));
        add(new ShopEntry("magic_milk", "Sihirli Süt", ShopCategory.UTILITY, false, Currency.GOLD, 4, 1, BedWarsItems.MAGIC_MILK, EntryKind.NORMAL));
        add(new ShopEntry("ender_pearl", "Ender İncisi", ShopCategory.UTILITY, false, Currency.EMERALD, 4, 1, Items.ENDER_PEARL, EntryKind.NORMAL));
        add(new ShopEntry("water_bucket", "Su Kovası", ShopCategory.UTILITY, false, Currency.GOLD, 3, 1, Items.WATER_BUCKET, EntryKind.NORMAL));
    }

    private ShopCatalog() {
    }

    private static void add(ShopEntry entry) {
        ENTRIES.put(entry.id(), entry);
    }

    public static List<ShopEntry> getEntries(ShopCategory category) {
        List<ShopEntry> result = new ArrayList<>();
        for (ShopEntry entry : ENTRIES.values()) {
            if (category == ShopCategory.QUICK_BUY) {
                if (entry.quickBuy()) {
                    result.add(entry);
                }
            } else if (entry.category() == category) {
                result.add(entry);
            }
        }
        return Collections.unmodifiableList(result);
    }

    public static Optional<ShopEntry> findById(String id) {
        return Optional.ofNullable(ENTRIES.get(id));
    }

    public static int getEffectiveCost(ShopEntry entry, PlayerMatchData data) {
        return getEffectiveCost(entry, data, 1.0f);
    }

    public static int getEffectiveCost(ShopEntry entry, PlayerMatchData data, float priceMultiplier) {
        int base;
        if (entry.kind() == EntryKind.PICKAXE_UPGRADE) {
            base = switch (data.getPickaxeTier()) {
                case 0 -> 10; // Wood (Iron)
                case 1 -> 10; // Iron (Iron)
                case 2 -> 3;  // Gold (Gold)
                case 3 -> 6;  // Diamond (Gold)
                default -> -1;
            };
        } else if (entry.kind() == EntryKind.AXE_UPGRADE) {
            base = switch (data.getAxeTier()) {
                case 0 -> 10; // Wood (Iron)
                case 1 -> 10; // Stone (Iron)
                case 2 -> 3;  // Iron (Gold)
                case 3 -> 6;  // Diamond (Gold)
                default -> -1;
            };
        } else {
            base = entry.cost();
        }
        if (base < 0) return -1;
        return Math.max(1, Math.round(base * priceMultiplier));
    }

    public static Currency getEffectiveCurrency(ShopEntry entry, PlayerMatchData data) {
        if (entry.kind() == EntryKind.PICKAXE_UPGRADE) {
            return data.getPickaxeTier() >= 2 ? Currency.GOLD : Currency.IRON;
        }
        if (entry.kind() == EntryKind.AXE_UPGRADE) {
            return data.getAxeTier() >= 2 ? Currency.GOLD : Currency.IRON;
        }
        return entry.currency();
    }

    public static int getTeamUpgradeCost(TeamUpgradeId upgrade, TeamState team) {
        return switch (upgrade) {
            case SHARPNESS -> switch (team.getSharpnessLevel()) {
                case 0 -> 4;
                case 1 -> 8;
                default -> -1;
            };
            case PROTECTION -> switch (team.getProtectionLevel()) {
                case 0 -> 2;
                case 1 -> 4;
                case 2 -> 8;
                case 3 -> 16;
                default -> -1;
            };
            case HASTE -> switch (team.getHasteLevel()) {
                case 0 -> 2;
                case 1 -> 4;
                default -> -1;
            };
            case FORGE -> switch (team.getForgeLevel()) {
                case 0 -> 2;
                case 1 -> 4;
                case 2 -> 6;
                case 3 -> 8;
                default -> -1;
            };
            case HEAL_POOL -> team.isHealPoolUnlocked() ? -1 : 1;
            case TRAP_BLINDNESS, TRAP_FATIGUE, TRAP_ALARM -> team.getActiveTraps().size() >= 3 ? -1 : team.getNextTrapCost();
        };
    }

    public static ItemStack createPurchasedStack(ShopEntry entry, TeamColor teamColor, RegistryWrapper.WrapperLookup registries) {
        return switch (entry.kind()) {
            case TEAM_WOOL -> new ItemStack(teamColor != null ? teamColor.getWool() : Items.WHITE_WOOL, entry.count());
            case TEAM_TERRACOTTA -> new ItemStack(teamColor != null ? teamColor.getTerracotta() : Items.TERRACOTTA, entry.count());
            case TEAM_GLASS -> new ItemStack(teamColor != null ? teamColor.getStainedGlass() : Items.WHITE_STAINED_GLASS, entry.count());
            case KNOCKBACK_STICK -> {
                ItemStack stick = new ItemStack(Items.STICK, 1);
                var enchLookup = registries.getWrapperOrThrow(RegistryKeys.ENCHANTMENT);
                stick.addEnchantment(enchLookup.getOrThrow(Enchantments.KNOCKBACK), 1);
                stick.set(DataComponentTypes.CUSTOM_NAME, Text.literal("Savurma Çubuğu").formatted(Formatting.GOLD));
                yield stick;
            }
            case SPEED_POTION -> createCustomPotion("Hız II İksiri", Formatting.AQUA,
                    new StatusEffectInstance(StatusEffects.SPEED, 45 * 20, 1));
            case JUMP_POTION -> createCustomPotion("Zıplama V İksiri", Formatting.GREEN,
                    new StatusEffectInstance(StatusEffects.JUMP_BOOST, 45 * 20, 4));
            case INVIS_POTION -> createCustomPotion("Görünmezlik İksiri", Formatting.LIGHT_PURPLE,
                    new StatusEffectInstance(StatusEffects.INVISIBILITY, 30 * 20, 0));
            default -> new ItemStack(entry.icon(), entry.count());
        };
    }

    public static ItemStack createPickaxeForTier(int tier, RegistryWrapper.WrapperLookup registries) {
        Item item = switch (tier) {
            case 1 -> Items.WOODEN_PICKAXE;
            case 2 -> Items.IRON_PICKAXE;
            case 3 -> Items.GOLDEN_PICKAXE;
            case 4 -> Items.DIAMOND_PICKAXE;
            default -> Items.AIR;
        };
        if (item == Items.AIR) return ItemStack.EMPTY;
        ItemStack stack = new ItemStack(item);
        var enchLookup = registries.getWrapperOrThrow(RegistryKeys.ENCHANTMENT);
        int effLevel = Math.min(3, tier);
        stack.addEnchantment(enchLookup.getOrThrow(Enchantments.EFFICIENCY), effLevel);
        return stack;
    }

    public static ItemStack createAxeForTier(int tier, RegistryWrapper.WrapperLookup registries) {
        Item item = switch (tier) {
            case 1 -> Items.WOODEN_AXE;
            case 2 -> Items.STONE_AXE;
            case 3 -> Items.IRON_AXE;
            case 4 -> Items.DIAMOND_AXE;
            default -> Items.AIR;
        };
        if (item == Items.AIR) return ItemStack.EMPTY;
        ItemStack stack = new ItemStack(item);
        var enchLookup = registries.getWrapperOrThrow(RegistryKeys.ENCHANTMENT);
        int effLevel = Math.min(3, tier);
        stack.addEnchantment(enchLookup.getOrThrow(Enchantments.EFFICIENCY), effLevel);
        return stack;
    }

    private static ItemStack createCustomPotion(String name, Formatting color, StatusEffectInstance effect) {
        ItemStack stack = new ItemStack(Items.POTION);
        PotionContentsComponent contents = new PotionContentsComponent(
                Optional.empty(),
                Optional.of(color.getColorValue() != null ? color.getColorValue() : 0xFFFFFF),
                List.of(effect)
        );
        stack.set(DataComponentTypes.POTION_CONTENTS, contents);
        stack.set(DataComponentTypes.CUSTOM_NAME, Text.literal(name).formatted(color));
        return stack;
    }
}
