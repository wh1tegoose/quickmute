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

public class RulesManagerScreen extends Screen {
    private final MuteConfig config;
    private String searchQuery = "";
    private String typeFilter = "all"; // "all", "mute", "ban"
    private EditBox searchBox;
    private int currentPage = 0;
    private static final int ITEMS_PER_PAGE = 6;

    public RulesManagerScreen(MuteConfig config) {
        super(Component.literal("Управление правилами"));
        this.config = config;
    }

    private List<MuteConfig.MuteRule> getFilteredRules() {
        String q = searchQuery.toLowerCase(Locale.ROOT).trim();
        return config.rules.stream()
                .filter(r -> "all".equals(typeFilter) || (r.type != null && r.type.equalsIgnoreCase(typeFilter)))
                .filter(r -> q.isEmpty()
                        || (r.number != null && r.number.toLowerCase(Locale.ROOT).contains(q))
                        || (r.reason != null && r.reason.toLowerCase(Locale.ROOT).contains(q))
                        || (r.durationLabel != null && r.durationLabel.toLowerCase(Locale.ROOT).contains(q))
                        || (r.type != null && r.type.toLowerCase(Locale.ROOT).contains(q)))
                .collect(Collectors.toList());
    }

    @Override
    protected void init() {
        rebuildUI();
    }

