package com.friendwars.item;

import com.friendwars.game.MatchManager;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.thrown.EggEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

public class BridgeEggItem extends Item {
    public BridgeEggItem(Settings settings) {
        super(settings);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (!world.isClient && world instanceof ServerWorld serverWorld && user instanceof ServerPlayerEntity serverPlayer) {
            EggEntity egg = new EggEntity(serverWorld, user);
            egg.setItem(stack);
            egg.setVelocity(user, user.getPitch(), user.getYaw(), 0.0F, 1.4F, 0.5F);
            serverWorld.spawnEntity(egg);

            MatchManager.getInstance().trackBridgeEgg(egg, serverPlayer.getUuid());

            serverWorld.playSound(null, user.getX(), user.getY(), user.getZ(),
                    SoundEvents.ENTITY_EGG_THROW, SoundCategory.PLAYERS, 0.7F, 1.2F);

            user.getItemCooldownManager().set(this, 10);
            if (!user.getAbilities().creativeMode) {
                stack.decrement(1);
            }
        }
        return TypedActionResult.success(stack, world.isClient());
    }
}
