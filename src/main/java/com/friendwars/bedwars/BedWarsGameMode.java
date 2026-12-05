package com.friendwars.bedwars;

import com.friendwars.game.GameMode;
import com.friendwars.game.MatchManager;
import com.friendwars.game.PlayerMatchData;
import com.friendwars.game.TeamColor;
import com.friendwars.game.TeamState;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;

import java.util.Optional;

public class BedWarsGameMode implements GameMode {
    private final ResourceGenerator resourceGenerator = new ResourceGenerator();
    private final TrapManager trapManager = new TrapManager();

    @Override
    public String getId() {
        return "bedwars";
    }

    @Override
    public String getDisplayName() {
        return "BedWars";
    }

    public ResourceGenerator getResourceGenerator() {
        return resourceGenerator;
    }

    @Override
    public void onMatchStart(MatchManager manager, ServerWorld arenaWorld) {
        resourceGenerator.reset();
    }

    @Override
    public void onTick(MatchManager manager, ServerWorld arenaWorld, long matchTick) {
        resourceGenerator.tick(arenaWorld, manager.getConfig(), manager.getCurrentLayout(), manager.getTeams(), matchTick);
        trapManager.tick(manager, arenaWorld, matchTick);
    }

    @Override
    public boolean onBlockBreak(MatchManager manager, ServerWorld arenaWorld, ServerPlayerEntity player, BlockPos pos) {
        PlayerMatchData playerData = manager.getPlayerData(player.getUuid());
        TeamColor breakerTeam = playerData != null ? playerData.getTeam() : null;

        // Check if this block is a team's bed
        for (TeamState team : manager.getTeams().values()) {
            if (team.isBedAlive() && team.isBedPos(pos)) {
                if (team.getColor() == breakerTeam) {
                    player.sendMessage(Text.literal("Kendi yatağını kıramazsın!").formatted(Formatting.RED), true);
                    return false;
                }
                // Break enemy bed cleanly without dropping a bed item
                team.setBedAlive(false);
                if (team.getBedHeadPos() != null) {
                    arenaWorld.setBlockState(team.getBedHeadPos(), Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS);
                }
                if (team.getBedFootPos() != null) {
                    arenaWorld.setBlockState(team.getBedFootPos(), Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS);
                }
                if (playerData != null) {
                    playerData.addBedBroken();
                }

                Text announcement = Text.literal("YATAK KIRILDI! ")
                        .formatted(Formatting.RED, Formatting.BOLD)
                        .append(Text.literal(team.getColor().getDisplayName() + " Takımının yatağı ")
                                .formatted(team.getColor().getFormatting()))
                        .append(Text.literal(player.getName().getString() + " tarafından yok edildi!")
                                .formatted(Formatting.GRAY));
                manager.broadcast(arenaWorld.getServer(), announcement);

                for (ServerPlayerEntity p : arenaWorld.getPlayers()) {
                    arenaWorld.playSound(null, p.getBlockPos(), SoundEvents.ENTITY_ENDER_DRAGON_GROWL,
                            SoundCategory.PLAYERS, 0.8F, 1.0F);
                }
                manager.syncStateToAll(arenaWorld.getServer());
                return false; // We already cleared both halves cleanly
            }
        }

        // Only player-placed blocks may be broken
        if (manager.getPlacedBlockTracker().isPlayerPlaced(pos)) {
            manager.getPlacedBlockTracker().unmark(pos);
            return true;
        }

        player.sendMessage(Text.literal("Sadece oyuncuların koyduğu blokları kırabilirsin!").formatted(Formatting.RED), true);
        return false;
    }

    @Override
    public void onPlayerDeath(MatchManager manager, ServerWorld arenaWorld, ServerPlayerEntity victim, ServerPlayerEntity killer) {
        PlayerMatchData victimData = manager.getPlayerData(victim.getUuid());
        if (victimData == null || victimData.getTeam() == null) return;

        TeamState victimTeam = manager.getTeams().get(victimData.getTeam());
        if (victimTeam == null) return;

        victimData.addDeath();
        victimData.downgradeToolsOnDeath();

        boolean finalKill = !victimTeam.isBedAlive();
        if (killer != null && !killer.getUuid().equals(victim.getUuid())) {
            PlayerMatchData killerData = manager.getPlayerData(killer.getUuid());
            if (killerData != null) {
                if (finalKill) {
                    killerData.addFinalKill();
                } else {
                    killerData.addKill();
                }
                if (manager.getConfig().getSpecialMode() == com.friendwars.game.SpecialGameMode.VAMPIRIC) {
                    killerData.addVampiricHeart();
                    manager.applyPlayerAttributes(killer, killerData);
                    killer.setHealth(killer.getMaxHealth());
                    killer.addStatusEffect(new net.minecraft.entity.effect.StatusEffectInstance(
                            net.minecraft.entity.effect.StatusEffects.SPEED, 6 * 20, 1));
                    killer.addStatusEffect(new net.minecraft.entity.effect.StatusEffectInstance(
                            net.minecraft.entity.effect.StatusEffects.STRENGTH, 6 * 20, 0));
                    killer.sendMessage(Text.literal("Vampir Gücü! +1 Kalıcı Kalp ve Tam Can!").formatted(Formatting.DARK_RED, Formatting.BOLD), true);
                }
            }
        }

        String killerPart = killer != null ? killer.getName().getString() + " tarafından öldürüldü" : "boşluğa düştü";
        Text msg = Text.literal(victim.getName().getString())
                .formatted(victimTeam.getColor().getFormatting())
                .append(Text.literal(" " + killerPart + ".").formatted(Formatting.GRAY));
        if (finalKill) {
            msg = msg.copy().append(Text.literal(" FİNAL ÖLDÜRME!").formatted(Formatting.AQUA, Formatting.BOLD));
        }
        manager.broadcast(arenaWorld.getServer(), msg);

        if (finalKill) {
            victimData.setEliminated(true);
            victimTeam.getAliveMembers().remove(victim.getUuid());
            if (victimTeam.getAliveMembers().isEmpty()) {
                victimTeam.setEliminated(true);
                manager.broadcast(arenaWorld.getServer(),
                        Text.literal("TAKIM ELENDİ! ").formatted(Formatting.DARK_RED, Formatting.BOLD)
                                .append(Text.literal(victimTeam.getColor().getDisplayName() + " Takımı elendi!")
                                        .formatted(victimTeam.getColor().getFormatting())));
            }
            manager.putIntoSpectator(victim, arenaWorld);
        } else {
            victimData.setRespawnTicksRemaining(manager.getConfig().getRespawnDelaySeconds() * 20);
            manager.putIntoSpectator(victim, arenaWorld);
            victim.sendMessage(Text.literal(manager.getConfig().getRespawnDelaySeconds() + " saniye içinde yeniden doğacaksın...")
                    .formatted(Formatting.YELLOW), true);
        }
    }

    @Override
    public Optional<TeamColor> checkWinner(MatchManager manager) {
        TeamColor survivor = null;
        int aliveTeams = 0;
        for (TeamState team : manager.getTeams().values()) {
            if (!team.isEliminated() && !team.getAliveMembers().isEmpty()) {
                aliveTeams++;
                survivor = team.getColor();
            }
        }
        if (aliveTeams == 1 && survivor != null && manager.getInitialActiveTeamCount() >= 2) {
            return Optional.of(survivor);
        }
        return Optional.empty();
    }

    @Override
    public void onMatchEnd(MatchManager manager, ServerWorld arenaWorld) {
        resourceGenerator.reset();
    }
}
