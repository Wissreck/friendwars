package com.friendwars.command;

import com.friendwars.game.IslandStyle;
import com.friendwars.game.MatchConfig;
import com.friendwars.game.MatchManager;
import com.friendwars.game.SpecialGameMode;
import com.friendwars.game.TeamColor;
import com.friendwars.game.TeamMode;
import com.friendwars.map.MapTheme;
import com.friendwars.network.FriendWarsNetworking;
import com.friendwars.network.OpenScreenPayload;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.command.CommandSource;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.Arrays;

public final class BedWarsCommands {
    private static final SuggestionProvider<ServerCommandSource> MAP_SUGGESTIONS = (ctx, builder) ->
            CommandSource.suggestMatching(Arrays.stream(MapTheme.values()).map(t -> t.name().toLowerCase()), builder);

    private static final SuggestionProvider<ServerCommandSource> TEAM_SUGGESTIONS = (ctx, builder) ->
            CommandSource.suggestMatching(Arrays.stream(TeamColor.values()).map(c -> c.name().toLowerCase()), builder);

    private static final SuggestionProvider<ServerCommandSource> MODE_SUGGESTIONS = (ctx, builder) ->
            CommandSource.suggestMatching(Arrays.stream(TeamMode.values()).map(m -> m.name().toLowerCase()), builder);

    private static final SuggestionProvider<ServerCommandSource> SPECIAL_SUGGESTIONS = (ctx, builder) ->
            CommandSource.suggestMatching(Arrays.stream(SpecialGameMode.values()).map(m -> m.name().toLowerCase()), builder);

    private static final SuggestionProvider<ServerCommandSource> ISLAND_SUGGESTIONS = (ctx, builder) ->
            CommandSource.suggestMatching(Arrays.stream(IslandStyle.values()).map(s -> s.name().toLowerCase()), builder);

