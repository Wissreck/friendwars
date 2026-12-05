package com.friendwars.item;

import com.friendwars.game.MatchManager;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.SmallFireballEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public class FireballItem extends Item {
    public FireballItem(Settings settings) {
        super(settings);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (!world.isClient && world instanceof ServerWorld serverWorld && user instanceof ServerPlayerEntity serverPlayer) {
            Vec3d look = user.getRotationVec(1.0F).normalize();
            Vec3d spawnPos = user.getEyePos().add(look.multiply(0.8));
            SmallFireballEntity fireball = new SmallFireballEntity(serverWorld, user, look.multiply(1.35));
            fireball.setPosition(spawnPos.x, spawnPos.y, spawnPos.z);
            fireball.setVelocity(look.multiply(1.35));
            serverWorld.spawnEntity(fireball);

            MatchManager.getInstance().trackFireball(fireball, serverPlayer.getUuid());

            serverWorld.playSound(null, user.getX(), user.getY(), user.getZ(),
                    SoundEvents.ENTITY_GHAST_SHOOT, SoundCategory.PLAYERS, 0.8F, 1.1F);

            int cooldown = MatchManager.getInstance().getConfig().getSpecialMode() == com.friendwars.game.SpecialGameMode.FIREBALL_MADNESS ? 5 : 10;
            user.getItemCooldownManager().set(this, cooldown);
            if (!user.getAbilities().creativeMode) {
                stack.decrement(1);
            }
        }
        return TypedActionResult.success(stack, world.isClient());
    }
}
