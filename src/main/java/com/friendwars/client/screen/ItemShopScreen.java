package com.friendwars.client.screen;

import com.friendwars.bedwars.ShopCatalog;
import com.friendwars.client.ClientMatchState;
import com.friendwars.game.PlayerMatchData;
import com.friendwars.network.BuyShopItemPayload;
import com.friendwars.network.SyncMatchStatePayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

public class ItemShopScreen extends Screen {
    private ShopCatalog.ShopCategory activeCategory = ShopCatalog.ShopCategory.QUICK_BUY;
    private final List<CardRect> itemCards = new ArrayList<>();

    private record CardRect(int x, int y, int w, int h, ShopCatalog.ShopEntry entry) {
        boolean contains(double mx, double my) {
            return mx >= x && mx <= x + w && my >= y && my <= y + h;
        }
    }

    public ItemShopScreen() {
        super(Text.translatable("screen.friendwars.item_shop"));
    }

    @Override
    protected void init() {
        clearChildren();
        int panelW = 360;
        int panelH = 224;
        int left = (width - panelW) / 2;
        int top = (height - panelH) / 2;

        // Category tabs (2 rows of 4 buttons for clean fit)
        ShopCatalog.ShopCategory[] cats = ShopCatalog.ShopCategory.values();
        int tabW = 84;
        for (int i = 0; i < cats.length; i++) {
            ShopCatalog.ShopCategory cat = cats[i];
            int row = i / 4;
            int col = i % 4;
            int bx = left + 8 + col * (tabW + 3);
            int by = top + 24 + row * 21;
            String label = (cat == activeCategory ? "§e▶ " : "§7") + cat.getDisplayName();
            addDrawableChild(ButtonWidget.builder(Text.literal(label), btn -> {
                activeCategory = cat;
                rebuildCards(left, top);
                init();
            }).dimensions(bx, by, tabW, 18).build());
        }

        // Close button
        addDrawableChild(ButtonWidget.builder(Text.literal("Kapat"), btn -> close())
                .dimensions(left + panelW - 58, top + panelH - 22, 50, 16).build());

        rebuildCards(left, top);
    }

    private void rebuildCards(int left, int top) {
        itemCards.clear();
        List<ShopCatalog.ShopEntry> entries = ShopCatalog.getEntries(activeCategory);
        int cols = 4;
        int cardW = 82;
        int cardH = 38;
        int startX = left + 10;
        int startY = top + 72;
        for (int i = 0; i < entries.size() && i < 12; i++) {
            int col = i % cols;
            int row = i / cols;
            int cx = startX + col * (cardW + 4);
            int cy = startY + row * (cardH + 4);
            itemCards.add(new CardRect(cx, cy, cardW, cardH, entries.get(i)));
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context, mouseX, mouseY, delta);

        int panelW = 360;
        int panelH = 224;
        int left = (width - panelW) / 2;
        int top = (height - panelH) / 2;

        context.fill(left, top, left + panelW, top + panelH, 0xE6141824);
        context.fill(left, top, left + panelW, top + 2, 0xFF00D2FF);

        context.drawTextWithShadow(textRenderer, "§b§lBEDWARS EŞYA MAĞAZASI", left + 10, top + 8, 0xFFFFFF);

        // Player currency summary
        int iron = ClientMatchState.countItem(client != null ? client.player : null, Items.IRON_INGOT);
        int gold = ClientMatchState.countItem(client != null ? client.player : null, Items.GOLD_INGOT);
        int emerald = ClientMatchState.countItem(client != null ? client.player : null, Items.EMERALD);
        String wallet = "§fDemir: " + iron + "  §6Altın: " + gold + "  §aZümrüt: " + emerald;
        context.drawTextWithShadow(textRenderer, wallet, left + panelW - textRenderer.getWidth(wallet) - 10, top + 8, 0xFFFFFF);

        super.render(context, mouseX, mouseY, delta);

        // Render clickable item cards
        PlayerMatchData mockData = buildClientPlayerData();
        float priceMult = ClientMatchState.get().config().getShopPriceMultiplier();
        for (CardRect card : itemCards) {
            ShopCatalog.ShopEntry entry = card.entry();
            int cost = ShopCatalog.getEffectiveCost(entry, mockData, priceMult);
            ShopCatalog.Currency currency = ShopCatalog.getEffectiveCurrency(entry, mockData);
            int have = ClientMatchState.countItem(client != null ? client.player : null, currency.getItem());
            boolean affordable = cost > 0 && have >= cost;
            boolean hovered = card.contains(mouseX, mouseY);

            int bg = hovered ? 0xFF28324A : 0xFF1D2436;
            int border = cost < 0 ? 0xFF555555 : (affordable ? 0xFF34C759 : 0xFFAA3333);
            context.fill(card.x(), card.y(), card.x() + card.w(), card.y() + card.h(), bg);
            context.drawBorder(card.x(), card.y(), card.w(), card.h(), border);

            context.drawItem(new ItemStack(entry.icon()), card.x() + 4, card.y() + 10);

            String shortName = entry.displayName();
            if (textRenderer.getWidth(shortName) > 56) {
                shortName = textRenderer.trimToWidth(shortName, 54) + "..";
            }
            context.drawTextWithShadow(textRenderer, shortName, card.x() + 23, card.y() + 7, 0xFFFFFF);

            String priceStr = cost < 0 ? "§7MAKS" : (cost + " " + currency.getDisplayName());
            int priceColor = cost < 0 ? 0xFF888888 : (affordable ? currency.getColor() : 0xFFFF5555);
            context.drawTextWithShadow(textRenderer, priceStr, card.x() + 23, card.y() + 21, priceColor);
        }
    }

    private PlayerMatchData buildClientPlayerData() {
        SyncMatchStatePayload s = ClientMatchState.get();
        PlayerMatchData d = new PlayerMatchData(client != null && client.player != null ? client.player.getUuid() : java.util.UUID.randomUUID());
        d.setPickaxeTier(s.pickaxeTier());
        d.setAxeTier(s.axeTier());
        d.setHasShears(s.hasShears());
        return d;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            for (CardRect card : itemCards) {
                if (card.contains(mouseX, mouseY)) {
                    ClientPlayNetworking.send(new BuyShopItemPayload(card.entry().id()));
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
