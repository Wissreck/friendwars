package com.friendwars.bedwars;

import com.friendwars.game.MatchManager;
import com.friendwars.game.PlayerMatchData;
import com.friendwars.game.TeamState;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.UUID;

public class TrapManager {
    private static final double TRAP_TRIGGER_RADIUS_SQ = 9.0 * 9.0;

    public void tick(MatchManager manager, ServerWorld world, long matchTick) {
        if (matchTick % 10 != 0) return;

        for (TeamState team : manager.getTeams().values()) {
            if (team.isEliminated() || !team.isBedAlive() || team.getBedFootPos() == null) continue;

            // Heal Pool aura for friendly players near base
            if (team.isHealPoolUnlocked()) {
                for (UUID memberId : team.getAliveMembers()) {
                    ServerPlayerEntity member = world.getServer().getPlayerManager().getPlayer(memberId);
                    if (member != null && member.getWorld() == world && !member.isSpectator()) {
                        if (member.squaredDistanceTo(team.getIslandCenter().toCenterPos()) <= 14.0 * 14.0) {
                            member.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 40, 0, true, false));
                        }
                    }
                }
            }

            if (team.getActiveTraps().isEmpty() || matchTick < team.getTrapCooldownUntilTick()) continue;

            for (ServerPlayerEntity player : world.getPlayers()) {
                if (player.isSpectator() || player.isCreative()) continue;
                PlayerMatchData data = manager.getPlayerData(player.getUuid());
                if (data == null || data.getTeam() == null || data.getTeam() == team.getColor()) continue;
                if (data.hasMagicMilk(matchTick)) continue;

                if (player.squaredDistanceTo(team.getBedFootPos().toCenterPos()) <= TRAP_TRIGGER_RADIUS_SQ) {
                    TeamState.TrapType trap = team.getActiveTraps().pollFirst();
                    if (trap != null) {
                        triggerTrap(world, team, player, trap);
                        team.setTrapCooldownUntilTick(matchTick + 60); // 3s cooldown
                    }
                    break;
                }
            }
        }
    }

    private void triggerTrap(ServerWorld world, TeamState team, ServerPlayerEntity intruder, TeamState.TrapType trap) {
        switch (trap) {
            case BLINDNESS_SLOWNESS -> {
                intruder.addStatusEffect(new StatusEffectInstance(StatusEffects.BLINDNESS, 8 * 20, 0));
                intruder.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 8 * 20, 0));
            }
            case MINER_FATIGUE -> {
                intruder.addStatusEffect(new StatusEffectInstance(StatusEffects.MINING_FATIGUE, 10 * 20, 0));
            }
            case ALARM -> {
                intruder.removeStatusEffect(StatusEffects.INVISIBILITY);
                intruder.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, 8 * 20, 0));
            }
        }

        intruder.sendMessage(Text.literal("Bir rakip tuzağını tetikledin: " + trap.getDisplayName() + "!")
                .formatted(Formatting.RED), true);

        for (UUID memberId : team.getMembers()) {
            ServerPlayerEntity defender = world.getServer().getPlayerManager().getPlayer(memberId);
            if (defender != null) {
                defender.sendMessage(Text.literal("UYARI! " + trap.getDisplayName() + " tetiklendi!")
                        .formatted(Formatting.RED, Formatting.BOLD), false);
                world.playSound(null, defender.getBlockPos(), SoundEvents.ENTITY_ENDERMAN_TELEPORT,
                        SoundCategory.PLAYERS, 1.0F, 0.6F);
            }
        }
    }
}
