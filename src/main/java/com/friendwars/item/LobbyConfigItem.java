package com.friendwars.item;

import com.friendwars.network.FriendWarsNetworking;
import com.friendwars.network.OpenScreenPayload;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

public class LobbyConfigItem extends Item {
    public LobbyConfigItem(Settings settings) {
        super(settings);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (!world.isClient && user instanceof ServerPlayerEntity player) {
            FriendWarsNetworking.sendOpenScreen(player, OpenScreenPayload.ScreenKind.MATCH_CONFIG);
        }
        return TypedActionResult.success(stack, world.isClient());
    }
}
