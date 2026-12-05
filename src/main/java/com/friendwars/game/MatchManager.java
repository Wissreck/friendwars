package com.friendwars.game;

import com.friendwars.bedwars.BedWarsGameMode;
import com.friendwars.bedwars.ResourceGenerator;
import com.friendwars.bedwars.ShopCatalog;
import com.friendwars.bedwars.ShopNpcManager;
import com.friendwars.dimension.ArenaCleaner;
import com.friendwars.dimension.ArenaDimension;
import com.friendwars.item.BedWarsItems;
import com.friendwars.map.MapLayout;
import com.friendwars.map.MapTheme;
import com.friendwars.map.ProceduralMapGenerator;
import com.friendwars.network.FriendWarsNetworking;
import com.friendwars.network.OpenScreenPayload;
import com.friendwars.network.SyncMatchStatePayload;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.StainedGlassBlock;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.DyedColorComponent;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.TntEntity;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.SilverfishEntity;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.entity.projectile.SmallFireballEntity;
import net.minecraft.entity.projectile.thrown.EggEntity;
import net.minecraft.entity.projectile.thrown.SnowballEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.SwordItem;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.GameMode;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.UUID;

public class MatchManager {
    private static final MatchManager INSTANCE = new MatchManager();

    private final Map<String, com.friendwars.game.GameMode> registeredModes = new LinkedHashMap<>();
    private final BedWarsGameMode bedWarsMode = new BedWarsGameMode();
    private com.friendwars.game.GameMode activeMode = bedWarsMode;

    private final MatchConfig config = new MatchConfig();
    private final ArenaCleaner cleaner = new ArenaCleaner();
    private final ProceduralMapGenerator mapGenerator = new ProceduralMapGenerator(cleaner);
    private final PlacedBlockTracker placedBlockTracker = new PlacedBlockTracker();
    private final ShopNpcManager shopNpcManager = new ShopNpcManager();

    private final Map<TeamColor, TeamState> teams = new EnumMap<>(TeamColor.class);
    private final Map<UUID, PlayerMatchData> players = new HashMap<>();

    // Special BedWars entity trackers
    private final List<TrackedFireball> trackedFireballs = new ArrayList<>();
    private final List<TrackedBridgeEgg> trackedBridgeEggs = new ArrayList<>();
    private final List<TrackedBedbug> trackedBedbugs = new ArrayList<>();
    private final List<TrackedTnt> trackedTnts = new ArrayList<>();
    private final List<TrackedTeamMob> trackedMobs = new ArrayList<>();

    private GameState state = GameState.IDLE;
    private MapTheme activeTheme = MapTheme.MEDIEVAL;
    private MapLayout currentLayout;
    private long matchTick = 0;
    private int endingTicksRemaining = 0;
    private int initialActiveTeamCount = 0;
    private boolean bedsAutoDestroyed = false;
    private final Random random = new Random();

    private static class TrackedFireball {
        final SmallFireballEntity entity;
        final UUID ownerId;
        Vec3d lastPos;
        int age = 0;

        TrackedFireball(SmallFireballEntity entity, UUID ownerId) {
            this.entity = entity;
            this.ownerId = ownerId;
            this.lastPos = entity.getPos();
        }
    }

    private static class TrackedBridgeEgg {
        final EggEntity entity;
        final UUID ownerId;
        final TeamColor color;
        int ticks = 0;
        int blocksPlaced = 0;

        TrackedBridgeEgg(EggEntity entity, UUID ownerId, TeamColor color) {
            this.entity = entity;
            this.ownerId = ownerId;
            this.color = color;
        }
    }

    private static class TrackedBedbug {
        final SnowballEntity entity;
        final UUID ownerId;
        final TeamColor color;
        Vec3d lastPos;

        TrackedBedbug(SnowballEntity entity, UUID ownerId, TeamColor color) {
            this.entity = entity;
            this.ownerId = ownerId;
            this.color = color;
            this.lastPos = entity.getPos();
        }
    }

    private static class TrackedTnt {
        final TntEntity entity;
        final UUID ownerId;

        TrackedTnt(TntEntity entity, UUID ownerId) {
            this.entity = entity;
            this.ownerId = ownerId;
        }
    }

    private static class TrackedTeamMob {
        final MobEntity entity;
        final TeamColor teamColor;
        final long expireTick;

        TrackedTeamMob(MobEntity entity, TeamColor teamColor, long expireTick) {
            this.entity = entity;
            this.teamColor = teamColor;
            this.expireTick = expireTick;
        }
    }

    private MatchManager() {
        registeredModes.put(bedWarsMode.getId(), bedWarsMode);
    }

    public static MatchManager getInstance() {
        return INSTANCE;
    }

    public GameState getState() {
        return state;
    }

    public MatchConfig getConfig() {
        return config;
    }

    public MapLayout getCurrentLayout() {
        return currentLayout;
    }

    public Map<TeamColor, TeamState> getTeams() {
        return teams;
    }

    public PlacedBlockTracker getPlacedBlockTracker() {
        return placedBlockTracker;
    }

    public ShopNpcManager getShopNpcManager() {
        return shopNpcManager;
    }

    public PlayerMatchData getPlayerData(UUID playerId) {
        return players.get(playerId);
    }

    public TeamColor getPlayerTeam(UUID playerId) {
        PlayerMatchData data = players.get(playerId);
        return data != null ? data.getTeam() : null;
    }

    public int getInitialActiveTeamCount() {
        return initialActiveTeamCount;
    }

    public Map<String, com.friendwars.game.GameMode> getRegisteredModes() {
        return registeredModes;
    }

    public void joinLobby(ServerPlayerEntity player) {
        MinecraftServer server = player.getServer();
        if (server == null) return;
        ServerWorld arenaWorld = ArenaDimension.getArenaWorld(server);
        if (arenaWorld == null) {
            player.sendMessage(Text.literal("Arena boyutu (friendwars:arena) bulunamadı!").formatted(Formatting.RED), false);
            return;
        }

        if (state == GameState.ACTIVE || state == GameState.STARTING) {
            player.sendMessage(Text.literal("Şu anda aktif bir maç var! İzleyici olarak katılıyorsun.").formatted(Formatting.YELLOW), false);
            saveReturnLocationIfNeeded(player);
            putIntoSpectator(player, arenaWorld);
            syncStateToPlayer(player);
            return;
        }

        if (state == GameState.IDLE) {
            state = GameState.LOBBY;
            cleaner.clearAll(arenaWorld, placedBlockTracker.getAllPlaced());
            placedBlockTracker.clear();
            mapGenerator.buildLobbyPlatform(arenaWorld, config.getSelectedTheme());
        }

        saveReturnLocationIfNeeded(player);
        teleportTo(player, arenaWorld, 0.5, ArenaDimension.LOBBY_Y + 1.0, 0.5);
        player.changeGameMode(GameMode.ADVENTURE);
        resetPlayerAttributes(player);
        resetPlayerVitals(player);
        giveLobbyItems(player);

        broadcast(server, Text.literal(player.getName().getString() + " FriendWars lobisine katıldı!")
                .formatted(Formatting.GREEN));
        syncStateToAll(server);
    }

    private void saveReturnLocationIfNeeded(ServerPlayerEntity player) {
        PlayerMatchData data = players.computeIfAbsent(player.getUuid(), PlayerMatchData::new);
        if (data.getReturnDimension() == null && !player.getWorld().getRegistryKey().equals(ArenaDimension.ARENA_WORLD_KEY)) {
            data.setReturnDimension(player.getWorld().getRegistryKey());
            data.setReturnPos(player.getPos());
        }
    }

    private void giveLobbyItems(ServerPlayerEntity player) {
        player.getInventory().clear();
        ItemStack configItem = new ItemStack(BedWarsItems.LOBBY_CONFIG);
        configItem.set(DataComponentTypes.CUSTOM_NAME,
                Text.literal("Maç Ayarları, 16 Harita & 12 Özel Mod").formatted(Formatting.GOLD, Formatting.BOLD));
        player.getInventory().setStack(0, configItem);

        ItemStack teamItem = new ItemStack(BedWarsItems.TEAM_SELECTOR);
        teamItem.set(DataComponentTypes.CUSTOM_NAME,
                Text.literal("Takım Seç (Sağ Tık)").formatted(Formatting.AQUA, Formatting.BOLD));
        player.getInventory().setStack(4, teamItem);
    }

