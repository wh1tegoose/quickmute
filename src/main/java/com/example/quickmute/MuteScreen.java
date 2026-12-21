package com.example.quickmute;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

public class MuteScreen extends Screen {
    private final String targetPlayer;
    private final MuteConfig config;
    private final String mode; // "mute" или "ban"

    private String searchQuery = "";
    private EditBox searchBox;

    private int currentPage = 0;
    private static final int ITEMS_PER_PAGE = 6;

    // Окно ручного ввода срока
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

        // --- РЕЖИМ РУЧНОГО ВВОДА СРОКА ---
        if (customRule != null) {
            this.durationInput = new EditBox(this.font, left + 40, top + 112, panelWidth - 80, 22, Component.literal("Срок"));
            this.durationInput.setMaxLength(32);
            this.durationInput.setValue(customRule.duration != null ? customRule.duration : "");
            this.addRenderableWidget(this.durationInput);
            this.setInitialFocus(this.durationInput);

            // Быстрые кнопки срока в 1 клик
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

            // Кнопка подтверждения и кнопка возврата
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

        // --- РЕЖИМ СПИСКА ПРАВИЛ С ПОИСКОМ И СТРАНИЦАМИ ---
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
