package com.friendwars.client.screen;

import com.friendwars.client.ClientMatchState;
import com.friendwars.game.IslandStyle;
import com.friendwars.game.MatchConfig;
import com.friendwars.game.SpecialGameMode;
import com.friendwars.game.TeamColor;
import com.friendwars.game.TeamMode;
import com.friendwars.game.TeamModifier;
import com.friendwars.map.MapTheme;
import com.friendwars.network.SelectTeamPayload;
import com.friendwars.network.UpdateMatchConfigPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/**
 * 4-Tab Interactive Host & Lobby Configurator Screen:
 * - Tab 0: 16 Maps + Island Style (Solo Compact / Standard / Mega) + Team Mode + Team Join
 * - Tab 1: 12 Special Game Modes (Rush, Low Gravity, Overdrive, One Hit, Tank, Fireball, No Beds, Lucky, Knockback, Emerald Frenzy, Vampiric)
 * - Tab 2: Deep Physics, Combat, Economy, Bed Timer & Starting Resource Configurator
 * - Tab 3: Per-Team Customizer (Resource Multiplier, Emerald Forge, Bonus Hearts, Starting Upgrades & Gear)
 */
public class MatchConfigScreen extends Screen {
    private final MatchConfig draft;
    private int activeTab = 0; // 0=Maps, 1=12 Special Modes, 2=Advanced Rules, 3=Team Boosts
    private TeamColor editingTeam = TeamColor.RED;

    public MatchConfigScreen() {
        super(Text.translatable("screen.friendwars.match_config"));
        this.draft = ClientMatchState.get().config().copy();
    }