    public void assignPlayerTeam(ServerPlayerEntity player, TeamColor color) {
        if (state == GameState.ACTIVE) {
            player.sendMessage(Text.literal("Maç başladıktan sonra takım değiştiremezsin!").formatted(Formatting.RED), true);
            return;
        }
        PlayerMatchData data = players.computeIfAbsent(player.getUuid(), PlayerMatchData::new);
        data.setTeam(color);
        player.sendMessage(Text.literal("Seçilen takım: ")
                .formatted(Formatting.GRAY)
                .append(Text.literal(color.getDisplayName()).formatted(color.getFormatting(), Formatting.BOLD)), true);
        if (player.getServer() != null) {
            syncStateToAll(player.getServer());
        }
    }

    public void applyConfigUpdate(ServerPlayerEntity sender, MatchConfig updated) {
        if (state == GameState.ACTIVE) {
            sender.sendMessage(Text.literal("Aktif maç sırasında ayarlar değiştirilemez.").formatted(Formatting.RED), false);
            return;
        }
        config.setGameModeId(updated.getGameModeId());
        config.setSpecialMode(updated.getSpecialMode());
        config.setSelectedTheme(updated.getSelectedTheme());
        config.setRandomMap(updated.isRandomMap());
        config.setTeamMode(updated.getTeamMode());
        config.setIslandStyle(updated.getIslandStyle());
        config.setGlobalGeneratorMultiplier(updated.getGlobalGeneratorMultiplier());
        config.setShopPriceMultiplier(updated.getShopPriceMultiplier());
        config.setRespawnDelaySeconds(updated.getRespawnDelaySeconds());
        config.setBedAutoDestroyMinutes(updated.getBedAutoDestroyMinutes());
        config.setMaxHealth(updated.getMaxHealth());
        config.setGravityMultiplier(updated.getGravityMultiplier());
        config.setSpeedMultiplier(updated.getSpeedMultiplier());
        config.setKnockbackMultiplier(updated.getKnockbackMultiplier());
        config.setFallDamageEnabled(updated.isFallDamageEnabled());
        config.setKeepInventoryOnDeath(updated.isKeepInventoryOnDeath());
        config.setAutoBedDefense(updated.isAutoBedDefense());
        config.setAllowSoloPractice(updated.isAllowSoloPractice());
        config.setStartingWoolCount(updated.getStartingWoolCount());
        config.setStartingIronCount(updated.getStartingIronCount());
        config.setStartingGoldCount(updated.getStartingGoldCount());
        for (TeamColor color : TeamColor.values()) {
            config.getTeamModifiers().put(color, updated.getTeamModifier(color).copy());
        }

        MinecraftServer server = sender.getServer();
        if (server != null) {
            broadcast(server, Text.literal(sender.getName().getString() + " ayarları güncelledi — ")
                    .formatted(Formatting.YELLOW)
                    .append(Text.literal(config.getSpecialMode().getDisplayName()).formatted(Formatting.LIGHT_PURPLE, Formatting.BOLD))
                    .append(Text.literal(" | Harita: ").formatted(Formatting.GRAY))
                    .append(Text.literal(config.isRandomMap() ? "Rastgele" : config.getSelectedTheme().getDisplayName())
                            .formatted(Formatting.GOLD, Formatting.BOLD))
                    .append(Text.literal(" | Ada: " + config.resolveIslandStyle().getDisplayName()).formatted(Formatting.AQUA)));
            syncStateToAll(server);
        }
    }

    public boolean startMatch(MinecraftServer server, ServerPlayerEntity initiator) {
        if (state == GameState.ACTIVE) {
            if (initiator != null) {
                initiator.sendMessage(Text.literal("Zaten aktif bir maç var! Önce /bw stop kullan.").formatted(Formatting.RED), false);
            }
            return false;
        }

        ServerWorld arenaWorld = ArenaDimension.getArenaWorld(server);
        if (arenaWorld == null) return false;

        List<ServerPlayerEntity> participants = new ArrayList<>();
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            if (players.containsKey(p.getUuid()) || p.getWorld() == arenaWorld) {
                participants.add(p);
            }
        }
        if (participants.isEmpty()) {
            participants.addAll(server.getPlayerManager().getPlayerList());
            for (ServerPlayerEntity p : participants) {
                saveReturnLocationIfNeeded(p);
            }
        }
        if (participants.isEmpty()) {
            return false;
        }
        if (participants.size() < 2 && !config.isAllowSoloPractice()) {
            if (initiator != null) {
                initiator.sendMessage(Text.literal("En az 2 oyuncu gerekli! (Tek kişi test için Ayarlar'dan Tek Kişi Pratik açabilirsin.)")
                        .formatted(Formatting.RED), false);
            }
            return false;
        }

        state = GameState.STARTING;
        bedsAutoDestroyed = false;
        activeMode = registeredModes.getOrDefault(config.getGameModeId(), bedWarsMode);

        MapTheme[] allThemes = MapTheme.values();
        activeTheme = config.isRandomMap()
                ? allThemes[random.nextInt(allThemes.length)]
                : config.getSelectedTheme();

        teams.clear();
        placedBlockTracker.clear();
        trackedFireballs.clear();
        trackedBridgeEggs.clear();
        trackedBedbugs.clear();
        trackedTnts.clear();
        trackedMobs.clear();
        cleaner.clearAll(arenaWorld, List.of());

        assignUnassignedPlayers(participants);

        List<TeamColor> occupiedTeams = new ArrayList<>();
        for (ServerPlayerEntity p : participants) {
            TeamColor tc = players.get(p.getUuid()).getTeam();
            if (tc != null && !occupiedTeams.contains(tc)) {
                occupiedTeams.add(tc);
            }
        }

        int islandCount = config.getTeamMode().resolveIslandCount(occupiedTeams.size());
        IslandStyle resolvedStyle = config.resolveIslandStyle();
        currentLayout = MapLayout.create(occupiedTeams, islandCount, resolvedStyle);

        mapGenerator.generateArena(arenaWorld, activeTheme, currentLayout);
        shopNpcManager.spawnAll(arenaWorld, currentLayout);

        SpecialGameMode special = config.getSpecialMode();

        initialActiveTeamCount = 0;
        for (MapLayout.TeamIslandLayout island : currentLayout.getTeamIslands()) {
            TeamState ts = new TeamState(island.color());
            ts.setIslandCenter(island.center());
            ts.setSpawnPos(island.spawnPos());
            ts.setBedFootPos(island.bedFootPos());
            ts.setBedHeadPos(island.bedHeadPos());
            ts.setForgePos(island.forgePos());
            ts.setItemShopPos(island.itemShopPos());
            ts.setUpgradeShopPos(island.upgradeShopPos());
            ts.applyModifier(config.getTeamModifier(island.color()), config.getGlobalGeneratorMultiplier());

            // Mode-level team bonuses
            if (special == SpecialGameMode.TANK_WARS && ts.getProtectionLevel() < 2) {
                ts.setProtectionLevel(2);
            }
            if (special == SpecialGameMode.ULTIMATE_CHAOS || special == SpecialGameMode.MID_EMERALD_FRENZY) {
                ts.setEmeraldForgeEnabled(true);
            }
            teams.put(island.color(), ts);
        }

        for (ServerPlayerEntity p : participants) {
            PlayerMatchData data = players.get(p.getUuid());
            TeamColor tc = data.getTeam();
            TeamState ts = teams.get(tc);
            if (ts == null) {
                ts = teams.values().iterator().next();
                data.setTeam(ts.getColor());
            }
            resetPlayerMatchStats(data, config.getTeamModifier(ts.getColor()), special);
            ts.getMembers().add(p.getUuid());
            ts.getAliveMembers().add(p.getUuid());
        }

        // Empty teams are eliminated; NO_BEDS destroys all beds; autoBedDefense wraps active beds
        for (MapLayout.TeamIslandLayout island : currentLayout.getTeamIslands()) {
            TeamState ts = teams.get(island.color());
            if (ts.getMembers().isEmpty()) {
                ts.setBedAlive(false);
                ts.setEliminated(true);
                clearBedBlocks(arenaWorld, ts);
            } else {
                initialActiveTeamCount++;
                if (special == SpecialGameMode.NO_BEDS) {
                    ts.setBedAlive(false);
                    clearBedBlocks(arenaWorld, ts);
                } else if (config.isAutoBedDefense() || special == SpecialGameMode.RUSH) {
                    mapGenerator.buildAutoBedDefense(arenaWorld, island, placedBlockTracker);
                }
            }
        }

