package com.friendwars;

import com.friendwars.command.BedWarsCommands;
import com.friendwars.dimension.ArenaDimension;
import com.friendwars.game.GameState;
import com.friendwars.game.MatchManager;
import com.friendwars.item.BedWarsItems;
import com.friendwars.network.FriendWarsNetworking;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class FriendWarsMod implements ModInitializer {
    public static final String MOD_ID = "friendwars";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        LOGGER.info("Initializing FriendWars BedWars & Mini-Game Mod (Fabric 1.21.1)");

        BedWarsItems.init();
        FriendWarsNetworking.registerPayloadsAndServerReceivers();

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                BedWarsCommands.register(dispatcher));

        ServerTickEvents.END_SERVER_TICK.register(server -> MatchManager.getInstance().tick(server));

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
                MatchManager.getInstance().syncStateToPlayer(handler.getPlayer()));

        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            if (MatchManager.getInstance().getState() != GameState.IDLE) {
                MatchManager.getInstance().stopMatch(server, null);
            }
        });

        // Protect map blocks & handle enemy bed destruction
        PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, blockEntity) -> {
            if (world instanceof ServerWorld serverWorld && player instanceof ServerPlayerEntity serverPlayer) {
                return MatchManager.getInstance().onBlockBreak(serverWorld, serverPlayer, pos);
            }
            return true;
        });

        // Track player-placed blocks inside the active arena without needing Mixins
        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            if (!world.isClient && world instanceof ServerWorld serverWorld
                    && serverWorld.getRegistryKey().equals(ArenaDimension.ARENA_WORLD_KEY)
                    && MatchManager.getInstance().getState() == GameState.ACTIVE) {
                ItemStack stack = player.getStackInHand(hand);
                if (stack.getItem() instanceof BlockItem) {
                    BlockPos placedPos = hitResult.getBlockPos().offset(hitResult.getSide());
                    BlockPos clickedPos = hitResult.getBlockPos();
                    boolean wasClickedReplaceable = serverWorld.getBlockState(clickedPos).isReplaceable();
                    BlockPos finalPos = wasClickedReplaceable ? clickedPos.toImmutable() : placedPos.toImmutable();
                    serverWorld.getServer().execute(() -> {
                        if (!serverWorld.getBlockState(finalPos).isAir()) {
                            MatchManager.getInstance().onBlockPlaced(serverWorld, finalPos);
                        }
                    });
                }
            }
            return ActionResult.PASS;
        });

        // Shop & Team Upgrade Villager interaction
        UseEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (!world.isClient && player instanceof ServerPlayerEntity serverPlayer) {
                if (MatchManager.getInstance().onEntityInteract(serverPlayer, entity)) {
                    return ActionResult.SUCCESS;
                }
            }
            return ActionResult.PASS;
        });

        // Prevent friendly fire, break invisibility on damage, and track last attacker
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (entity instanceof ServerPlayerEntity victim) {
                return MatchManager.getInstance().onPlayerDamaged(victim, source.getAttacker());
            }
            return true;
        });

        // Intercept lethal damage in active BedWars arena for instant zero-screen spectator respawn
        ServerLivingEntityEvents.ALLOW_DEATH.register((entity, damageSource, damageAmount) -> {
            if (entity instanceof ServerPlayerEntity victim
                    && victim.getWorld() instanceof ServerWorld serverWorld
                    && serverWorld.getRegistryKey().equals(ArenaDimension.ARENA_WORLD_KEY)
                    && MatchManager.getInstance().getState() == GameState.ACTIVE) {
                MatchManager.getInstance().handlePlayerEliminationOrDeath(serverWorld, victim);
                return false;
            }
            return true;
        });
    }
}
