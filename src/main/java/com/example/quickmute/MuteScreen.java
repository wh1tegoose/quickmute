package com.example.quickmute;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

public class MuteScreen extends Screen {
    private final String targetPlayer;
    private final MuteConfig config;
    private final String mode;

    private String searchQuery = "";
    private EditBox searchBox;

    private int currentPage = 0;
    private static final int ITEMS_PER_PAGE = 6;

    private MuteConfig.MuteRule customRule = null;
    private EditBox durationInput;

    public MuteScreen(String targetPlayer, MuteConfig config, String mode) {
        super(Component.literal("Наказание: " + targetPlayer));
        this.targetPlayer = targetPlayer;
        this.config = config;
        this.mode = mode;
    }

    private boolean isBanMode() {
        return "ban".equalsIgnoreCase(mode);
    }

    private int getAccentColor() {
        return isBanMode() ? 0xFFFF4D4D : 0xFFFFA726;
    }

    private int getAccentSoftBg() {
        return isBanMode() ? 0x33FF4D4D : 0x33FFA726;
    }

    private List<MuteConfig.MuteRule> getFilteredRules() {
        String q = searchQuery.toLowerCase(Locale.ROOT).trim();
        return config.rules.stream()
                .filter(r -> r.type != null && r.type.equalsIgnoreCase(mode))
                .filter(r -> q.isEmpty()
                        || (r.number != null && r.number.toLowerCase(Locale.ROOT).contains(q))
                        || (r.reason != null && r.reason.toLowerCase(Locale.ROOT).contains(q))
                        || (r.durationLabel != null && r.durationLabel.toLowerCase(Locale.ROOT).contains(q)))
                .collect(Collectors.toList());
    }

    @Override
    protected void init() {
        rebuildUI();
    }

    private void rebuildUI() {
        this.clearWidgets();

        int panelWidth = 410;
        int panelHeight = 292;
        int left = (this.width - panelWidth) / 2;
        int top = (this.height - panelHeight) / 2;

        if (customRule != null) {
            this.durationInput = new EditBox(this.font, left + 40, top + 112, panelWidth - 80, 22, Component.literal("Срок"));
            this.durationInput.setMaxLength(32);
            this.durationInput.setValue(customRule.duration != null ? customRule.duration : "");
            this.addRenderableWidget(this.durationInput);
            this.setInitialFocus(this.durationInput);

            String[] presets = {"1d", "3d", "7d", "14d", "30d", "perm"};
            int presetGap = 6;
            int presetWidth = (panelWidth - 80 - presetGap * (presets.length - 1)) / presets.length;
            for (int i = 0; i < presets.length; i++) {
                String p = presets[i];
                int bx = left + 40 + i * (presetWidth + presetGap);
                this.addRenderableWidget(new NeonNavButton(bx, top + 144, presetWidth, 20, p, true, getAccentColor(), () -> {
                    this.durationInput.setValue(p);
                }));
            }

            this.addRenderableWidget(new NeonNavButton(left + 40, top + 182, 160, 24, "Выдать наказание", true, getAccentColor(), () -> {
                String entered = this.durationInput.getValue().trim();
                if (!entered.isEmpty()) {
                    executePunishment(customRule, entered, entered);
                }
            }));

            this.addRenderableWidget(new NeonNavButton(left + panelWidth - 200, top + 182, 160, 24, "Назад к списку", true, 0xFF777788, () -> {
                this.customRule = null;
                rebuildUI();
            }));

            return;
        }

        this.searchBox = new EditBox(this.font, left + 16, top + 38, panelWidth - 32, 20, Component.literal("Поиск"));
        this.searchBox.setMaxLength(48);
        this.searchBox.setHint(Component.literal("§8Поиск по номеру или причине (например: 2.4 или чит)..."));
        this.searchBox.setValue(this.searchQuery);
        this.searchBox.setResponder(text -> {
            this.searchQuery = text;
            this.currentPage = 0;
            refreshRuleCardsOnly();
        });
        this.addRenderableWidget(this.searchBox);
        this.setInitialFocus(this.searchBox);

        addCardsAndNav(left, top, panelWidth, panelHeight);
    }

    private void refreshRuleCardsOnly() {
        String currentText = this.searchBox != null ? this.searchBox.getValue() : "";
        boolean hadFocus = this.searchBox != null && this.searchBox.isFocused();

        this.clearWidgets();

        int panelWidth = 410;
        int panelHeight = 292;
        int left = (this.width - panelWidth) / 2;
        int top = (this.height - panelHeight) / 2;

        this.searchBox = new EditBox(this.font, left + 16, top + 38, panelWidth - 32, 20, Component.literal("Поиск"));
        this.searchBox.setMaxLength(48);
        this.searchBox.setHint(Component.literal("§8Поиск по номеру или причине (например: 2.4 или чит)..."));
        this.searchBox.setValue(currentText);
        this.searchBox.setResponder(text -> {
            this.searchQuery = text;
            this.currentPage = 0;
            refreshRuleCardsOnly();
        });
        this.addRenderableWidget(this.searchBox);
        if (hadFocus) {
            this.setInitialFocus(this.searchBox);
            this.searchBox.setFocused(true);
        }

        addCardsAndNav(left, top, panelWidth, panelHeight);
    }