    private BedWarsCommands() {
    }

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher) {
        dispatcher.register(buildRoot("bw"));
        dispatcher.register(buildRoot("friendwars"));
    }

    private static LiteralArgumentBuilder<ServerCommandSource> buildRoot(String name) {
        return CommandManager.literal(name)
                .then(CommandManager.literal("lobby")
                        .executes(ctx -> {
                            ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
                            MatchManager.getInstance().joinLobby(player);
                            return 1;
                        }))
                .then(CommandManager.literal("start")
                        .executes(ctx -> {
                            ServerPlayerEntity player = ctx.getSource().getPlayer();
                            boolean started = MatchManager.getInstance().startMatch(ctx.getSource().getServer(), player);
                            return started ? 1 : 0;
                        }))
                .then(CommandManager.literal("stop")
                        .executes(ctx -> {
                            MatchManager.getInstance().stopMatch(ctx.getSource().getServer(), "Maç komut ile sonlandırıldı.");
                            return 1;
                        }))
                .then(CommandManager.literal("config")
                        .executes(ctx -> {
                            ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
                            FriendWarsNetworking.sendOpenScreen(player, OpenScreenPayload.ScreenKind.MATCH_CONFIG);
                            return 1;
                        }))
                .then(CommandManager.literal("shop")
                        .executes(ctx -> {
                            ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
                            FriendWarsNetworking.sendOpenScreen(player, OpenScreenPayload.ScreenKind.ITEM_SHOP);
                            return 1;
                        }))
                .then(CommandManager.literal("upgrades")
                        .executes(ctx -> {
                            ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
                            FriendWarsNetworking.sendOpenScreen(player, OpenScreenPayload.ScreenKind.TEAM_UPGRADES);
                            return 1;
                        }))
                .then(CommandManager.literal("special")
                        .then(CommandManager.argument("specialMode", StringArgumentType.word())
                                .suggests(SPECIAL_SUGGESTIONS)
                                .executes(ctx -> {
                                    String arg = StringArgumentType.getString(ctx, "specialMode");
                                    SpecialGameMode found = SpecialGameMode.fromName(arg);
                                    if (found == null) {
                                        ctx.getSource().sendError(Text.literal("Geçersiz özel mod: " + arg));
                                        return 0;
                                    }
                                    MatchManager.getInstance().getConfig().applySpecialModePreset(found);
                                    ctx.getSource().sendFeedback(() -> Text.literal("Özel Oyun Modu: " + found.getDisplayName()
                                            + " — " + found.getDescription()).formatted(Formatting.LIGHT_PURPLE), true);
                                    MatchManager.getInstance().syncStateToAll(ctx.getSource().getServer());
                                    return 1;
                                })))
                .then(CommandManager.literal("specials")
                        .executes(ctx -> {
                            ctx.getSource().sendFeedback(() -> Text.literal("--- 12 Özel FriendWars Oyun Modu ---").formatted(Formatting.LIGHT_PURPLE), false);
                            int i = 1;
                            for (SpecialGameMode m : SpecialGameMode.values()) {
                                int idx = i++;
                                ctx.getSource().sendFeedback(() -> Text.literal(idx + ". " + m.name().toLowerCase()
                                        + " (" + m.getDisplayName() + ") - " + m.getDescription()).formatted(Formatting.AQUA), false);
                            }
                            return 1;
                        }))
                .then(CommandManager.literal("island")
                        .then(CommandManager.argument("style", StringArgumentType.word())
                                .suggests(ISLAND_SUGGESTIONS)
                                .executes(ctx -> {
                                    String arg = StringArgumentType.getString(ctx, "style");
                                    IslandStyle found = null;
                                    for (IslandStyle s : IslandStyle.values()) {
                                        if (s.name().equalsIgnoreCase(arg)) {
                                            found = s;
                                            break;
                                        }
                                    }
                                    if (found == null) {
                                        ctx.getSource().sendError(Text.literal("Geçersiz ada tipi: " + arg));
                                        return 0;
                                    }
                                    MatchManager.getInstance().getConfig().setIslandStyle(found);
                                    IslandStyle finalFound = found;
                                    ctx.getSource().sendFeedback(() -> Text.literal("Ada Tipi: " + finalFound.getDisplayName()).formatted(Formatting.GREEN), true);
                                    MatchManager.getInstance().syncStateToAll(ctx.getSource().getServer());
                                    return 1;
                                })))
                .then(CommandManager.literal("gravity")
                        .then(CommandManager.argument("multiplier", FloatArgumentType.floatArg(0.25f, 2.0f))
                                .executes(ctx -> {
                                    float g = FloatArgumentType.getFloat(ctx, "multiplier");
                                    MatchManager.getInstance().getConfig().setGravityMultiplier(g);
                                    ctx.getSource().sendFeedback(() -> Text.literal(String.format("Yerçekimi: %.2fx", g)).formatted(Formatting.AQUA), true);
                                    MatchManager.getInstance().syncStateToAll(ctx.getSource().getServer());
                                    return 1;
                                })))
                .then(CommandManager.literal("health")
                        .then(CommandManager.argument("hp", IntegerArgumentType.integer(4, 40))
                                .executes(ctx -> {
                                    int hp = IntegerArgumentType.getInteger(ctx, "hp");
                                    MatchManager.getInstance().getConfig().setMaxHealth(hp);
                                    ctx.getSource().sendFeedback(() -> Text.literal("Maksimum Can: " + hp + " HP (" + (hp / 2.0) + " Kalp)").formatted(Formatting.RED), true);
                                    MatchManager.getInstance().syncStateToAll(ctx.getSource().getServer());
                                    return 1;
                                })))
                .then(CommandManager.literal("map")
                        .then(CommandManager.argument("theme", StringArgumentType.word())
                                .suggests(MAP_SUGGESTIONS)
                                .executes(ctx -> {
                                    String themeArg = StringArgumentType.getString(ctx, "theme");
                                    if (themeArg.equalsIgnoreCase("random")) {
                                        MatchManager.getInstance().getConfig().setRandomMap(true);
                                        ctx.getSource().sendFeedback(() -> Text.literal("Harita seçimi: Rastgele (16 Tema)").formatted(Formatting.GOLD), true);
                                        MatchManager.getInstance().syncStateToAll(ctx.getSource().getServer());
                                        return 1;
                                    }
                                    MapTheme theme = MapTheme.fromName(themeArg);
                                    if (theme == null) {
                                        ctx.getSource().sendError(Text.literal("Geçersiz harita teması: " + themeArg));
                                        return 0;
                                    }
                                    MatchConfig cfg = MatchManager.getInstance().getConfig();
                                    cfg.setRandomMap(false);
                                    cfg.setSelectedTheme(theme);
                                    ctx.getSource().sendFeedback(() -> Text.literal("Seçilen harita: " + theme.getDisplayName()
                                            + " — " + theme.getDescription()).formatted(Formatting.AQUA), true);
                                    MatchManager.getInstance().syncStateToAll(ctx.getSource().getServer());
                                    return 1;
                                })))
                .then(CommandManager.literal("maps")
                        .executes(ctx -> {
                            ctx.getSource().sendFeedback(() -> Text.literal("--- 16 FriendWars Harita Teması ---").formatted(Formatting.GOLD), false);
                            int i = 1;
                            for (MapTheme theme : MapTheme.values()) {
                                int idx = i++;
                                ctx.getSource().sendFeedback(() -> Text.literal(idx + ". " + theme.name().toLowerCase()
                                        + " (" + theme.getDisplayName() + ") - " + theme.getDescription()).formatted(Formatting.YELLOW), false);
                            }
                            return 1;
                        }))
                .then(CommandManager.literal("team")
                        .then(CommandManager.argument("color", StringArgumentType.word())
                                .suggests(TEAM_SUGGESTIONS)
                                .executes(ctx -> {
                                    ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
                                    TeamColor color = TeamColor.fromName(StringArgumentType.getString(ctx, "color"));
                                    if (color == null) {
                                        ctx.getSource().sendError(Text.literal("Geçersiz takım rengi!"));
                                        return 0;
                                    }
                                    MatchManager.getInstance().assignPlayerTeam(player, color);
                                    return 1;
                                })))
                .then(CommandManager.literal("mode")
                        .then(CommandManager.argument("teamMode", StringArgumentType.word())
                                .suggests(MODE_SUGGESTIONS)
                                .executes(ctx -> {
                                    String arg = StringArgumentType.getString(ctx, "teamMode");
                                    TeamMode found = null;
                                    for (TeamMode m : TeamMode.values()) {
                                        if (m.name().equalsIgnoreCase(arg)) {
                                            found = m;
                                            break;
                                        }
                                    }
                                    if (found == null) {
                                        ctx.getSource().sendError(Text.literal("Geçersiz takım modu: " + arg));
                                        return 0;
                                    }
                                    MatchManager.getInstance().getConfig().setTeamMode(found);
                                    TeamMode finalFound = found;
                                    ctx.getSource().sendFeedback(() -> Text.literal("Takım modu: " + finalFound.getDisplayName()).formatted(Formatting.GREEN), true);
                                    MatchManager.getInstance().syncStateToAll(ctx.getSource().getServer());
                                    return 1;
                                })))
                .then(CommandManager.literal("boost")
                        .then(CommandManager.argument("team", StringArgumentType.word())
                                .suggests(TEAM_SUGGESTIONS)
                                .then(CommandManager.argument("multiplier", FloatArgumentType.floatArg(0.5f, 5.0f))
                                        .then(CommandManager.argument("emeraldForge", BoolArgumentType.bool())
                                                .executes(ctx -> {
                                                    TeamColor color = TeamColor.fromName(StringArgumentType.getString(ctx, "team"));
                                                    if (color == null) {
                                                        ctx.getSource().sendError(Text.literal("Geçersiz takım rengi!"));
                                                        return 0;
                                                    }
                                                    float mult = FloatArgumentType.getFloat(ctx, "multiplier");
                                                    boolean em = BoolArgumentType.getBool(ctx, "emeraldForge");
                                                    var mod = MatchManager.getInstance().getConfig().getTeamModifier(color);
                                                    mod.setResourceMultiplier(mult);
                                                    mod.setForgeSpawnsEmerald(em);
                                                    ctx.getSource().sendFeedback(() -> Text.literal(color.getDisplayName()
                                                            + " Takımı güncellendi: " + String.format("%.1fx", mult)
                                                            + " kaynak, Fırın Zümrütü: " + (em ? "AÇIK" : "KAPALI"))
                                                            .formatted(color.getFormatting()), true);
                                                    MatchManager.getInstance().syncStateToAll(ctx.getSource().getServer());
                                                    return 1;
                                                })))));
    }
}