    private void rebuildUI() {
        String prevQuery = searchBox != null ? searchBox.getValue() : searchQuery;
        boolean hadFocus = searchBox != null && searchBox.isFocused();

        this.clearWidgets();

        int panelWidth = 440;
        int panelHeight = 296;
        int left = (this.width - panelWidth) / 2;
        int top = (this.height - panelHeight) / 2;

        // Поисковик
        this.searchBox = new EditBox(this.font, left + 16, top + 36, panelWidth - 130, 20, Component.literal("Поиск"));
        this.searchBox.setMaxLength(48);
        this.searchBox.setHint(Component.literal("§8Поиск по номеру, причине или типу..."));
        this.searchBox.setValue(prevQuery);
        this.searchBox.setResponder(text -> {
            this.searchQuery = text;
            this.currentPage = 0;
            rebuildUI();
        });
        this.addRenderableWidget(this.searchBox);
        if (hadFocus) {
            this.setInitialFocus(this.searchBox);
            this.searchBox.setFocused(true);
        }

        // Кнопка "+ Добавить"
        this.addRenderableWidget(new SimpleButton(left + panelWidth - 106, top + 36, 90, 20, "+ Добавить", true, 0xFF4ADE80, () -> {
            MuteConfig.MuteRule newRule = new MuteConfig.MuteRule(
                    "ban".equals(typeFilter) ? "ban" : "mute",
                    "", "", "1h", "1 час", "", false
            );
            Minecraft.getInstance().setScreen(new RuleEditScreen(this, config, newRule, true));
        }));

        // Фильтры типа (ВСЕ / МУТ / БАН)
        int filterY = top + 60;
        this.addRenderableWidget(new SimpleButton(left + 16, filterY, 64, 18, "ВСЕ", true,
                "all".equals(typeFilter) ? 0xFF60A5FA : 0xFF555566, () -> {
            typeFilter = "all";
            currentPage = 0;
            rebuildUI();
        }));
        this.addRenderableWidget(new SimpleButton(left + 86, filterY, 64, 18, "МУТ", true,
                "mute".equals(typeFilter) ? 0xFFFFA726 : 0xFF555566, () -> {
            typeFilter = "mute";
            currentPage = 0;
            rebuildUI();
        }));
        this.addRenderableWidget(new SimpleButton(left + 156, filterY, 64, 18, "БАН", true,
                "ban".equals(typeFilter) ? 0xFFFF4D4D : 0xFF555566, () -> {
            typeFilter = "ban";
            currentPage = 0;
            rebuildUI();
        }));

        // Список правил
        List<MuteConfig.MuteRule> filtered = getFilteredRules();
        int totalPages = Math.max(1, (int) Math.ceil((double) filtered.size() / ITEMS_PER_PAGE));
        if (currentPage >= totalPages) currentPage = totalPages - 1;
        if (currentPage < 0) currentPage = 0;

        int listTop = top + 84;
        int rowHeight = 24;
        int spacing = 4;
        int startIndex = currentPage * ITEMS_PER_PAGE;

        for (int i = 0; i < ITEMS_PER_PAGE; i++) {
            int idx = startIndex + i;
            if (idx >= filtered.size()) break;
            MuteConfig.MuteRule rule = filtered.get(idx);
            int y = listTop + i * (rowHeight + spacing);
            int accent = "ban".equalsIgnoreCase(rule.type) ? 0xFFFF4D4D : 0xFFFFA726;

            String num = rule.number != null ? rule.number : "?";
            String rsn = rule.reason != null ? rule.reason : "";
            String dur = rule.durationLabel != null ? rule.durationLabel : "";
            String title = num + " — " + rsn + " (" + dur + ")";
            if (title.length() > 48) title = title.substring(0, 45) + "...";

            // Клик по самой строке открывает редактирование
            this.addRenderableWidget(new SimpleButton(left + 16, y, panelWidth - 96, rowHeight, title, true, accent, () -> {
                Minecraft.getInstance().setScreen(new RuleEditScreen(this, config, rule, false));
            }));

            // Кнопка удаления
            this.addRenderableWidget(new SimpleButton(left + panelWidth - 74, y, 58, rowHeight, "Удалить", true, 0xFFFF5555, () -> {
                config.rules.remove(rule);
                config.save();
                QuickMuteClient.CONFIG = config;
                rebuildUI();
            }));
        }

        // Навигация снизу
        int navY = top + panelHeight - 36;
        this.addRenderableWidget(new SimpleButton(left + 16, navY, 80, 20, "< Назад", currentPage > 0, 0xFF60A5FA, () -> {
            if (currentPage > 0) {
                currentPage--;
                rebuildUI();
            }
        }));
        this.addRenderableWidget(new SimpleButton(left + panelWidth - 96, navY, 80, 20, "Вперёд >", currentPage < totalPages - 1, 0xFF60A5FA, () -> {
            if (currentPage < totalPages - 1) {
                currentPage++;
                rebuildUI();
            }
        }));
        this.addRenderableWidget(new SimpleButton(left + panelWidth / 2 - 50, navY, 100, 20, "Закрыть", true, 0xFF777788, this::onClose));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        int panelWidth = 440;
        int panelHeight = 296;
        int left = (this.width - panelWidth) / 2;
        int top = (this.height - panelHeight) / 2;

        graphics.fill(left, top, left + panelWidth, top + panelHeight, 0xE6121318);
        graphics.outline(left, top, panelWidth, panelHeight, 0xAA60A5FA);
        graphics.fill(left + 1, top + 1, left + panelWidth - 1, top + 28, 0xFF191B22);
        graphics.centeredText(this.font, "§b[QuickMute] §fВсе правила (" + getFilteredRules().size() + " / " + config.rules.size() + ")",
                this.width / 2, top + 10, 0xFFFFFFFF);

        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    static class SimpleButton extends AbstractWidget {
        private final String label;
        private final boolean enabled;
        private final int accent;
        private final Runnable onPress;

        public SimpleButton(int x, int y, int width, int height, String label, boolean enabled, int accent, Runnable onPress) {
            super(x, y, width, height, Component.literal(label));
            this.label = label;
            this.enabled = enabled;
            this.accent = accent;
            this.onPress = onPress;
        }

        @Override
        protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
            boolean hovered = this.enabled && this.isHovered();
            int bg = !this.enabled ? 0xFF14151A : (hovered ? 0xFF262936 : 0xFF181B26);
            int border = !this.enabled ? 0xFF23252E : (hovered ? accent : 0xFF383C4D);
            int textColor = !this.enabled ? 0xFF555866 : (hovered ? 0xFFFFFFFF : 0xFFDDDDDD);

            graphics.fill(getX(), getY(), getX() + getWidth(), getY() + getHeight(), bg);
            graphics.outline(getX(), getY(), getWidth(), getHeight(), border);
            graphics.centeredText(Minecraft.getInstance().font, label, getX() + getWidth() / 2, getY() + (getHeight() - 8) / 2, textColor);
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