    private void addCardsAndNav(int left, int top, int panelWidth, int panelHeight) {
        List<MuteConfig.MuteRule> filtered = getFilteredRules();
        int totalPages = Math.max(1, (int) Math.ceil((double) filtered.size() / ITEMS_PER_PAGE));
        if (currentPage >= totalPages) currentPage = totalPages - 1;
        if (currentPage < 0) currentPage = 0;

        int listTop = top + 66;
        int cardHeight = 24;
        int spacing = 4;
        int startIndex = currentPage * ITEMS_PER_PAGE;

        for (int i = 0; i < ITEMS_PER_PAGE; i++) {
            int ruleIndex = startIndex + i;
            if (ruleIndex >= filtered.size()) break;

            MuteConfig.MuteRule rule = filtered.get(ruleIndex);
            this.addRenderableWidget(new RuleCardWidget(
                    left + 16,
                    listTop + i * (cardHeight + spacing),
                    panelWidth - 32,
                    cardHeight,
                    rule,
                    getAccentColor(),
                    getAccentSoftBg(),
                    () -> {
                        if (rule.customTime) {
                            this.customRule = rule;
                            rebuildUI();
                        } else {
                            executePunishment(rule, rule.duration, rule.durationLabel);
                        }
                    }
            ));
        }

        int navY = top + panelHeight - 54;
        boolean hasPrev = currentPage > 0;
        boolean hasNext = currentPage < totalPages - 1;

        this.addRenderableWidget(new NeonNavButton(left + 16, navY, 85, 20, "< Назад", hasPrev, getAccentColor(), () -> {
            if (currentPage > 0) {
                currentPage--;
                refreshRuleCardsOnly();
            }
        }));

        this.addRenderableWidget(new NeonNavButton(left + panelWidth - 101, navY, 85, 20, "Вперёд >", hasNext, getAccentColor(), () -> {
            if (currentPage < totalPages - 1) {
                currentPage++;
                refreshRuleCardsOnly();
            }
        }));

        this.addRenderableWidget(new NeonNavButton(left + panelWidth / 2 - 55, top + panelHeight - 28, 110, 20, "Закрыть", true, 0xFF777788, this::onClose));
    }