    @Override
    protected void init() {
        clearChildren();
        int panelW = 416;
        int panelH = 248;
        int left = (width - panelW) / 2;
        int top = (height - panelH) / 2;

        // 4 Top Navigation Tabs
        String[] tabNames = {"16 Harita", "12 Özel Mod", "Gelişmiş Ayar", "Takım Güçleri"};
        int tabW = 97;
        for (int i = 0; i < tabNames.length; i++) {
            int tabIdx = i;
            String prefix = (activeTab == i) ? "§e▶ " : "§7";
            addDrawableChild(ButtonWidget.builder(Text.literal(prefix + tabNames[i]), btn -> {
                activeTab = tabIdx;
                init();
            }).dimensions(left + 8 + i * (tabW + 4), top + 22, tabW, 18).build());
        }

        switch (activeTab) {
            case 0 -> buildMapsTab(left, top);
            case 1 -> buildSpecialModesTab(left, top);
            case 2 -> buildAdvancedRulesTab(left, top);
            default -> buildTeamModifierTab(left, top);
        }

        // Bottom Action Bar
        addDrawableChild(ButtonWidget.builder(Text.literal("§aAyarları Kaydet"), btn -> {
            ClientPlayNetworking.send(new UpdateMatchConfigPayload(draft.copy(), false));
            close();
        }).dimensions(left + 8, top + panelH - 24, 124, 18).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("§6§lKaydet & Maçı Başlat!"), btn -> {
            ClientPlayNetworking.send(new UpdateMatchConfigPayload(draft.copy(), true));
            close();
        }).dimensions(left + 138, top + panelH - 24, 180, 18).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Kapat"), btn -> close())
                .dimensions(left + 324, top + panelH - 24, 84, 18).build());
    }

    private void buildMapsTab(int left, int top) {
        MapTheme[] themes = MapTheme.values();
        int btnW = 97;
        int btnH = 19;
        for (int i = 0; i < themes.length; i++) {
            MapTheme theme = themes[i];
            int col = i % 4;
            int row = i / 4;
            int bx = left + 8 + col * (btnW + 4);
            int by = top + 48 + row * (btnH + 3);
            boolean selected = !draft.isRandomMap() && draft.getSelectedTheme() == theme;
            String label = (selected ? "§e★ " : "") + trim(theme.getDisplayName(), 13);
            addDrawableChild(ButtonWidget.builder(Text.literal(label), btn -> {
                draft.setRandomMap(false);
                draft.setSelectedTheme(theme);
                init();
            }).dimensions(bx, by, btnW, btnH).build());
        }

        int controlsY = top + 140;

        addDrawableChild(ButtonWidget.builder(
                Text.literal("Rastgele: " + (draft.isRandomMap() ? "§aAÇIK" : "§7KAPALI")),
                btn -> {
                    draft.setRandomMap(!draft.isRandomMap());
                    init();
                }).dimensions(left + 8, controlsY, 108, 18).build());

        addDrawableChild(ButtonWidget.builder(
                Text.literal("Mod: §b" + trim(draft.getTeamMode().getDisplayName(), 11)),
                btn -> {
                    TeamMode[] modes = TeamMode.values();
                    draft.setTeamMode(modes[(draft.getTeamMode().ordinal() + 1) % modes.length]);
                    init();
                }).dimensions(left + 120, controlsY, 134, 18).build());

        addDrawableChild(ButtonWidget.builder(
                Text.literal("Ada: §a" + trim(draft.getIslandStyle().getDisplayName(), 13)),
                btn -> {
                    IslandStyle[] styles = IslandStyle.values();
                    draft.setIslandStyle(styles[(draft.getIslandStyle().ordinal() + 1) % styles.length]);
                    init();
                }).dimensions(left + 258, controlsY, 150, 18).build());

        // Quick Team Join row
        int joinY = top + 190;
        TeamColor[] colors = TeamColor.values();
        int tcW = 48;
        for (int i = 0; i < colors.length; i++) {
            TeamColor tc = colors[i];
            addDrawableChild(ButtonWidget.builder(Text.literal(tc.getShortTag() + ":" + trim(tc.getDisplayName(), 4)), btn ->
                    ClientPlayNetworking.send(new SelectTeamPayload(tc))
            ).dimensions(left + 8 + i * (tcW + 2), joinY, tcW, 18).build());
        }
    }

    private void buildSpecialModesTab(int left, int top) {
        SpecialGameMode[] modes = SpecialGameMode.values();
        int btnW = 97;
        int btnH = 26;
        for (int i = 0; i < modes.length; i++) {
            SpecialGameMode mode = modes[i];
            int col = i % 4;
            int row = i / 4;
            int bx = left + 8 + col * (btnW + 4);
            int by = top + 50 + row * (btnH + 6);
            boolean selected = draft.getSpecialMode() == mode;
            String label = (selected ? "§e★ " : "") + trim(mode.getShortName(), 12);
            addDrawableChild(ButtonWidget.builder(Text.literal(label), btn -> {
                draft.applySpecialModePreset(mode);
                init();
            }).dimensions(bx, by, btnW, btnH).build());
        }

        // Quick jump to fine-tune the chosen special mode
        addDrawableChild(ButtonWidget.builder(Text.literal("§bBu Modun Kurallarını Özelleştir →"), btn -> {
            activeTab = 2;
            init();
        }).dimensions(left + 8, top + 194, 210, 18).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("§7Klasik Ayarlara Sıfırla"), btn -> {
            draft.applySpecialModePreset(SpecialGameMode.CLASSIC);
            init();
        }).dimensions(left + 224, top + 194, 184, 18).build());
    }

    private void buildAdvancedRulesTab(int left, int top) {
        int col1X = left + 8;
        int col2X = left + 212;
        int y0 = top + 48;
        int step = 22;

        // Row 0: Max Health & Gravity
        addStepper(col1X, y0, "Can: §c" + draft.getMaxHealth() + " HP",
                () -> draft.setMaxHealth(draft.getMaxHealth() - 2),
                () -> draft.setMaxHealth(draft.getMaxHealth() + 2));

        addStepper(col2X, y0, String.format("Yerçekimi: §b%.2fx", draft.getGravityMultiplier()),
                () -> draft.setGravityMultiplier(roundQuarter(draft.getGravityMultiplier() - 0.15f)),
                () -> draft.setGravityMultiplier(roundQuarter(draft.getGravityMultiplier() + 0.15f)));

        // Row 1: Speed & Knockback
        addStepper(col1X, y0 + step, String.format("Hız: §a%.2fx", draft.getSpeedMultiplier()),
                () -> draft.setSpeedMultiplier(roundQuarter(draft.getSpeedMultiplier() - 0.15f)),
                () -> draft.setSpeedMultiplier(roundQuarter(draft.getSpeedMultiplier() + 0.15f)));

        addStepper(col2X, y0 + step, String.format("Savurma: §e%.2fx", draft.getKnockbackMultiplier()),
                () -> draft.setKnockbackMultiplier(roundQuarter(draft.getKnockbackMultiplier() - 0.25f)),
                () -> draft.setKnockbackMultiplier(roundQuarter(draft.getKnockbackMultiplier() + 0.25f)));

        // Row 2: Global Generator Speed & Shop Price Multiplier
        addStepper(col1X, y0 + step * 2, String.format("Jeneratör: §d%.1fx", draft.getGlobalGeneratorMultiplier()),
                () -> draft.setGlobalGeneratorMultiplier(roundHalf(draft.getGlobalGeneratorMultiplier() - 0.5f)),
                () -> draft.setGlobalGeneratorMultiplier(roundHalf(draft.getGlobalGeneratorMultiplier() + 0.5f)));

        addStepper(col2X, y0 + step * 2, String.format("Mağaza Fiyat: §6%.2fx", draft.getShopPriceMultiplier()),
                () -> draft.setShopPriceMultiplier(roundQuarter(draft.getShopPriceMultiplier() - 0.25f)),
                () -> draft.setShopPriceMultiplier(roundQuarter(draft.getShopPriceMultiplier() + 0.25f)));

        // Row 3: Respawn Delay & Auto Bed Destroy Timer
        addStepper(col1X, y0 + step * 3, "Doğuş Süresi: §f" + draft.getRespawnDelaySeconds() + "sn",
                () -> draft.setRespawnDelaySeconds(draft.getRespawnDelaySeconds() - 1),
                () -> draft.setRespawnDelaySeconds(draft.getRespawnDelaySeconds() + 1));

        String bedTimerLabel = draft.getBedAutoDestroyMinutes() <= 0
                ? "Yatak Yok Olma: §7Kapalı"
                : "Yatak Yok Olma: §c" + draft.getBedAutoDestroyMinutes() + "dk";
        addStepper(col2X, y0 + step * 3, bedTimerLabel,
                () -> draft.setBedAutoDestroyMinutes(draft.getBedAutoDestroyMinutes() <= 5 ? 0 : draft.getBedAutoDestroyMinutes() - 5),
                () -> draft.setBedAutoDestroyMinutes(draft.getBedAutoDestroyMinutes() == 0 ? 5 : draft.getBedAutoDestroyMinutes() + 5));

        // Row 4: Boolean Gameplay Toggles (4 toggles in 2 rows)
        addDrawableChild(ButtonWidget.builder(
                Text.literal("Düşme Hasarı: " + (draft.isFallDamageEnabled() ? "§aAÇIK" : "§cKAPALI")),
                btn -> { draft.setFallDamageEnabled(!draft.isFallDamageEnabled()); init(); }
        ).dimensions(col1X, y0 + step * 4, 196, 18).build());

        addDrawableChild(ButtonWidget.builder(
                Text.literal("Ölünce Eşya Koru: " + (draft.isKeepInventoryOnDeath() ? "§aAÇIK" : "§7KAPALI")),
                btn -> { draft.setKeepInventoryOnDeath(!draft.isKeepInventoryOnDeath()); init(); }
        ).dimensions(col2X, y0 + step * 4, 196, 18).build());

        addDrawableChild(ButtonWidget.builder(
                Text.literal("Oto Yatak Savunma: " + (draft.isAutoBedDefense() ? "§aAÇIK" : "§7KAPALI")),
                btn -> { draft.setAutoBedDefense(!draft.isAutoBedDefense()); init(); }
        ).dimensions(col1X, y0 + step * 5, 196, 18).build());

        addDrawableChild(ButtonWidget.builder(
                Text.literal("Tek Kişi Pratik: " + (draft.isAllowSoloPractice() ? "§aAÇIK" : "§cKAPALI")),
                btn -> { draft.setAllowSoloPractice(!draft.isAllowSoloPractice()); init(); }
        ).dimensions(col2X, y0 + step * 5, 196, 18).build());

        // Row 6: Starting Resources
        addDrawableChild(ButtonWidget.builder(
                Text.literal("Başlangıç Yün: §f" + draft.getStartingWoolCount()),
                btn -> {
                    int next = switch (draft.getStartingWoolCount()) {
                        case 0 -> 16;
                        case 16 -> 32;
                        case 32 -> 64;
                        default -> 0;
                    };
                    draft.setStartingWoolCount(next);
                    init();
                }
        ).dimensions(col1X, y0 + step * 6, 128, 18).build());

        addDrawableChild(ButtonWidget.builder(
                Text.literal("Başl. Demir: §f" + draft.getStartingIronCount()),
                btn -> {
                    int next = switch (draft.getStartingIronCount()) {
                        case 0 -> 8;
                        case 8 -> 16;
                        case 16 -> 32;
                        default -> 0;
                    };
                    draft.setStartingIronCount(next);
                    init();
                }
        ).dimensions(col1X + 134, y0 + step * 6, 130, 18).build());

        addDrawableChild(ButtonWidget.builder(
                Text.literal("Başl. Altın: §6" + draft.getStartingGoldCount()),
                btn -> {
                    int next = switch (draft.getStartingGoldCount()) {
                        case 0 -> 4;
                        case 4 -> 8;
                        case 8 -> 16;
                        default -> 0;
                    };
                    draft.setStartingGoldCount(next);
                    init();
                }
        ).dimensions(col1X + 270, y0 + step * 6, 130, 18).build());
    }

    private void addStepper(int x, int y, String centerLabel, Runnable onMinus, Runnable onPlus) {
        addDrawableChild(ButtonWidget.builder(Text.literal("-"), btn -> {
            onMinus.run();
            init();
        }).dimensions(x, y, 22, 18).build());

        ButtonWidget mid = ButtonWidget.builder(Text.literal(centerLabel), btn -> {})
                .dimensions(x + 24, y, 148, 18).build();
        mid.active = false;
        addDrawableChild(mid);

        addDrawableChild(ButtonWidget.builder(Text.literal("+"), btn -> {
            onPlus.run();
            init();
        }).dimensions(x + 174, y, 22, 18).build());
    }

    private void buildTeamModifierTab(int left, int top) {
        TeamColor[] colors = TeamColor.values();
        int tW = 48;
        for (int i = 0; i < colors.length; i++) {
            TeamColor tc = colors[i];
            boolean sel = tc == editingTeam;
            boolean hasMod = draft.getTeamModifier(tc).hasAnyCustomModifier();
            String label = (sel ? "§e[" : "") + trim(tc.getDisplayName(), 4) + (hasMod ? "*" : "") + (sel ? "]" : "");
            addDrawableChild(ButtonWidget.builder(Text.literal(label), btn -> {
                editingTeam = tc;
                init();
            }).dimensions(left + 8 + i * (tW + 2), top + 46, tW, 18).build());
        }

        TeamModifier mod = draft.getTeamModifier(editingTeam);
        int col1 = left + 8;
        int col2 = left + 212;
        int r1 = top + 82;
        int step = 22;

        addStepper(col1, r1, String.format("Kaynak: §e%.1fx", mod.getResourceMultiplier()),
                () -> mod.setResourceMultiplier(roundHalf(mod.getResourceMultiplier() - 0.5f)),
                () -> mod.setResourceMultiplier(roundHalf(mod.getResourceMultiplier() + 0.5f)));

        addStepper(col2, r1, "Ekstra Kalp: §c+" + mod.getBonusHearts(),
                () -> mod.setBonusHearts(mod.getBonusHearts() - 1),
                () -> mod.setBonusHearts(mod.getBonusHearts() + 1));

        addDrawableChild(ButtonWidget.builder(
                Text.literal("Fırından Zümrüt: " + (mod.isForgeSpawnsEmerald() ? "§aAÇIK" : "§cKAPALI")),
                btn -> { mod.setForgeSpawnsEmerald(!mod.isForgeSpawnsEmerald()); init(); }
        ).dimensions(col1, r1 + step, 196, 18).build());

        addDrawableChild(ButtonWidget.builder(
                Text.literal("İyileştirme Havuzu: " + (mod.isStartingHealPool() ? "§aAÇIK" : "§cKAPALI")),
                btn -> { mod.setStartingHealPool(!mod.isStartingHealPool()); init(); }
        ).dimensions(col2, r1 + step, 196, 18).build());

        addDrawableChild(ButtonWidget.builder(
                Text.literal("Başl. Keskinlik: §eSv." + mod.getStartingSharpness()),
                btn -> { mod.setStartingSharpness((mod.getStartingSharpness() + 1) % 3); init(); }
        ).dimensions(col1, r1 + step * 2, 196, 18).build());

        addDrawableChild(ButtonWidget.builder(
                Text.literal("Başl. Koruma: §eSv." + mod.getStartingProtection()),
                btn -> { mod.setStartingProtection((mod.getStartingProtection() + 1) % 5); init(); }
        ).dimensions(col2, r1 + step * 2, 196, 18).build());

        addDrawableChild(ButtonWidget.builder(
                Text.literal("Başl. Acele: §eSv." + mod.getStartingHaste()),
                btn -> { mod.setStartingHaste((mod.getStartingHaste() + 1) % 3); init(); }
        ).dimensions(col1, r1 + step * 3, 196, 18).build());

        addDrawableChild(ButtonWidget.builder(
                Text.literal("Demir Zırh: " + (mod.isStartWithIronArmor() ? "§aEVET" : "§7HAYIR")),
                btn -> { mod.setStartWithIronArmor(!mod.isStartWithIronArmor()); init(); }
        ).dimensions(col2, r1 + step * 3, 196, 18).build());

        addDrawableChild(ButtonWidget.builder(
                Text.literal("Başl. Aletler: " + (mod.isStartWithTools() ? "§aEVET" : "§7HAYIR")),
                btn -> { mod.setStartWithTools(!mod.isStartWithTools()); init(); }
        ).dimensions(col1, r1 + step * 4, 128, 18).build());

        addDrawableChild(ButtonWidget.builder(
                Text.literal("Ateş Topu: " + (mod.isStartWithFireball() ? "§aEVET" : "§7HAYIR")),
                btn -> { mod.setStartWithFireball(!mod.isStartWithFireball()); init(); }
        ).dimensions(col1 + 134, r1 + step * 4, 130, 18).build());

        addDrawableChild(ButtonWidget.builder(
                Text.literal("Köprü Yum.: " + (mod.isStartWithBridgeEgg() ? "§aEVET" : "§7HAYIR")),
                btn -> { mod.setStartWithBridgeEgg(!mod.isStartWithBridgeEgg()); init(); }
        ).dimensions(col1 + 270, r1 + step * 4, 130, 18).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("§cBu Takımı Sıfırla"), btn -> {
            draft.getTeamModifiers().put(editingTeam, new TeamModifier());
            init();
        }).dimensions(col2 + 66, r1 + step * 5, 130, 18).build());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context, mouseX, mouseY, delta);
        int panelW = 416;
        int panelH = 248;
        int left = (width - panelW) / 2;
        int top = (height - panelH) / 2;

        context.fill(left, top, left + panelW, top + panelH, 0xEC111521);
        context.fill(left, top, left + panelW, top + 2, draft.getSpecialMode().getAccentColor());

        context.drawTextWithShadow(textRenderer, "§6§lFRIENDWARS MAÇ YAPILANDIRMASI", left + 8, top + 7, 0xFFFFFF);
        String badge = "§d" + draft.getSpecialMode().getShortName() + " §8| §a" + draft.resolveIslandStyle().getDisplayName();
        context.drawTextWithShadow(textRenderer, badge, left + panelW - textRenderer.getWidth(badge) - 8, top + 7, 0xFFFFFF);

        super.render(context, mouseX, mouseY, delta);

        if (activeTab == 0) {
            MapTheme theme = draft.getSelectedTheme();
            String desc = draft.isRandomMap()
                    ? "§eRastgele: 16 özel temalı haritadan biri otomatik seçilecek."
                    : "§b" + theme.getDisplayName() + "§7 — " + theme.getDescription();
            context.drawTextWithShadow(textRenderer, desc, left + 10, top + 166, 0xFFFFFF);
            context.drawTextWithShadow(textRenderer, "§7Hızlı Takım Seç:", left + 10, top + 179, 0xAAAAAA);
        } else if (activeTab == 1) {
            SpecialGameMode sm = draft.getSpecialMode();
            context.fill(left + 8, top + 150, left + panelW - 8, top + 188, 0xAA192033);
            context.fill(left + 8, top + 150, left + 12, top + 188, sm.getAccentColor());
            context.drawTextWithShadow(textRenderer, "§l" + sm.getDisplayName(), left + 18, top + 156, sm.getAccentColor());
            context.drawTextWithShadow(textRenderer, "§f" + textRenderer.trimToWidth(sm.getDescription(), panelW - 30), left + 18, top + 170, 0xFFFFFF);
        } else if (activeTab == 3) {
            context.fill(left + 8, top + 69, left + 16, top + 77, editingTeam.getArgbColor());
            String head = "§l" + editingTeam.getDisplayName() + " Takımı — "
                    + String.format("§7Toplam Kaynak: §e%.1fx", draft.getEffectiveResourceMultiplier(editingTeam));
            context.drawTextWithShadow(textRenderer, head, left + 20, top + 69, editingTeam.getArgbColor());
        }
    }

    private float roundHalf(float v) {
        return Math.round(v * 2.0f) / 2.0f;
    }

    private float roundQuarter(float v) {
        return Math.round(v * 20.0f) / 20.0f;
    }

    private String trim(String text, int max) {
        return text.length() <= max ? text : text.substring(0, max - 1) + ".";
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
