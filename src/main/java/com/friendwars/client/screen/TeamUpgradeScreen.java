package com.friendwars.client.screen;

import com.friendwars.bedwars.ShopCatalog;
import com.friendwars.client.ClientMatchState;
import com.friendwars.game.TeamState;
import com.friendwars.network.BuyTeamUpgradePayload;
import com.friendwars.network.SyncMatchStatePayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.item.Items;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

public class TeamUpgradeScreen extends Screen {
    private final List<UpgradeCard> cards = new ArrayList<>();

    private record UpgradeCard(int x, int y, int w, int h, ShopCatalog.TeamUpgradeId id) {
        boolean contains(double mx, double my) {
            return mx >= x && mx <= x + w && my >= y && my <= y + h;
        }
    }

    public TeamUpgradeScreen() {
        super(Text.translatable("screen.friendwars.team_upgrades"));
    }

    @Override
    protected void init() {
        clearChildren();
        cards.clear();
        int panelW = 350;
        int panelH = 220;
        int left = (width - panelW) / 2;
        int top = (height - panelH) / 2;

        ShopCatalog.TeamUpgradeId[] all = ShopCatalog.TeamUpgradeId.values();
        int cardW = 162;
        int cardH = 38;
        for (int i = 0; i < all.length; i++) {
            int col = i % 2;
            int row = i / 2;
            int cx = left + 10 + col * (cardW + 6);
            int cy = top + 30 + row * (cardH + 5);
            cards.add(new UpgradeCard(cx, cy, cardW, cardH, all[i]));
        }

        addDrawableChild(ButtonWidget.builder(Text.literal("Kapat"), btn -> close())
                .dimensions(left + panelW - 58, top + panelH - 22, 50, 16).build());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context, mouseX, mouseY, delta);
        int panelW = 350;
        int panelH = 220;
        int left = (width - panelW) / 2;
        int top = (height - panelH) / 2;

        context.fill(left, top, left + panelW, top + panelH, 0xE6151324);
        context.fill(left, top, left + panelW, top + 2, 0xFFD066FF);

        context.drawTextWithShadow(textRenderer, "§d§lTAKIM GELİŞTİRMELERİ & TUZAKLAR", left + 10, top + 10, 0xFFFFFF);

        int diamonds = ClientMatchState.countItem(client != null ? client.player : null, Items.DIAMOND);
        String wallet = "§bElmas: " + diamonds;
        context.drawTextWithShadow(textRenderer, wallet, left + panelW - textRenderer.getWidth(wallet) - 10, top + 10, 0xFFFFFF);

        super.render(context, mouseX, mouseY, delta);

        TeamState mockTeam = buildClientTeamState();
        SyncMatchStatePayload.TeamHudEntry entry = ClientMatchState.getSelfTeamEntry();

        float priceMult = ClientMatchState.get().config().getShopPriceMultiplier();
        for (UpgradeCard card : cards) {
            int rawCost = ShopCatalog.getTeamUpgradeCost(card.id(), mockTeam);
            int cost = rawCost < 0 ? -1 : Math.max(1, Math.round(rawCost * priceMult));
            boolean affordable = cost > 0 && diamonds >= cost;
            boolean hovered = card.contains(mouseX, mouseY);

            int bg = hovered ? 0xFF2B2444 : 0xFF1F1A33;
            int border = cost < 0 ? 0xFF666666 : (affordable ? 0xFF4DD0E1 : 0xFFAA3333);
            context.fill(card.x(), card.y(), card.x() + card.w(), card.y() + card.h(), bg);
            context.drawBorder(card.x(), card.y(), card.w(), card.h(), border);

            String levelLabel = getLevelLabel(card.id(), entry);
            context.drawTextWithShadow(textRenderer, card.id().getDisplayName() + " §e" + levelLabel, card.x() + 6, card.y() + 6, 0xFFFFFF);

            String desc = textRenderer.trimToWidth(card.id().getDescription(), card.w() - 12);
            context.drawTextWithShadow(textRenderer, "§7" + desc, card.x() + 6, card.y() + 17, 0xCCCCCC);

            String price = cost < 0 ? "§aMAKS / DOLU" : (cost + " Elmas");
            int priceColor = cost < 0 ? 0xFF66BB6A : (affordable ? 0xFF4DD0E1 : 0xFFFF5555);
            context.drawTextWithShadow(textRenderer, price, card.x() + 6, card.y() + 27, priceColor);
        }
    }

    private TeamState buildClientTeamState() {
        SyncMatchStatePayload.TeamHudEntry entry = ClientMatchState.getSelfTeamEntry();
        TeamState t = new TeamState(entry != null ? entry.color() : com.friendwars.game.TeamColor.RED);
        if (entry != null) {
            t.setSharpnessLevel(entry.sharpnessLevel());
            t.setProtectionLevel(entry.protectionLevel());
            t.setHasteLevel(entry.hasteLevel());
            t.setForgeLevel(entry.forgeLevel());
            t.setHealPoolUnlocked(entry.healPool());
            for (int i = 0; i < entry.trapCount(); i++) {
                t.addTrap(TeamState.TrapType.ALARM);
            }
        }
        return t;
    }

    private String getLevelLabel(ShopCatalog.TeamUpgradeId id, SyncMatchStatePayload.TeamHudEntry e) {
        if (e == null) return "";
        return switch (id) {
            case SHARPNESS -> "[" + e.sharpnessLevel() + "/2]";
            case PROTECTION -> "[" + e.protectionLevel() + "/4]";
            case HASTE -> "[" + e.hasteLevel() + "/2]";
            case FORGE -> "[" + e.forgeLevel() + "/4]";
            case HEAL_POOL -> e.healPool() ? "[AÇIK]" : "[0/1]";
            case TRAP_BLINDNESS, TRAP_FATIGUE, TRAP_ALARM -> "[" + e.trapCount() + "/3]";
        };
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            for (UpgradeCard card : cards) {
                if (card.contains(mouseX, mouseY)) {
                    ClientPlayNetworking.send(new BuyTeamUpgradePayload(card.id()));
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