    private void executePunishment(MuteConfig.MuteRule rule, String finalDuration, String finalDurationLabel) {
        Minecraft client = Minecraft.getInstance();
        this.onClose();

        if (client.player != null && client.getConnection() != null) {
            String defaultCmd = isBanMode()
                    ? "ban {player} {duration} {number} {reason}"
                    : "mute {player} {duration} {number} {reason}";

            String template = (rule.command != null && !rule.command.isEmpty()) ? rule.command : defaultCmd;

            String cmd = template
                    .replace("{player}", targetPlayer)
                    .replace("{duration}", finalDuration)
                    .replace("{reason}", rule.reason)
                    .replace("{number}", rule.number)
                    .replaceAll("\\s+", " ")
                    .trim();

            if (cmd.startsWith("/")) {
                cmd = cmd.substring(1);
            }
            client.getConnection().sendCommand(cmd);

            PunishmentHistory.add(
                    isBanMode() ? "ban" : "mute",
                    targetPlayer,
                    rule.number,
                    finalDurationLabel,
                    rule.reason
            );

            String feedback = config.localChatFormat
                    .replace("{player}", targetPlayer)
                    .replace("{durationLabel}", finalDurationLabel)
                    .replace("{reason}", rule.reason)
                    .replace("{number}", rule.number);

            client.player.sendSystemMessage(Component.literal(feedback));
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        int panelWidth = 410;
        int panelHeight = 292;
        int left = (this.width - panelWidth) / 2;
        int top = (this.height - panelHeight) / 2;
        int accent = getAccentColor();

        graphics.fill(left - 2, top - 2, left + panelWidth + 2, top + panelHeight + 2, (accent & 0x00FFFFFF) | 0x22000000);
        graphics.fill(left, top, left + panelWidth, top + panelHeight, 0xE6121318);
        graphics.outline(left, top, panelWidth, panelHeight, (accent & 0x00FFFFFF) | 0xAA000000);

        graphics.fill(left + 1, top + 1, left + panelWidth - 1, top + 30, 0xFF191B22);
        graphics.fill(left + 1, top + 30, left + panelWidth - 1, top + 31, accent);

        if (customRule != null) {
            String badge = isBanMode() ? "§c[БАН]" : "§6[МУТ]";
            graphics.centeredText(this.font, badge + " §fНаказание игрока: §e" + targetPlayer, this.width / 2, top + 11, 0xFFFFFFFF);
            graphics.centeredText(this.font, "§7Пункт §f" + customRule.number + " §8— §f" + customRule.reason, this.width / 2, top + 52, 0xFFFFFFFF);
            graphics.centeredText(this.font, "§7Укажите срок (нажмите кнопку ниже или введите вручную):", this.width / 2, top + 92, 0xFFFFFFFF);
        } else {
            String badge = isBanMode() ? "§c[БАН]" : "§6[МУТ]";
            graphics.centeredText(this.font, badge + " §fВыбор наказания для §e" + targetPlayer, this.width / 2, top + 11, 0xFFFFFFFF);

            List<MuteConfig.MuteRule> filtered = getFilteredRules();
            if (filtered.isEmpty()) {
                graphics.centeredText(this.font, "§7Ничего не найдено по запросу «§f" + searchQuery + "§7»", this.width / 2, top + 135, 0xFFFFFFFF);
            }

            int totalPages = Math.max(1, (int) Math.ceil((double) filtered.size() / ITEMS_PER_PAGE));
            String pageText = "§7Стр. §f" + (currentPage + 1) + " §7/ §f" + totalPages;
            graphics.centeredText(this.font, pageText, this.width / 2, top + panelHeight - 48, 0xFFFFFFFF);
        }

        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private class RuleCardWidget extends AbstractWidget {
        private final MuteConfig.MuteRule rule;
        private final int accent;
        private final int accentSoft;
        private final Runnable onPress;

        public RuleCardWidget(int x, int y, int width, int height, MuteConfig.MuteRule rule, int accent, int accentSoft, Runnable onPress) {
            super(x, y, width, height, Component.literal(rule.reason));
            this.rule = rule;
            this.accent = accent;
            this.accentSoft = accentSoft;
            this.onPress = onPress;
        }

        @Override
        protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
            boolean hovered = this.isHovered();
            int shift = hovered ? 3 : 0;
            int x = this.getX() + shift;
            int y = this.getY();
            int w = this.getWidth() - shift;
            int h = this.getHeight();

            int bg = hovered ? 0xFF232631 : 0xFF191B22;
            int border = hovered ? accent : 0xFF2E3240;

            graphics.fill(x, y, x + w, y + h, bg);
            graphics.outline(x, y, w, h, border);
            graphics.fill(x, y, x + 3, y + h, accent);

            String numText = rule.number;
            int numWidth = Math.max(28, font.width(numText) + 8);
            graphics.fill(x + 7, y + 4, x + 7 + numWidth, y + h - 4, accentSoft);
            graphics.centeredText(font, numText, x + 7 + numWidth / 2, y + 8, accent);

            String durText = rule.durationLabel;
            int durWidth = font.width(durText) + 10;
            int durX = x + w - durWidth - 6;
            graphics.fill(durX, y + 4, durX + durWidth, y + h - 4, 0xFF121318);
            graphics.outline(durX, y + 4, durWidth, h - 8, hovered ? accent : 0xFF3A3E4E);
            graphics.centeredText(font, durText, durX + durWidth / 2, y + 8, hovered ? 0xFFFFFFFF : 0xFFCCCCCC);

            int textStartX = x + 13 + numWidth;
            int maxReasonWidth = durX - textStartX - 6;
            String reason = rule.reason;
            if (font.width(reason) > maxReasonWidth && maxReasonWidth > 15) {
                while (font.width(reason + "...") > maxReasonWidth && reason.length() > 1) {
                    reason = reason.substring(0, reason.length() - 1);
                }
                reason = reason + "...";
            }
            graphics.text(font, reason, textStartX, y + 8, hovered ? 0xFFFFFFFF : 0xFFE0E0E0, false);
        }

        @Override
        public void onClick(MouseButtonEvent event, boolean doubleClick) {
            this.onPress.run();
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
        }
    }

    private class NeonNavButton extends AbstractWidget {
        private final String label;
        private final boolean enabled;
        private final int accent;
        private final Runnable onPress;

        public NeonNavButton(int x, int y, int width, int height, String label, boolean enabled, int accent, Runnable onPress) {
            super(x, y, width, height, Component.literal(label));
            this.label = label;
            this.enabled = enabled;
            this.accent = accent;
            this.onPress = onPress;
        }

        @Override
        protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
            boolean hovered = this.enabled && this.isHovered();
            int x = this.getX();
            int y = this.getY();
            int w = this.getWidth();
            int h = this.getHeight();

            int bg = !this.enabled ? 0xFF14151A : (hovered ? 0xFF262936 : 0xFF1B1D26);
            int border = !this.enabled ? 0xFF23252E : (hovered ? accent : 0xFF383C4D);
            int textColor = !this.enabled ? 0xFF555866 : (hovered ? 0xFFFFFFFF : 0xFFD8D8E0);

            graphics.fill(x, y, x + w, y + h, bg);
            graphics.outline(x, y, w, h, border);
            graphics.centeredText(font, label, x + w / 2, y + (h - 8) / 2, textColor);
        }

        @Override
        public void onClick(MouseButtonEvent event, boolean doubleClick) {
            if (this.enabled) {
                this.onPress.run();
            }
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
        }
    }
}
