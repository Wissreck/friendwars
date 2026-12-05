package com.friendwars.item;

import com.friendwars.game.MatchManager;
import com.friendwars.game.TeamColor;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

public class TeamSelectorItem extends Item {
    public TeamSelectorItem(Settings settings) {
        super(settings);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (!world.isClient && user instanceof ServerPlayerEntity player) {
            MatchManager manager = MatchManager.getInstance();
            TeamColor current = manager.getPlayerTeam(player.getUuid());
            TeamColor[] all = TeamColor.values();
            TeamColor next = current == null ? all[0] : all[(current.ordinal() + 1) % all.length];
            manager.assignPlayerTeam(player, next);
        }
        return TypedActionResult.success(stack, world.isClient());
    }
}