        for (ServerPlayerEntity p : participants) {
            PlayerMatchData data = players.get(p.getUuid());
            TeamState ts = teams.get(data.getTeam());
            spawnPlayerAtIsland(p, arenaWorld, ts, data, true);
        }

        matchTick = 0;
        state = GameState.ACTIVE;
        activeMode.onMatchStart(this, arenaWorld);

        broadcast(server, Text.literal("====================================").formatted(Formatting.GOLD));
        broadcast(server, Text.literal("  FRIENDWARS — " + special.getDisplayName().toUpperCase())
                .formatted(Formatting.YELLOW, Formatting.BOLD));
        broadcast(server, Text.literal("  Harita: " + activeTheme.getDisplayName()
                + " | Ada: " + resolvedStyle.getDisplayName()).formatted(Formatting.AQUA));
        if (special != SpecialGameMode.CLASSIC) {
            broadcast(server, Text.literal("  Mod Özelliği: " + special.getDescription()).formatted(Formatting.LIGHT_PURPLE));
        }
        if (participants.size() == 1) {
            broadcast(server, Text.literal("  Tek Kişilik Pratik Modu aktif! Bitirmek için /bw stop kullanabilirsin.")
                    .formatted(Formatting.GREEN));
        }
        announceCustomModifiers(server);
        broadcast(server, Text.literal("====================================").formatted(Formatting.GOLD));

