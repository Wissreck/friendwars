package com.friendwars.item;

import com.friendwars.FriendWarsMod;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public final class BedWarsItems {
    public static final Item FIREBALL = register("fireball", new FireballItem(new Item.Settings().maxCount(16)));
    public static final Item BRIDGE_EGG = register("bridge_egg", new BridgeEggItem(new Item.Settings().maxCount(16)));
    public static final Item POPUP_TOWER = register("popup_tower", new PopupTowerItem(new Item.Settings().maxCount(8)));
    public static final Item BEDBUG = register("bedbug", new BedbugItem(new Item.Settings().maxCount(16)));
    public static final Item DREAM_DEFENDER = register("dream_defender", new DreamDefenderItem(new Item.Settings().maxCount(4)));
    public static final Item MAGIC_MILK = register("magic_milk", new MagicMilkItem(new Item.Settings().maxCount(4)));
    public static final Item INSTANT_TNT = register("instant_tnt", new InstantTntItem(new Item.Settings().maxCount(16)));
    public static final Item LOBBY_CONFIG = register("lobby_config", new LobbyConfigItem(new Item.Settings().maxCount(1)));
    public static final Item TEAM_SELECTOR = register("team_selector", new TeamSelectorItem(new Item.Settings().maxCount(1)));

    public static final RegistryKey<ItemGroup> ITEM_GROUP_KEY = RegistryKey.of(
            RegistryKeys.ITEM_GROUP,
            Identifier.of(FriendWarsMod.MOD_ID, "items")
    );

    private BedWarsItems() {
    }

    private static Item register(String path, Item item) {
        return Registry.register(Registries.ITEM, Identifier.of(FriendWarsMod.MOD_ID, path), item);
    }

    public static void init() {
        Registry.register(Registries.ITEM_GROUP, ITEM_GROUP_KEY, FabricItemGroup.builder()
                .icon(() -> new ItemStack(FIREBALL))
                .displayName(Text.translatable("itemGroup.friendwars.items"))
                .entries((context, entries) -> {
                    entries.add(FIREBALL);
                    entries.add(BRIDGE_EGG);
                    entries.add(POPUP_TOWER);
                    entries.add(BEDBUG);
                    entries.add(DREAM_DEFENDER);
                    entries.add(MAGIC_MILK);
                    entries.add(INSTANT_TNT);
                    entries.add(LOBBY_CONFIG);
                    entries.add(TEAM_SELECTOR);
                })
                .build());
    }
}
