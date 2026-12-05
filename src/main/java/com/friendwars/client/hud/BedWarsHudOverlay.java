package com.friendwars.client.hud;

import com.friendwars.client.ClientMatchState;
import com.friendwars.game.GameState;
import com.friendwars.game.MatchConfig;
import com.friendwars.game.TeamColor;
import com.friendwars.network.SyncMatchStatePayload;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;

import java.util.List;

public class BedWarsHudOverlay implements HudRenderCallback {

    @Override
    public void onHudRender(DrawContext context, RenderTickCounter tickCounter) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.options.hudHidden) return;

        SyncMatchStatePayload state = ClientMatchState.get();
        if (state.state() == GameState.IDLE) return;

        TextRenderer tr = client.textRenderer;
        int screenWidth = context.getScaledWindowWidth();

        if (state.state() == GameState.LOBBY) {
            renderLobbyHud(context, tr, screenWidth, state);
            return;
        }

        renderActiveHud(context, tr, screenWidth, state);
    }

    private void renderLobbyHud(DrawContext context, TextRenderer tr, int screenWidth, SyncMatchStatePayload state) {
        MatchConfig cfg = state.config();
        int panelW = 166;
        int panelH = 102;
        int x = screenWidth - panelW - 8;
        int y = 12;

        context.fill(x, y, x + panelW, y + panelH, 0xB810141F);
        context.fill(x, y, x + panelW, y + 2, cfg.getSpecialMode().getAccentColor());

        context.drawTextWithShadow(tr, "§e§lFRIENDWARS LOBİ", x + 8, y + 8, 0xFFFFFF);
        context.drawTextWithShadow(tr, "§7Özel Mod: §d" + cfg.getSpecialMode().getShortName(), x + 8, y + 21, 0xFFFFFF);
        String mapText = cfg.isRandomMap() ? "Rastgele (16)" : cfg.getSelectedTheme().getDisplayName();
        context.drawTextWithShadow(tr, "§7Harita: §b" + trim(mapText, 14), x + 8, y + 33, 0xFFFFFF);
        context.drawTextWithShadow(tr, "§7Ada: §a" + cfg.resolveIslandStyle().getDisplayName(), x + 8, y + 45, 0xFFFFFF);
        context.drawTextWithShadow(tr, String.format("§7Hız: §e%.1fx  §7Yerç: §b%.2fx",
                cfg.getGlobalGeneratorMultiplier(), cfg.getGravityMultiplier()), x + 8, y + 57, 0xFFFFFF);

        TeamColor self = state.getSelfTeam();
        String teamStr = self != null ? self.getDisplayName() : "Otomatik";
        int teamColor = self != null ? self.getArgbColor() : 0xFFAAAAAA;
        context.drawTextWithShadow(tr, "§7Takım: ", x + 8, y + 69, 0xFFFFFF);
        context.drawTextWithShadow(tr, teamStr, x + 46, y + 69, teamColor);
        context.drawTextWithShadow(tr, "§8/bw config | /bw start", x + 8, y + 86, 0xAAAAAA);
    }

    private void renderActiveHud(DrawContext context, TextRenderer tr, int screenWidth, SyncMatchStatePayload state) {
        List<SyncMatchStatePayload.TeamHudEntry> teams = state.teams();
        int panelW = 160;
        int headerH = 54;
        int rowH = 12;
        int footerH = 32;
        int panelH = headerH + (teams.size() * rowH) + footerH;

        int x = screenWidth - panelW - 8;
        int y = 12;

        // Background panel & accent bar
        context.fill(x, y, x + panelW, y + panelH, 0xB810141F);
        context.fill(x, y, x + panelW, y + 2, state.config().getSpecialMode().getAccentColor());

        // Header
        context.drawTextWithShadow(tr, "§e§lBEDWARS §7- §f" + trim(state.activeMapName(), 11), x + 7, y + 7, 0xFFFFFF);
        context.drawTextWithShadow(tr, "§d" + state.config().getSpecialMode().getShortName()
                + " §8| §a" + trim(state.config().resolveIslandStyle().getDisplayName(), 12), x + 7, y + 18, 0xFFFFFF);

        int mins = state.secondsUntilNextEvent() / 60;
        int secs = state.secondsUntilNextEvent() % 60;
        String timer = String.format("%02d:%02d", mins, secs);
        context.drawTextWithShadow(tr, "§b" + state.nextEventLabel() + ": §f" + timer, x + 7, y + 30, 0xFFFFFF);
        context.drawTextWithShadow(tr, "§bElmas " + roman(state.diamondTier()) + "  §aZümrüt " + roman(state.emeraldTier()), x + 7, y + 41, 0xFFFFFF);

        context.fill(x + 6, y + headerH - 2, x + panelW - 6, y + headerH - 1, 0x44FFFFFF);

        // Teams list
        TeamColor selfTeam = state.getSelfTeam();
        int rowY = y + headerH + 2;
        for (SyncMatchStatePayload.TeamHudEntry entry : teams) {
            // Color swatch
            context.fill(x + 7, rowY + 1, x + 13, rowY + 8, entry.color().getArgbColor());

            String label = entry.color().getDisplayName();
            if (entry.color() == selfTeam) {
                label += " §7(SEN)";
            }
            context.drawTextWithShadow(tr, label, x + 17, rowY, entry.eliminated() ? 0xFF777777 : 0xFFFFFFFF);

            String status;
            int statusColor;
            if (entry.bedAlive()) {
                status = "✓";
                statusColor = 0xFF34C759;
            } else if (!entry.eliminated() && entry.aliveCount() > 0) {
                status = String.valueOf(entry.aliveCount());
                statusColor = 0xFFFFCC00;
            } else {
                status = "✗";
                statusColor = 0xFFFF3B30;
            }
            int statusW = tr.getWidth(status);
            context.drawTextWithShadow(tr, status, x + panelW - statusW - 8, rowY, statusColor);
            rowY += rowH;
        }

        // Footer personal stats
        int footY = y + headerH + (teams.size() * rowH) + 3;
        context.fill(x + 6, footY - 2, x + panelW - 6, footY - 1, 0x44FFFFFF);
        context.drawTextWithShadow(tr, "§7Öldürme: §f" + state.kills() + "  §bFinal: §f" + state.finalKills(), x + 7, footY + 3, 0xFFFFFF);
        context.drawTextWithShadow(tr, "§7Kırılan Yatak: §e" + state.bedsBroken(), x + 7, footY + 15, 0xFFFFFF);

        // Respawn countdown banner at top-center
        if (state.respawnSeconds() > 0) {
            String msg = "§c§lÖLDÜN! §e" + state.respawnSeconds() + " saniye içinde doğacaksın...";
            int msgW = tr.getWidth(msg);
            int cx = (screenWidth - msgW) / 2;
            context.fill(cx - 10, 24, cx + msgW + 10, 44, 0xCC1A0808);
            context.drawTextWithShadow(tr, msg, cx, 30, 0xFFFFFF);
        }
    }

    private String roman(int tier) {
        return switch (tier) {
            case 1 -> "I";
            case 2 -> "II";
            default -> "III";
        };
    }

    private String trim(String text, int max) {
        if (text == null) return "";
        return text.length() <= max ? text : text.substring(0, max - 1) + "…";
    }
}