        syncStateToAll(server);
        return true;
    }

    private void clearBedBlocks(ServerWorld arenaWorld, TeamState ts) {
        if (ts.getBedHeadPos() != null) {
            arenaWorld.setBlockState(ts.getBedHeadPos(), Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS);
        }
        if (ts.getBedFootPos() != null) {
            arenaWorld.setBlockState(ts.getBedFootPos(), Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS);
        }
    }

    private void announceCustomModifiers(MinecraftServer server) {
        if (Math.abs(config.getGlobalGeneratorMultiplier() - 1.0f) > 0.01f
                || Math.abs(config.getGravityMultiplier() - 1.0f) > 0.01f
                || config.getMaxHealth() != 20) {
            broadcast(server, Text.literal(String.format("  Kurallar: %.1fx Hız | %.2fx Yerçekimi | %d HP | Mağaza %.2fx",
                    config.getGlobalGeneratorMultiplier(),
                    config.getGravityMultiplier(),
                    config.getMaxHealth(),
                    config.getShopPriceMultiplier())).formatted(Formatting.GRAY));
        }
        for (TeamState ts : teams.values()) {
            if (ts.isEliminated()) continue;
            TeamModifier mod = config.getTeamModifier(ts.getColor());
            if (mod.hasAnyCustomModifier()) {
                StringBuilder sb = new StringBuilder("  ").append(ts.getColor().getDisplayName()).append(" Özel: ");
                if (Math.abs(mod.getResourceMultiplier() - 1.0f) > 0.01f) {
                    sb.append(String.format("%.1fx Kaynak ", mod.getResourceMultiplier()));
                }
                if (mod.isForgeSpawnsEmerald()) sb.append("[Fırın Zümrütü] ");
                if (mod.getBonusHearts() > 0) sb.append("[+").append(mod.getBonusHearts()).append(" Kalp] ");
                if (mod.getStartingSharpness() > 0) sb.append("[Keskinlik ").append(mod.getStartingSharpness()).append("] ");
                if (mod.getStartingProtection() > 0) sb.append("[Koruma ").append(mod.getStartingProtection()).append("] ");
                if (mod.getStartingHaste() > 0) sb.append("[Acele ").append(mod.getStartingHaste()).append("] ");
                if (mod.isStartWithIronArmor()) sb.append("[Demir Zırh] ");
                if (mod.isStartWithTools()) sb.append("[Aletler] ");
                if (mod.isStartWithFireball()) sb.append("[Ateş Topu] ");
                if (mod.isStartWithBridgeEgg()) sb.append("[Köprü Yum.] ");
                broadcast(server, Text.literal(sb.toString()).formatted(ts.getColor().getFormatting()));
            }
        }
    }

    private void assignUnassignedPlayers(List<ServerPlayerEntity> participants) {
        int maxPerTeam = config.getTeamMode().getMaxPlayersPerTeam();
        Map<TeamColor, Integer> counts = new EnumMap<>(TeamColor.class);
        for (TeamColor c : TeamColor.values()) counts.put(c, 0);

        for (ServerPlayerEntity p : participants) {
            PlayerMatchData data = players.computeIfAbsent(p.getUuid(), PlayerMatchData::new);
            if (data.getTeam() != null) {
                counts.put(data.getTeam(), counts.get(data.getTeam()) + 1);
            }
        }

        int desiredTeams = Math.max(2, (int) Math.ceil((double) participants.size() / Math.max(1, maxPerTeam)));
        int teamPoolSize = Math.min(8, Math.max(2, desiredTeams <= 2 ? 2 : (desiredTeams <= 4 ? 4 : 8)));

        for (ServerPlayerEntity p : participants) {
            PlayerMatchData data = players.get(p.getUuid());
            if (data.getTeam() != null) continue;

            TeamColor best = TeamColor.RED;
            int minCount = Integer.MAX_VALUE;
            for (int i = 0; i < teamPoolSize; i++) {
                TeamColor candidate = TeamColor.values()[i];
                int c = counts.get(candidate);
                if (c < minCount) {
                    minCount = c;
                    best = candidate;
                }
            }
            data.setTeam(best);
            counts.put(best, counts.get(best) + 1);
        }
    }

    private void resetPlayerMatchStats(PlayerMatchData data, TeamModifier modifier, SpecialGameMode special) {
        boolean ironStart = modifier.isStartWithIronArmor()
                || special == SpecialGameMode.TANK_WARS
                || special == SpecialGameMode.NO_BEDS;
        boolean toolsStart = modifier.isStartWithTools() || special == SpecialGameMode.RUSH;

        data.setArmorTier(ironStart ? PlayerMatchData.ArmorTier.IRON : PlayerMatchData.ArmorTier.LEATHER);
        data.setPickaxeTier(toolsStart ? 1 : 0);
        data.setAxeTier(toolsStart ? 1 : 0);
        data.setHasShears(toolsStart);
        data.setRespawnTicksRemaining(0);
        data.setMagicMilkUntilTick(0);
        data.setVampiricBonusHp(0);
        data.setEliminated(false);
    }

    public void applyPlayerAttributes(ServerPlayerEntity player, PlayerMatchData data) {
        TeamModifier mod = (data != null && data.getTeam() != null)
                ? config.getTeamModifier(data.getTeam())
                : new TeamModifier();
        int vampHp = data != null ? data.getVampiricBonusHp() : 0;
        double targetMaxHp = Math.max(2.0, config.getMaxHealth() + (mod.getBonusHearts() * 2.0) + vampHp);

        EntityAttributeInstance maxHpAttr = player.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH);
        if (maxHpAttr != null) {
            maxHpAttr.setBaseValue(targetMaxHp);
        }

        EntityAttributeInstance gravityAttr = player.getAttributeInstance(EntityAttributes.GENERIC_GRAVITY);
        if (gravityAttr != null) {
            gravityAttr.setBaseValue(0.08 * config.getGravityMultiplier());
        }

        EntityAttributeInstance speedAttr = player.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED);
        if (speedAttr != null) {
            speedAttr.setBaseValue(0.1 * config.getSpeedMultiplier());
        }

        EntityAttributeInstance fallDmgAttr = player.getAttributeInstance(EntityAttributes.GENERIC_FALL_DAMAGE_MULTIPLIER);
        if (fallDmgAttr != null) {
            boolean noFall = !config.isFallDamageEnabled()
                    || config.getSpecialMode() == SpecialGameMode.LOW_GRAVITY
                    || config.getSpecialMode() == SpecialGameMode.FIREBALL_MADNESS;
            fallDmgAttr.setBaseValue(noFall ? 0.0 : 1.0);
        }

        EntityAttributeInstance safeFallAttr = player.getAttributeInstance(EntityAttributes.GENERIC_SAFE_FALL_DISTANCE);
        if (safeFallAttr != null) {
            safeFallAttr.setBaseValue(config.getGravityMultiplier() < 0.7f ? 12.0 : 3.0);
        }
    }

    private void resetPlayerAttributes(ServerPlayerEntity player) {
        EntityAttributeInstance maxHpAttr = player.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH);
        if (maxHpAttr != null) maxHpAttr.setBaseValue(20.0);

        EntityAttributeInstance gravityAttr = player.getAttributeInstance(EntityAttributes.GENERIC_GRAVITY);
        if (gravityAttr != null) gravityAttr.setBaseValue(0.08);

        EntityAttributeInstance speedAttr = player.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED);
        if (speedAttr != null) speedAttr.setBaseValue(0.1);

        EntityAttributeInstance fallDmgAttr = player.getAttributeInstance(EntityAttributes.GENERIC_FALL_DAMAGE_MULTIPLIER);
        if (fallDmgAttr != null) fallDmgAttr.setBaseValue(1.0);

        EntityAttributeInstance safeFallAttr = player.getAttributeInstance(EntityAttributes.GENERIC_SAFE_FALL_DISTANCE);
        if (safeFallAttr != null) safeFallAttr.setBaseValue(3.0);
    }

    private void spawnPlayerAtIsland(ServerPlayerEntity player, ServerWorld arenaWorld, TeamState team,
                                     PlayerMatchData data, boolean clearExistingInventory) {
        BlockPos sp = team.getSpawnPos();
        teleportTo(player, arenaWorld, sp.getX() + 0.5, sp.getY() + 0.1, sp.getZ() + 0.5);
        player.changeGameMode(GameMode.SURVIVAL);
        applyPlayerAttributes(player, data);
        resetPlayerVitals(player);

        if (clearExistingInventory) {
            player.getInventory().clear();
        }

        // Ensure player has at least a starter sword
        if (!hasSword(player)) {
            ItemStack sword = new ItemStack(Items.WOODEN_SWORD);
            applySwordEnchants(sword, team, arenaWorld.getRegistryManager());
            player.getInventory().setStack(0, sword);
        }

        // Persistent tools
        if (data.getPickaxeTier() > 0 && !hasItemType(player, true)) {
            player.getInventory().insertStack(ShopCatalog.createPickaxeForTier(data.getPickaxeTier(), arenaWorld.getRegistryManager()));
        }
        if (data.getAxeTier() > 0 && !hasItemType(player, false)) {
            player.getInventory().insertStack(ShopCatalog.createAxeForTier(data.getAxeTier(), arenaWorld.getRegistryManager()));
        }
        if (data.hasShears() && !player.getInventory().contains(new ItemStack(Items.SHEARS))) {
            player.getInventory().insertStack(new ItemStack(Items.SHEARS));
        }

        // Knockback Arena starter Knockback II Stick
        if (config.getSpecialMode() == SpecialGameMode.KNOCKBACK_ARENA) {
            ItemStack kbStick = new ItemStack(Items.STICK);
            var enchLookup = arenaWorld.getRegistryManager().getWrapperOrThrow(RegistryKeys.ENCHANTMENT);
            kbStick.addEnchantment(enchLookup.getOrThrow(Enchantments.KNOCKBACK), 2);
            kbStick.set(DataComponentTypes.CUSTOM_NAME, Text.literal("Sumo Savurma Çubuğu (KB II)").formatted(Formatting.GREEN, Formatting.BOLD));
            player.getInventory().insertStack(kbStick);
        }

        // Configurable starting resources
        if (config.getStartingWoolCount() > 0) {
            player.getInventory().insertStack(new ItemStack(team.getColor().getWool(), config.getStartingWoolCount()));
        }
        if (config.getStartingIronCount() > 0) {
            player.getInventory().insertStack(new ItemStack(Items.IRON_INGOT, config.getStartingIronCount()));
        }
        if (config.getStartingGoldCount() > 0) {
            player.getInventory().insertStack(new ItemStack(Items.GOLD_INGOT, config.getStartingGoldCount()));
        }

        // Per-team starter utility items
        TeamModifier mod = config.getTeamModifier(team.getColor());
        if (mod.isStartWithFireball() || config.getSpecialMode() == SpecialGameMode.FIREBALL_MADNESS) {
            player.getInventory().insertStack(new ItemStack(BedWarsItems.FIREBALL, 1));
        }
        if (mod.isStartWithBridgeEgg()) {
            player.getInventory().insertStack(new ItemStack(BedWarsItems.BRIDGE_EGG, 1));
        }

        equipTeamArmor(player, team, data);
    }

    private boolean hasSword(ServerPlayerEntity player) {
        for (int i = 0; i < player.getInventory().size(); i++) {
            if (player.getInventory().getStack(i).getItem() instanceof SwordItem) return true;
        }
        return false;
    }

    private boolean hasItemType(ServerPlayerEntity player, boolean pickaxe) {
        for (int i = 0; i < player.getInventory().size(); i++) {
            Item item = player.getInventory().getStack(i).getItem();
            if (pickaxe && (item == Items.WOODEN_PICKAXE || item == Items.IRON_PICKAXE
                    || item == Items.GOLDEN_PICKAXE || item == Items.DIAMOND_PICKAXE)) return true;
            if (!pickaxe && (item == Items.WOODEN_AXE || item == Items.STONE_AXE
                    || item == Items.IRON_AXE || item == Items.DIAMOND_AXE)) return true;
        }
        return false;
    }

    private void equipTeamArmor(ServerPlayerEntity player, TeamState team, PlayerMatchData data) {
        var registries = player.getWorld().getRegistryManager();
        ItemStack helmet = dyedLeather(Items.LEATHER_HELMET, team.getColor().getArmorColor());
        ItemStack chest = dyedLeather(Items.LEATHER_CHESTPLATE, team.getColor().getArmorColor());

        ItemStack legs;
        ItemStack boots;
        switch (data.getArmorTier()) {
            case CHAINMAIL -> {
                legs = new ItemStack(Items.CHAINMAIL_LEGGINGS);
                boots = new ItemStack(Items.CHAINMAIL_BOOTS);
            }
            case IRON -> {
                legs = new ItemStack(Items.IRON_LEGGINGS);
                boots = new ItemStack(Items.IRON_BOOTS);
            }
            case DIAMOND -> {
                legs = new ItemStack(Items.DIAMOND_LEGGINGS);
                boots = new ItemStack(Items.DIAMOND_BOOTS);
            }
            default -> {
                legs = dyedLeather(Items.LEATHER_LEGGINGS, team.getColor().getArmorColor());
                boots = dyedLeather(Items.LEATHER_BOOTS, team.getColor().getArmorColor());
            }
        }

        applyArmorEnchants(helmet, team, registries);
        applyArmorEnchants(chest, team, registries);
        applyArmorEnchants(legs, team, registries);
        applyArmorEnchants(boots, team, registries);

        player.equipStack(EquipmentSlot.HEAD, helmet);
        player.equipStack(EquipmentSlot.CHEST, chest);
        player.equipStack(EquipmentSlot.LEGS, legs);
        player.equipStack(EquipmentSlot.FEET, boots);
    }

    private ItemStack dyedLeather(Item item, int rgb) {
        ItemStack stack = new ItemStack(item);
        stack.set(DataComponentTypes.DYED_COLOR, new DyedColorComponent(rgb, false));
        return stack;
    }

    private void applySwordEnchants(ItemStack stack, TeamState team, net.minecraft.registry.RegistryWrapper.WrapperLookup registries) {
        if (team.getSharpnessLevel() > 0) {
            var ench = registries.getWrapperOrThrow(RegistryKeys.ENCHANTMENT);
            stack.addEnchantment(ench.getOrThrow(Enchantments.SHARPNESS), team.getSharpnessLevel());
        }
    }

    private void applyArmorEnchants(ItemStack stack, TeamState team, net.minecraft.registry.RegistryWrapper.WrapperLookup registries) {
        if (team.getProtectionLevel() > 0) {
            var ench = registries.getWrapperOrThrow(RegistryKeys.ENCHANTMENT);
            stack.addEnchantment(ench.getOrThrow(Enchantments.PROTECTION), team.getProtectionLevel());
        }
    }

    private void refreshTeamGearEnchants(MinecraftServer server, TeamState team) {
        for (UUID memberId : team.getAliveMembers()) {
            ServerPlayerEntity p = server.getPlayerManager().getPlayer(memberId);
            if (p == null) continue;
            PlayerMatchData data = players.get(memberId);
            if (data != null) {
                equipTeamArmor(p, team, data);
            }
            for (int i = 0; i < p.getInventory().size(); i++) {
                ItemStack s = p.getInventory().getStack(i);
                if (s.getItem() instanceof SwordItem) {
                    applySwordEnchants(s, team, p.getWorld().getRegistryManager());
                }
            }
        }
    }

    public void stopMatch(MinecraftServer server, String reason) {
        ServerWorld arenaWorld = ArenaDimension.getArenaWorld(server);
        if (arenaWorld != null) {
            activeMode.onMatchEnd(this, arenaWorld);
            shopNpcManager.clear(arenaWorld);
            cleaner.clearAll(arenaWorld, placedBlockTracker.getAllPlaced());
        }
        placedBlockTracker.clear();
        trackedFireballs.clear();
        trackedBridgeEggs.clear();
        trackedBedbugs.clear();
        trackedTnts.clear();
        trackedMobs.clear();

        for (PlayerMatchData data : new ArrayList<>(players.values())) {
            ServerPlayerEntity player = server.getPlayerManager().getPlayer(data.getPlayerId());
            if (player != null) {
                ServerWorld target = data.getReturnDimension() != null
                        ? server.getWorld(data.getReturnDimension())
                        : server.getOverworld();
                if (target == null) target = server.getOverworld();
                Vec3d pos = data.getReturnPos() != null ? data.getReturnPos() : Vec3d.ofBottomCenter(target.getSpawnPos());
                player.getInventory().clear();
                resetPlayerAttributes(player);
                resetPlayerVitals(player);
                player.changeGameMode(GameMode.SURVIVAL);
                teleportTo(player, target, pos.x, pos.y, pos.z);
            }
        }

        teams.clear();
        players.clear();
        state = GameState.IDLE;
        matchTick = 0;
        endingTicksRemaining = 0;
        bedsAutoDestroyed = false;

        if (reason != null && !reason.isBlank()) {
            broadcast(server, Text.literal(reason).formatted(Formatting.YELLOW));
        }
        syncStateToAll(server);
    }

    public void tick(MinecraftServer server) {
        if (state == GameState.IDLE) return;
        ServerWorld arenaWorld = ArenaDimension.getArenaWorld(server);
        if (arenaWorld == null) return;

        if (state == GameState.ENDING) {
            endingTicksRemaining--;
            if (endingTicksRemaining <= 0) {
                stopMatch(server, "Maç tamamlandı! Ana dünyaya dönüldü.");
            }
            return;
        }

        if (state == GameState.LOBBY) {
            for (ServerPlayerEntity p : arenaWorld.getPlayers()) {
                p.getHungerManager().setFoodLevel(20);
                if (p.getY() < ArenaDimension.LOBBY_Y - 10) {
                    teleportTo(p, arenaWorld, 0.5, ArenaDimension.LOBBY_Y + 1.0, 0.5);
                }
            }
            if (server.getTicks() % 20 == 0) {
                syncStateToAll(server);
            }
            return;
        }

        if (state != GameState.ACTIVE) return;

        matchTick++;
        activeMode.onTick(this, arenaWorld, matchTick);

        // Timed Bed Auto-Destroy rule
        if (config.getBedAutoDestroyMinutes() > 0 && !bedsAutoDestroyed
                && matchTick >= config.getBedAutoDestroyMinutes() * 60L * 20L) {
            bedsAutoDestroyed = true;
            for (TeamState ts : teams.values()) {
                if (ts.isBedAlive()) {
                    ts.setBedAlive(false);
                    clearBedBlocks(arenaWorld, ts);
                }
            }
            broadcast(server, Text.literal("SÜRE DOLDU! TÜM YATAKLAR YOK EDİLDİ!").formatted(Formatting.RED, Formatting.BOLD));
            for (ServerPlayerEntity p : arenaWorld.getPlayers()) {
                arenaWorld.playSound(null, p.getBlockPos(), SoundEvents.ENTITY_ENDER_DRAGON_GROWL, SoundCategory.PLAYERS, 1.0F, 0.9F);
            }
            syncStateToAll(server);
        }

        // Special Mode Periodic Events (Fireball Madness & Lucky Drops)
        tickSpecialModeEvents(server, arenaWorld);

        // Tick player respawns, void checks, team/mode passives
        for (ServerPlayerEntity player : new ArrayList<>(arenaWorld.getPlayers())) {
            PlayerMatchData data = players.get(player.getUuid());
            if (data == null || data.getTeam() == null) continue;
            TeamState team = teams.get(data.getTeam());
            if (team == null) continue;

            player.getHungerManager().setFoodLevel(20);

            if (data.isRespawning()) {
                data.setRespawnTicksRemaining(data.getRespawnTicksRemaining() - 1);
                if (data.getRespawnTicksRemaining() == 0 && !data.isEliminated()) {
                    spawnPlayerAtIsland(player, arenaWorld, team, data, !config.isKeepInventoryOnDeath());
                    player.sendMessage(Text.literal("Yeniden doğdun!").formatted(Formatting.GREEN), true);
                } else if (data.getRespawnTicksRemaining() % 20 == 0) {
                    int sec = data.getRespawnTicksRemaining() / 20;
                    player.sendMessage(Text.literal("Yeniden doğuş: " + sec + "s").formatted(Formatting.YELLOW), true);
                }
                continue;
            }

            if (player.isSpectator()) continue;

            if (player.getY() < ArenaDimension.VOID_DEATH_Y) {
                handlePlayerEliminationOrDeath(arenaWorld, player);
                continue;
            }

            if (matchTick % 40 == 0) {
                if (team.getHasteLevel() > 0) {
                    player.addStatusEffect(new StatusEffectInstance(StatusEffects.HASTE, 60, team.getHasteLevel() - 1, true, false));
                }
                if (config.getSpecialMode() == SpecialGameMode.LOW_GRAVITY) {
                    player.addStatusEffect(new StatusEffectInstance(StatusEffects.JUMP_BOOST, 60, 1, true, false));
                }
                if (config.getSpecialMode() == SpecialGameMode.TANK_WARS) {
                    player.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 60, 0, true, false));
                }
            }
        }

        tickFireballs(arenaWorld);
        tickBridgeEggs(arenaWorld);
        tickBedbugs(arenaWorld);
        tickInstantTnts(arenaWorld);
        tickTeamMobs(arenaWorld);

        Optional<TeamColor> winner = activeMode.checkWinner(this);
        if (winner.isPresent()) {
            TeamColor winColor = winner.get();
            state = GameState.ENDING;
            endingTicksRemaining = 8 * 20;
            broadcast(server, Text.literal("====================================").formatted(Formatting.GOLD));
            broadcast(server, Text.literal("  ZAFER! " + winColor.getDisplayName() + " TAKIMI KAZANDI!")
                    .formatted(winColor.getFormatting(), Formatting.BOLD));
            broadcast(server, Text.literal("====================================").formatted(Formatting.GOLD));
            for (ServerPlayerEntity p : arenaWorld.getPlayers()) {
                arenaWorld.playSound(null, p.getBlockPos(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE,
                        SoundCategory.PLAYERS, 1.0F, 1.0F);
            }
            syncStateToAll(server);
            return;
        }

        if (matchTick % 10 == 0) {
            syncStateToAll(server);
        }
    }

    private void tickSpecialModeEvents(MinecraftServer server, ServerWorld arenaWorld) {
        SpecialGameMode special = config.getSpecialMode();
        if (special == SpecialGameMode.FIREBALL_MADNESS && matchTick > 0 && matchTick % 240 == 0) {
            for (ServerPlayerEntity p : arenaWorld.getPlayers()) {
                if (!p.isSpectator()) {
                    p.getInventory().insertStack(new ItemStack(BedWarsItems.FIREBALL, 1));
                    p.sendMessage(Text.literal("Bedava Ateş Topu kazandın!").formatted(Formatting.GOLD), true);
                }
            }
        } else if (special == SpecialGameMode.LUCKY_DROPS && matchTick > 0 && matchTick % 500 == 0) {
            Item[] luckyPool = {
                    BedWarsItems.FIREBALL,
                    BedWarsItems.BRIDGE_EGG,
                    BedWarsItems.POPUP_TOWER,
                    BedWarsItems.INSTANT_TNT,
                    BedWarsItems.BEDBUG,
                    BedWarsItems.MAGIC_MILK,
                    Items.ENDER_PEARL,
                    Items.GOLDEN_APPLE,
                    Items.EMERALD
            };
            for (ServerPlayerEntity p : arenaWorld.getPlayers()) {
                if (!p.isSpectator()) {
                    Item gift = luckyPool[random.nextInt(luckyPool.length)];
                    ItemStack stack = new ItemStack(gift, gift == Items.EMERALD ? 2 : 1);
                    p.getInventory().insertStack(stack);
                    p.sendMessage(Text.literal("Şanslı Yağmur: ").formatted(Formatting.YELLOW)
                            .append(stack.getName().copy().formatted(Formatting.AQUA, Formatting.BOLD)), true);
                    p.playSoundToPlayer(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.PLAYERS, 0.8F, 1.4F);
                }
            }
        }
    }

    public void handlePlayerEliminationOrDeath(ServerWorld arenaWorld, ServerPlayerEntity victim) {
        PlayerMatchData victimData = players.get(victim.getUuid());
        ServerPlayerEntity killer = null;
        if (victimData != null && victimData.getLastAttackerId() != null && (matchTick - victimData.getLastDamagedTick()) <= 200) {
            killer = arenaWorld.getServer().getPlayerManager().getPlayer(victimData.getLastAttackerId());
        }

        if (!config.isKeepInventoryOnDeath()) {
            if (killer != null && !killer.getUuid().equals(victim.getUuid())) {
                transferResources(victim, killer);
            }
            victim.getInventory().clear();
        }
        activeMode.onPlayerDeath(this, arenaWorld, victim, killer);
        syncStateToAll(arenaWorld.getServer());
    }

    private void transferResources(ServerPlayerEntity victim, ServerPlayerEntity killer) {
        Item[] currencies = {Items.IRON_INGOT, Items.GOLD_INGOT, Items.DIAMOND, Items.EMERALD};
        for (int i = 0; i < victim.getInventory().size(); i++) {
            ItemStack stack = victim.getInventory().getStack(i);
            for (Item c : currencies) {
                if (stack.isOf(c)) {
                    killer.getInventory().insertStack(stack.copy());
                    break;
                }
            }
        }
    }

    public void putIntoSpectator(ServerPlayerEntity player, ServerWorld arenaWorld) {
        resetPlayerVitals(player);
        player.changeGameMode(GameMode.SPECTATOR);
        teleportTo(player, arenaWorld, 0.5, ArenaDimension.ARENA_Y + 22.0, 0.5);
    }

    public boolean onBlockBreak(ServerWorld world, ServerPlayerEntity player, BlockPos pos) {
        if (!world.getRegistryKey().equals(ArenaDimension.ARENA_WORLD_KEY)) return true;
        if (state != GameState.ACTIVE) return false;
        return activeMode.onBlockBreak(this, world, player, pos);
    }

    public void onBlockPlaced(ServerWorld world, BlockPos pos) {
        if (world.getRegistryKey().equals(ArenaDimension.ARENA_WORLD_KEY) && state == GameState.ACTIVE) {
            placedBlockTracker.markPlaced(pos);
        }
    }

    public boolean onPlayerDamaged(ServerPlayerEntity victim, Entity attacker) {
        if (!victim.getWorld().getRegistryKey().equals(ArenaDimension.ARENA_WORLD_KEY)) return true;
        if (state != GameState.ACTIVE) return false;

        PlayerMatchData victimData = players.get(victim.getUuid());
        if (victimData == null) return true;

        if (attacker instanceof ServerPlayerEntity attackerPlayer) {
            PlayerMatchData attackerData = players.get(attackerPlayer.getUuid());
            if (attackerData != null && attackerData.getTeam() != null && attackerData.getTeam() == victimData.getTeam()) {
                return false;
            }
            victimData.recordDamage(attackerPlayer.getUuid(), matchTick);

            // Apply configurable knockback multiplier for Knockback Arena / custom rules
            float kbMult = config.getKnockbackMultiplier();
            if (kbMult > 1.05f) {
                Vec3d push = victim.getPos().subtract(attackerPlayer.getPos());
                double horizLen = Math.hypot(push.x, push.z);
                if (horizLen > 0.01) {
                    double extra = (kbMult - 1.0) * 0.42;
                    victim.addVelocity((push.x / horizLen) * extra, 0.14 * (kbMult - 1.0), (push.z / horizLen) * extra);
                    victim.velocityModified = true;
                }
            }
        }

        if (victim.hasStatusEffect(StatusEffects.INVISIBILITY)) {
            victim.removeStatusEffect(StatusEffects.INVISIBILITY);
            victim.sendMessage(Text.literal("Hasar aldığın için görünmezliğin bozuldu!").formatted(Formatting.RED), true);
        }
        return true;
    }

    public boolean onEntityInteract(ServerPlayerEntity player, Entity target) {
        if (!player.getWorld().getRegistryKey().equals(ArenaDimension.ARENA_WORLD_KEY)) return false;
        ShopNpcManager.NpcKind kind = shopNpcManager.getNpcKind(target.getUuid());
        if (kind == null) return false;

        if (kind == ShopNpcManager.NpcKind.ITEM_SHOP) {
            FriendWarsNetworking.sendOpenScreen(player, OpenScreenPayload.ScreenKind.ITEM_SHOP);
        } else {
            FriendWarsNetworking.sendOpenScreen(player, OpenScreenPayload.ScreenKind.TEAM_UPGRADES);
        }
        return true;
    }

    public void handleShopPurchase(ServerPlayerEntity player, String entryId) {
        if (state != GameState.ACTIVE) return;
        PlayerMatchData data = players.get(player.getUuid());
        if (data == null || data.getTeam() == null) return;
        TeamState team = teams.get(data.getTeam());
        if (team == null) return;

        Optional<ShopCatalog.ShopEntry> opt = ShopCatalog.findById(entryId);
        if (opt.isEmpty()) return;
        ShopCatalog.ShopEntry entry = opt.get();

        if (entry.kind() == ShopCatalog.EntryKind.ARMOR_CHAINMAIL && data.getArmorTier().getLevel() >= 1) {
            sendShopError(player, "Zaten eşit veya daha iyi bir zırha sahipsin!");
            return;
        }
        if (entry.kind() == ShopCatalog.EntryKind.ARMOR_IRON && data.getArmorTier().getLevel() >= 2) {
            sendShopError(player, "Zaten eşit veya daha iyi bir zırha sahipsin!");
            return;
        }
        if (entry.kind() == ShopCatalog.EntryKind.ARMOR_DIAMOND && data.getArmorTier().getLevel() >= 3) {
            sendShopError(player, "Zaten Elmas Zırha sahipsin!");
            return;
        }
        if (entry.kind() == ShopCatalog.EntryKind.SHEARS_UPGRADE && data.hasShears()) {
            sendShopError(player, "Zaten kalıcı makasa sahipsin!");
            return;
        }

        int cost = ShopCatalog.getEffectiveCost(entry, data, config.getShopPriceMultiplier());
        ShopCatalog.Currency currency = ShopCatalog.getEffectiveCurrency(entry, data);
        if (cost < 0) {
            sendShopError(player, "Bu yükseltme zaten maksimum seviyede!");
            return;
        }

        if (!consumeCurrency(player, currency.getItem(), cost)) {
            sendShopError(player, "Yetersiz kaynak! Gereken: " + cost + " " + currency.getDisplayName());
            return;
        }

        switch (entry.kind()) {
            case ARMOR_CHAINMAIL -> {
                data.setArmorTier(PlayerMatchData.ArmorTier.CHAINMAIL);
                equipTeamArmor(player, team, data);
            }
            case ARMOR_IRON -> {
                data.setArmorTier(PlayerMatchData.ArmorTier.IRON);
                equipTeamArmor(player, team, data);
            }
            case ARMOR_DIAMOND -> {
                data.setArmorTier(PlayerMatchData.ArmorTier.DIAMOND);
                equipTeamArmor(player, team, data);
            }
            case SHEARS_UPGRADE -> {
                data.setHasShears(true);
                player.getInventory().insertStack(new ItemStack(Items.SHEARS));
            }
            case PICKAXE_UPGRADE -> {
                data.setPickaxeTier(data.getPickaxeTier() + 1);
                removeItemsOfCategory(player, true);
                player.getInventory().insertStack(ShopCatalog.createPickaxeForTier(data.getPickaxeTier(), player.getWorld().getRegistryManager()));
            }
            case AXE_UPGRADE -> {
                data.setAxeTier(data.getAxeTier() + 1);
                removeItemsOfCategory(player, false);
                player.getInventory().insertStack(ShopCatalog.createAxeForTier(data.getAxeTier(), player.getWorld().getRegistryManager()));
            }
            default -> {
                ItemStack bought = ShopCatalog.createPurchasedStack(entry, data.getTeam(), player.getWorld().getRegistryManager());
                if (bought.getItem() instanceof SwordItem) {
                    applySwordEnchants(bought, team, player.getWorld().getRegistryManager());
                }
                player.getInventory().insertStack(bought);
            }
        }

        player.playSoundToPlayer(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.PLAYERS, 0.8F, 1.3F);
        syncStateToPlayer(player);
    }

    public void handleTeamUpgradePurchase(ServerPlayerEntity player, ShopCatalog.TeamUpgradeId upgradeId) {
        if (state != GameState.ACTIVE) return;
        PlayerMatchData data = players.get(player.getUuid());
        if (data == null || data.getTeam() == null) return;
        TeamState team = teams.get(data.getTeam());
        if (team == null) return;

        int cost = ShopCatalog.getTeamUpgradeCost(upgradeId, team);
        if (cost < 0) {
            sendShopError(player, "Bu geliştirme zaten maksimum seviyede!");
            return;
        }
        int scaledCost = Math.max(1, Math.round(cost * config.getShopPriceMultiplier()));
        if (!consumeCurrency(player, Items.DIAMOND, scaledCost)) {
            sendShopError(player, "Yetersiz Elmas! Gereken: " + scaledCost + " Elmas");
            return;
        }

        switch (upgradeId) {
            case SHARPNESS -> {
                team.setSharpnessLevel(team.getSharpnessLevel() + 1);
                refreshTeamGearEnchants(player.getServer(), team);
            }
            case PROTECTION -> {
                team.setProtectionLevel(team.getProtectionLevel() + 1);
                refreshTeamGearEnchants(player.getServer(), team);
            }
            case HASTE -> team.setHasteLevel(team.getHasteLevel() + 1);
            case FORGE -> team.setForgeLevel(team.getForgeLevel() + 1);
            case HEAL_POOL -> team.setHealPoolUnlocked(true);
            case TRAP_BLINDNESS -> team.addTrap(TeamState.TrapType.BLINDNESS_SLOWNESS);
            case TRAP_FATIGUE -> team.addTrap(TeamState.TrapType.MINER_FATIGUE);
            case TRAP_ALARM -> team.addTrap(TeamState.TrapType.ALARM);
        }

        Text notice = Text.literal(player.getName().getString() + " takım geliştirmesi aldı: ")
                .formatted(Formatting.GREEN)
                .append(Text.literal(upgradeId.getDisplayName()).formatted(Formatting.AQUA, Formatting.BOLD));
        for (UUID memberId : team.getMembers()) {
            ServerPlayerEntity m = player.getServer().getPlayerManager().getPlayer(memberId);
            if (m != null) {
                m.sendMessage(notice, false);
                m.playSoundToPlayer(SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.PLAYERS, 0.7F, 1.4F);
            }
        }
        syncStateToAll(player.getServer());
    }

    private void removeItemsOfCategory(ServerPlayerEntity player, boolean pickaxe) {
        for (int i = 0; i < player.getInventory().size(); i++) {
            Item item = player.getInventory().getStack(i).getItem();
            if (pickaxe && (item == Items.WOODEN_PICKAXE || item == Items.IRON_PICKAXE
                    || item == Items.GOLDEN_PICKAXE || item == Items.DIAMOND_PICKAXE)) {
                player.getInventory().setStack(i, ItemStack.EMPTY);
            } else if (!pickaxe && (item == Items.WOODEN_AXE || item == Items.STONE_AXE
                    || item == Items.IRON_AXE || item == Items.DIAMOND_AXE)) {
                player.getInventory().setStack(i, ItemStack.EMPTY);
            }
        }
    }

    private boolean consumeCurrency(ServerPlayerEntity player, Item currencyItem, int cost) {
        int available = 0;
        for (int i = 0; i < player.getInventory().size(); i++) {
            ItemStack s = player.getInventory().getStack(i);
            if (s.isOf(currencyItem)) available += s.getCount();
        }
        if (available < cost) return false;

        int remaining = cost;
        for (int i = 0; i < player.getInventory().size() && remaining > 0; i++) {
            ItemStack s = player.getInventory().getStack(i);
            if (s.isOf(currencyItem)) {
                int take = Math.min(remaining, s.getCount());
                s.decrement(take);
                remaining -= take;
            }
        }
        return true;
    }

    private void sendShopError(ServerPlayerEntity player, String message) {
        player.sendMessage(Text.literal(message).formatted(Formatting.RED), true);
        player.playSoundToPlayer(SoundEvents.ENTITY_VILLAGER_NO, SoundCategory.PLAYERS, 0.8F, 1.0F);
    }

    // --- Special BedWars Item Tracking ---

    public void trackFireball(SmallFireballEntity fireball, UUID ownerId) {
        trackedFireballs.add(new TrackedFireball(fireball, ownerId));
    }

    public void trackBridgeEgg(EggEntity egg, UUID ownerId) {
        TeamColor color = getPlayerTeam(ownerId);
        trackedBridgeEggs.add(new TrackedBridgeEgg(egg, ownerId, color != null ? color : TeamColor.WHITE));
    }

    public void trackBedbugProjectile(SnowballEntity snowball, UUID ownerId) {
        TeamColor color = getPlayerTeam(ownerId);
        trackedBedbugs.add(new TrackedBedbug(snowball, ownerId, color != null ? color : TeamColor.WHITE));
    }

    public void trackInstantTnt(TntEntity tnt, UUID ownerId) {
        trackedTnts.add(new TrackedTnt(tnt, ownerId));
    }

    public void spawnDreamDefender(ServerWorld world, BlockPos pos, UUID ownerId) {
        TeamColor color = getPlayerTeam(ownerId);
        IronGolemEntity golem = EntityType.IRON_GOLEM.create(world);
        if (golem == null) return;
        golem.refreshPositionAndAngles(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
        if (color != null) {
            golem.setCustomName(Text.literal(color.getDisplayName() + " Muhafızı").formatted(color.getFormatting()));
            golem.setCustomNameVisible(true);
        }
        world.spawnEntity(golem);
        trackedMobs.add(new TrackedTeamMob(golem, color != null ? color : TeamColor.WHITE, matchTick + 240 * 20L));
    }

    public void activateMagicMilk(ServerPlayerEntity player, int seconds) {
        PlayerMatchData data = players.computeIfAbsent(player.getUuid(), PlayerMatchData::new);
        data.setMagicMilkUntilTick(matchTick + seconds * 20L);
    }

    private void tickFireballs(ServerWorld world) {
        double kbBoost = config.getSpecialMode() == SpecialGameMode.FIREBALL_MADNESS ? 1.75 : 1.35;
        kbBoost *= config.getKnockbackMultiplier();
        Iterator<TrackedFireball> it = trackedFireballs.iterator();
        while (it.hasNext()) {
            TrackedFireball fb = it.next();
            fb.age++;
            if (fb.entity.isRemoved() || !fb.entity.isAlive()) {
                performSafeBedWarsExplosion(world, fb.lastPos, fb.ownerId, 2.6, 4.8, kbBoost, 4.0f, true);
                it.remove();
            } else if (fb.age > 100) {
                fb.entity.discard();
                it.remove();
            } else {
                fb.lastPos = fb.entity.getPos();
            }
        }
    }

    private void tickInstantTnts(ServerWorld world) {
        double kbBoost = 1.65 * config.getKnockbackMultiplier();
        Iterator<TrackedTnt> it = trackedTnts.iterator();
        while (it.hasNext()) {
            TrackedTnt tracked = it.next();
            if (tracked.entity.isRemoved()) {
                it.remove();
                continue;
            }
            if (tracked.entity.getFuse() <= 1) {
                Vec3d pos = tracked.entity.getPos();
                tracked.entity.discard();
                performSafeBedWarsExplosion(world, pos, tracked.ownerId, 3.8, 5.5, kbBoost, 6.0f, false);
                it.remove();
            }
        }
    }

    private void performSafeBedWarsExplosion(ServerWorld world, Vec3d center, UUID ownerId,
                                             double blockRadius, double knockbackRadius,
                                             double knockbackStrength, float maxDamage, boolean fireball) {
        world.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, center.x, center.y, center.z, 1, 0, 0, 0, 0);
        world.playSound(null, center.x, center.y, center.z, SoundEvents.ENTITY_GENERIC_EXPLODE.value(),
                SoundCategory.BLOCKS, 1.0F, 1.0F);

        int r = (int) Math.ceil(blockRadius);
        BlockPos origin = BlockPos.ofFloored(center);
        for (int dx = -r; dx <= r; dx++) {
            for (int dy = -r; dy <= r; dy++) {
                for (int dz = -r; dz <= r; dz++) {
                    BlockPos p = origin.add(dx, dy, dz);
                    if (p.toCenterPos().squaredDistanceTo(center) > blockRadius * blockRadius) continue;
                    if (!placedBlockTracker.isPlayerPlaced(p)) continue;

                    BlockState st = world.getBlockState(p);
                    Block b = st.getBlock();
                    if (b == Blocks.OBSIDIAN || b instanceof StainedGlassBlock || b == Blocks.GLASS) continue;
                    if (fireball && b == Blocks.END_STONE) continue;

                    world.setBlockState(p, Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS);
                    placedBlockTracker.unmark(p);
                }
            }
        }

        Box box = new Box(center, center).expand(knockbackRadius);
        for (ServerPlayerEntity player : world.getEntitiesByClass(ServerPlayerEntity.class, box, p -> !p.isSpectator())) {
            double dist = player.getPos().distanceTo(center);
            if (dist > knockbackRadius) continue;
            double falloff = 1.0 - (dist / knockbackRadius);
            Vec3d dir = player.getPos().add(0, 0.5, 0).subtract(center);
            if (dir.lengthSquared() < 0.001) {
                dir = new Vec3d(0, 1, 0);
            } else {
                dir = dir.normalize();
            }
            double verticalBoost = Math.max(0.55, dir.y * 0.9 + 0.45);
            player.addVelocity(dir.x * knockbackStrength * falloff, verticalBoost * knockbackStrength * 0.65 * falloff, dir.z * knockbackStrength * falloff);
            player.velocityModified = true;

            float dmg = (float) (maxDamage * falloff);
            if (ownerId != null && ownerId.equals(player.getUuid())) {
                dmg *= 0.40f;
            } else if (ownerId != null) {
                PlayerMatchData victimData = players.get(player.getUuid());
                if (victimData != null) {
                    victimData.recordDamage(ownerId, matchTick);
                }
            }
            if (dmg > 0.5f) {
                player.damage(world.getDamageSources().explosion(null, null), dmg);
            }
        }
    }

    private void tickBridgeEggs(ServerWorld world) {
        Iterator<TrackedBridgeEgg> it = trackedBridgeEggs.iterator();
        while (it.hasNext()) {
            TrackedBridgeEgg egg = it.next();
            egg.ticks++;
            if (egg.entity.isRemoved() || egg.ticks > 50 || egg.blocksPlaced >= 32) {
                it.remove();
                continue;
            }
            if (egg.ticks < 3) continue;

            BlockPos below = BlockPos.ofFloored(egg.entity.getPos()).down(2);
            if (below.getY() < ArenaDimension.VOID_DEATH_Y + 5) continue;

            BlockState wool = egg.color.getWool().getDefaultState();
            for (BlockPos target : List.of(below, below.east())) {
                if (world.getBlockState(target).isAir()) {
                    world.setBlockState(target, wool, Block.NOTIFY_LISTENERS);
                    placedBlockTracker.markPlaced(target);
                    egg.blocksPlaced++;
                }
            }
        }
    }

    private void tickBedbugs(ServerWorld world) {
        Iterator<TrackedBedbug> it = trackedBedbugs.iterator();
        while (it.hasNext()) {
            TrackedBedbug bb = it.next();
            if (bb.entity.isRemoved() || !bb.entity.isAlive()) {
                SilverfishEntity sf = EntityType.SILVERFISH.create(world);
                if (sf != null) {
                    sf.refreshPositionAndAngles(bb.lastPos.x, bb.lastPos.y, bb.lastPos.z, 0, 0);
                    sf.setCustomName(Text.literal(bb.color.getDisplayName() + " Böceği").formatted(bb.color.getFormatting()));
                    sf.setCustomNameVisible(true);
                    world.spawnEntity(sf);
                    trackedMobs.add(new TrackedTeamMob(sf, bb.color, matchTick + 15 * 20L));
                }
                it.remove();
            } else {
                bb.lastPos = bb.entity.getPos();
            }
        }
    }

    private void tickTeamMobs(ServerWorld world) {
        Iterator<TrackedTeamMob> it = trackedMobs.iterator();
        while (it.hasNext()) {
            TrackedTeamMob tm = it.next();
            if (tm.entity.isRemoved() || !tm.entity.isAlive() || matchTick >= tm.expireTick) {
                if (!tm.entity.isRemoved()) tm.entity.discard();
                it.remove();
                continue;
            }
            if (matchTick % 15 == 0) {
                ServerPlayerEntity nearestEnemy = world.getPlayers().stream()
                        .filter(p -> !p.isSpectator() && !p.isCreative())
                        .filter(p -> {
                            TeamColor pt = getPlayerTeam(p.getUuid());
                            return pt != null && pt != tm.teamColor;
                        })
                        .min(Comparator.comparingDouble(p -> p.squaredDistanceTo(tm.entity)))
                        .orElse(null);
                if (nearestEnemy != null && nearestEnemy.squaredDistanceTo(tm.entity) <= 24.0 * 24.0) {
                    tm.entity.setTarget(nearestEnemy);
                }
            }
        }
    }

    // --- State Sync & Utilities ---

    public void syncStateToAll(MinecraftServer server) {
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            syncStateToPlayer(player);
        }
    }

    public void syncStateToPlayer(ServerPlayerEntity player) {
        ResourceGenerator gen = bedWarsMode.getResourceGenerator();
        List<SyncMatchStatePayload.TeamHudEntry> hudTeams = new ArrayList<>();
        for (TeamState ts : teams.values()) {
            hudTeams.add(new SyncMatchStatePayload.TeamHudEntry(
                    ts.getColor(),
                    ts.isBedAlive(),
                    ts.getAliveMembers().size(),
                    ts.isEliminated(),
                    ts.getSharpnessLevel(),
                    ts.getProtectionLevel(),
                    ts.getHasteLevel(),
                    ts.getForgeLevel(),
                    ts.isHealPoolUnlocked(),
                    ts.isEmeraldForgeEnabled(),
                    ts.getActiveTraps().size()
            ));
        }

        PlayerMatchData data = players.get(player.getUuid());
        int selfOrd = (data != null && data.getTeam() != null) ? data.getTeam().ordinal() : -1;
        int kills = data != null ? data.getKills() : 0;
        int finalKills = data != null ? data.getFinalKills() : 0;
        int beds = data != null ? data.getBedsBroken() : 0;
        int respawnSec = data != null ? (data.getRespawnTicksRemaining() + 19) / 20 : 0;
        int armorTier = data != null ? data.getArmorTier().getLevel() : 0;
        int pickTier = data != null ? data.getPickaxeTier() : 0;
        int axeTier = data != null ? data.getAxeTier() : 0;
        boolean shears = data != null && data.hasShears();

        SyncMatchStatePayload payload = new SyncMatchStatePayload(
                state,
                config.copy(),
                activeTheme.getDisplayName(),
                gen.getNextEventLabel(matchTick),
                gen.getSecondsUntilNextEvent(matchTick),
                gen.getDiamondTier(),
                gen.getEmeraldTier(),
                hudTeams,
                selfOrd,
                kills,
                finalKills,
                beds,
                respawnSec,
                armorTier,
                pickTier,
                axeTier,
                shears
        );
        FriendWarsNetworking.sendSyncState(player, payload);
    }

    private void resetPlayerVitals(ServerPlayerEntity player) {
        player.setHealth(player.getMaxHealth());
        player.getHungerManager().setFoodLevel(20);
        player.getHungerManager().setSaturationLevel(10.0F);
        player.clearStatusEffects();
        player.extinguish();
        player.fallDistance = 0.0F;
    }

    private void teleportTo(ServerPlayerEntity player, ServerWorld world, double x, double y, double z) {
        player.teleport(world, x, y, z, player.getYaw(), player.getPitch());
    }

    public void broadcast(MinecraftServer server, Text text) {
        server.getPlayerManager().broadcast(text, false);
    }
}
