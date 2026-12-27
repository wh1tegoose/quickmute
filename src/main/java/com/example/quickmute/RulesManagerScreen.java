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
    private String activeTab = "rules"; // "rules", "general", "binder", "history"
    private String searchQuery = "";
    private String typeFilter = "all"; // "all", "mute", "ban"
    private String targetPlayer = "";
    private EditBox searchBox;
    private EditBox chatFormatBox;
    private EditBox playerBox;
    private int currentPage = 0;
    private boolean confirmReset = false;
    private String statusMessage = "";

    private static final int PANEL_WIDTH = 524;
    private static final int PANEL_HEIGHT = 316;
    private static final int SIDEBAR_WIDTH = 122;
    private static final int ITEMS_PER_PAGE = 6;

    private static final int CONTENT_BG = 0xE60D0F16;
    private static final int SIDEBAR_BG = 0xEE121520;
    private static final int CARD_BG = 0xCC171B26;
    private static final int CARD_HOVER_BG = 0xE6202636;

    public RulesManagerScreen(MuteConfig config) {
        super(Component.literal("Goose Tools"));
        this.config = config;
    }

    private int accentColor() {
        return switch (safeTheme()) {
            case "cyan" -> 0xFF22D3EE;
            case "green" -> 0xFF4ADE80;
            default -> 0xFF8B5CF6;
        };
    }

    private int secondaryAccent() {
        return switch (safeTheme()) {
            case "cyan" -> 0xFF818CF8;
            case "green" -> 0xFF2DD4BF;
            default -> 0xFF22D3EE;
        };
    }

    private String safeTheme() {
        return config.accentTheme != null ? config.accentTheme : "purple";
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
        boolean hadSearchFocus = searchBox != null && searchBox.isFocused();
        String prevFormat = chatFormatBox != null ? chatFormatBox.getValue() : config.localChatFormat;
        if (playerBox != null) {
            targetPlayer = playerBox.getValue();
        }

        this.clearWidgets();

        int left = (this.width - PANEL_WIDTH) / 2;
        int top = (this.height - PANEL_HEIGHT) / 2;
        int contentLeft = left + SIDEBAR_WIDTH;
        int contentWidth = PANEL_WIDTH - SIDEBAR_WIDTH;

        // Левый сайдбар
        this.addRenderableWidget(new SidebarTabButton(
                left + 10, top + 66, SIDEBAR_WIDTH - 20, 24,
                "Правила", "rules".equals(activeTab), accentColor(), () -> {
            activeTab = "rules";
            currentPage = 0;
            confirmReset = false;
            statusMessage = "";
            rebuildUI();
        }));

        this.addRenderableWidget(new SidebarTabButton(
                left + 10, top + 95, SIDEBAR_WIDTH - 20, 24,
                "Основное", "general".equals(activeTab), accentColor(), () -> {
            activeTab = "general";
            confirmReset = false;
            statusMessage = "";
            rebuildUI();
        }));

        this.addRenderableWidget(new SidebarTabButton(
                left + 10, top + 124, SIDEBAR_WIDTH - 20, 24,
                "Биндер", "binder".equals(activeTab), accentColor(), () -> {
            activeTab = "binder";
            currentPage = 0;
            confirmReset = false;
            statusMessage = "";
            rebuildUI();
        }));

        this.addRenderableWidget(new SidebarTabButton(
                left + 10, top + 153, SIDEBAR_WIDTH - 20, 24,
                "История", "history".equals(activeTab), accentColor(), () -> {
            activeTab = "history";
            currentPage = 0;
            confirmReset = false;
            statusMessage = "";
            rebuildUI();
        }));

        // Кнопка закрытия "✕"
        this.addRenderableWidget(new SimpleButton(
                left + PANEL_WIDTH - 30, top + 10, 20, 20,
                "✕", true, 0xFFF43F5E, this::onClose
        ));

        if ("general".equals(activeTab)) {
            buildGeneralTab(contentLeft, top, contentWidth, prevFormat);
        } else if ("binder".equals(activeTab)) {
            buildBinderTab(contentLeft, top, contentWidth);
        } else if ("history".equals(activeTab)) {
            buildHistoryTab(contentLeft, top, contentWidth);
        } else {
            buildRulesTab(contentLeft, top, contentWidth, prevQuery, hadSearchFocus);
        }
    }

    private void buildBinderTab(int contentLeft, int top, int contentWidth) {
        if (config.binds == null) {
            config.binds = new java.util.ArrayList<>();
        }

        playerBox = new EditBox(this.font, contentLeft + 14, top + 44, 172, 20, Component.literal("Ник"));
        playerBox.setMaxLength(32);
        playerBox.setHint(Component.literal("§8Ник игрока ({player})"));
        playerBox.setValue(targetPlayer);
        this.addRenderableWidget(playerBox);

        this.addRenderableWidget(new SimpleButton(
                contentLeft + contentWidth - 102, top + 44, 88, 20,
                "+ Бинд", true, 0xFF22C55E, () -> {
            MuteConfig.MacroBind newBind = new MuteConfig.MacroBind("Новый бинд", "msg {player} ");
            Minecraft.getInstance().setScreen(new BinderEditScreen(this, config, newBind, true));
        }));

        List<MuteConfig.MacroBind> binds = config.binds;
        int totalPages = Math.max(1, (int) Math.ceil((double) binds.size() / ITEMS_PER_PAGE));
        if (currentPage >= totalPages) currentPage = totalPages - 1;
        if (currentPage < 0) currentPage = 0;

        int listTop = top + 74;
        int rowHeight = 25;
        int spacing = 4;
        int startIndex = currentPage * ITEMS_PER_PAGE;

        for (int i = 0; i < ITEMS_PER_PAGE; i++) {
            int idx = startIndex + i;
            if (idx >= binds.size()) break;

            MuteConfig.MacroBind bind = binds.get(idx);
            int y = listTop + i * (rowHeight + spacing);
            String title = (bind.title != null ? bind.title : "Бинд") + " §8— §7" + (bind.command != null ? bind.command : "");
            if (title.length() > 48) {
                title = title.substring(0, 45) + "...";
            }

            int rowWidth = contentWidth - 144;

            this.addRenderableWidget(new RuleRowButton(
                    contentLeft + 14, y, rowWidth, rowHeight,
                    null, title, accentColor(), () -> executeBind(bind)
            ));

            this.addRenderableWidget(new SimpleButton(
                    contentLeft + 18 + rowWidth, y, 54, rowHeight,
                    "Изм.", true, 0xFF38BDF8,
                    () -> Minecraft.getInstance().setScreen(new BinderEditScreen(this, config, bind, false))
            ));

            this.addRenderableWidget(new SimpleButton(
                    contentLeft + 76 + rowWidth, y, 54, rowHeight,
                    "Удал.", true, 0xFFF43F5E, () -> {
                binds.remove(bind);
                config.save();
                QuickMuteClient.CONFIG = config;
                rebuildUI();
            }));
        }

        int navY = top + PANEL_HEIGHT - 32;
        this.addRenderableWidget(new SimpleButton(contentLeft + 14, navY, 78, 20, "< Назад", currentPage > 0, accentColor(), () -> {
            if (currentPage > 0) {
                currentPage--;
                rebuildUI();
            }
        }));
        this.addRenderableWidget(new SimpleButton(contentLeft + contentWidth - 92, navY, 78, 20, "Вперёд >", currentPage < totalPages - 1, accentColor(), () -> {
            if (currentPage < totalPages - 1) {
                currentPage++;
                rebuildUI();
            }
        }));
    }

    private void executeBind(MuteConfig.MacroBind bind) {
        String nick = playerBox != null ? playerBox.getValue().trim() : targetPlayer.trim();
        String cmd = (bind.command != null ? bind.command : "")
                .replace("{player}", nick)
                .replaceAll("\\s+", " ")
                .trim();
        if (cmd.startsWith("/")) {
            cmd = cmd.substring(1);
        }
        if (cmd.isEmpty()) {
            statusMessage = "§cПустая команда бинда";
            return;
        }
        Minecraft client = Minecraft.getInstance();
        if (client.player != null && client.getConnection() != null) {
            client.getConnection().sendCommand(cmd);
            statusMessage = "§aВыполнено: /" + cmd;
        }
    }

    private void buildHistoryTab(int contentLeft, int top, int contentWidth) {
        List<PunishmentHistory.Entry> entries = PunishmentHistory.getAll();
        int totalPages = Math.max(1, (int) Math.ceil((double) entries.size() / ITEMS_PER_PAGE));
        if (currentPage >= totalPages) currentPage = totalPages - 1;
        if (currentPage < 0) currentPage = 0;

        this.addRenderableWidget(new SimpleButton(
                contentLeft + contentWidth - 102, top + 44, 88, 20,
                "Очистить", !entries.isEmpty(), 0xFFF43F5E, () -> {
            PunishmentHistory.clear();
            currentPage = 0;
            rebuildUI();
        }));

        int listTop = top + 74;
        int rowHeight = 25;
        int spacing = 4;
        int startIndex = currentPage * ITEMS_PER_PAGE;

        for (int i = 0; i < ITEMS_PER_PAGE; i++) {
            int idx = startIndex + i;
            if (idx >= entries.size()) break;

            PunishmentHistory.Entry e = entries.get(idx);
            int y = listTop + i * (rowHeight + spacing);
            boolean isBan = "ban".equalsIgnoreCase(e.type);
            int accent = isBan ? 0xFFF43F5E : 0xFFF59E0B;
            String badge = isBan ? "БАН" : "МУТ";
            String line = "§7" + e.time + " §f" + e.player + " §8• §f" + e.number + " §7(" + e.durationLabel + ") — " + e.reason;
            if (line.length() > 64) {
                line = line.substring(0, 61) + "...";
            }

            this.addRenderableWidget(new RuleRowButton(
                    contentLeft + 14, y, contentWidth - 28, rowHeight,
                    badge, line, accent, () -> {}
            ));
        }

        int navY = top + PANEL_HEIGHT - 32;
        this.addRenderableWidget(new SimpleButton(contentLeft + 14, navY, 78, 20, "< Назад", currentPage > 0, accentColor(), () -> {
            if (currentPage > 0) {
                currentPage--;
                rebuildUI();
            }
        }));
        this.addRenderableWidget(new SimpleButton(contentLeft + contentWidth - 92, navY, 78, 20, "Вперёд >", currentPage < totalPages - 1, accentColor(), () -> {
            if (currentPage < totalPages - 1) {
                currentPage++;
                rebuildUI();
            }
        }));
    }
    private void buildGeneralTab(int contentLeft, int top, int contentWidth, String prevFormat) {
        this.chatFormatBox = new EditBox(this.font, contentLeft + 14, top + 64, contentWidth - 28, 22,
                Component.literal("Формат чата"));
        this.chatFormatBox.setMaxLength(256);
        this.chatFormatBox.setValue(prevFormat != null ? prevFormat : "");
        this.addRenderableWidget(this.chatFormatBox);

        this.addRenderableWidget(new SimpleButton(
                contentLeft + 14, top + 94, 150, 20,
                "Сохранить формат", true, 0xFF22C55E, () -> {
            config.localChatFormat = this.chatFormatBox.getValue();
            config.save();
            QuickMuteClient.CONFIG = config;
            statusMessage = "§aФормат чата сохранён в quickmute.json";
            rebuildUI();
        }));

        int themeY = top + 148;
        this.addRenderableWidget(new SimpleButton(contentLeft + 14, themeY, 110, 22,
                "Фиолетовый", true, "purple".equals(safeTheme()) ? 0xFF8B5CF6 : 0xFF33394B, () -> {
            config.accentTheme = "purple";
            config.save();
            statusMessage = "§aТема: Фиолетовый";
            rebuildUI();
        }));
        this.addRenderableWidget(new SimpleButton(contentLeft + 132, themeY, 110, 22,
                "Циан", true, "cyan".equals(safeTheme()) ? 0xFF22D3EE : 0xFF33394B, () -> {
            config.accentTheme = "cyan";
            config.save();
            statusMessage = "§aТема: Циан";
            rebuildUI();
        }));
        this.addRenderableWidget(new SimpleButton(contentLeft + 250, themeY, 110, 22,
                "Зелёный", true, "green".equals(safeTheme()) ? 0xFF4ADE80 : 0xFF33394B, () -> {
            config.accentTheme = "green";
            config.save();
            statusMessage = "§aТема: Зелёный";
            rebuildUI();
        }));

        String resetLabel = confirmReset ? "Подтвердить сброс!" : "Сбросить конфиг";
        int resetAccent = confirmReset ? 0xFFF43F5E : 0xFFF59E0B;
        this.addRenderableWidget(new SimpleButton(
                contentLeft + 14, top + 216, 180, 24,
                resetLabel, true, resetAccent, () -> {
            if (!confirmReset) {
                confirmReset = true;
                statusMessage = "§eНажмите ещё раз для сброса правил и настроек";
                rebuildUI();
            } else {
                config.resetToDefault();
                QuickMuteClient.CONFIG = config;
                confirmReset = false;
                currentPage = 0;
                statusMessage = "§aКонфиг сброшен до стандартного";
                rebuildUI();
            }
        }));
    }

    private void buildRulesTab(int contentLeft, int top, int contentWidth, String prevQuery, boolean hadSearchFocus) {
        int searchWidth = contentWidth - 122;
        this.searchBox = new EditBox(this.font, contentLeft + 14, top + 44, searchWidth, 20, Component.literal("Поиск"));
        this.searchBox.setMaxLength(48);
        this.searchBox.setHint(Component.literal("§8Поиск по пункту, причине или типу..."));
        this.searchBox.setValue(prevQuery);
        this.searchBox.setResponder(text -> {
            this.searchQuery = text;
            this.currentPage = 0;
            rebuildUI();
        });
        this.addRenderableWidget(this.searchBox);
        if (hadSearchFocus) {
            this.setInitialFocus(this.searchBox);
            this.searchBox.setFocused(true);
        }

        this.addRenderableWidget(new SimpleButton(
                contentLeft + contentWidth - 102, top + 44, 88, 20,
                "+ Добавить", true, 0xFF22C55E, () -> {
            MuteConfig.MuteRule newRule = new MuteConfig.MuteRule(
                    "ban".equals(typeFilter) ? "ban" : "mute",
                    "", "", "1h", "1 час",
                    "ban".equals(typeFilter)
                            ? "ban {player} {duration} {number} {reason}"
                            : "mute {player} {duration} {number} {reason}",
                    false
            );
            Minecraft.getInstance().setScreen(new RuleEditScreen(this, config, newRule, true));
        }));

        int filterY = top + 70;
        this.addRenderableWidget(new SimpleButton(contentLeft + 14, filterY, 58, 18, "ВСЕ", true,
                "all".equals(typeFilter) ? accentColor() : 0xFF33394B, () -> {
            typeFilter = "all";
            currentPage = 0;
            rebuildUI();
        }));
        this.addRenderableWidget(new SimpleButton(contentLeft + 78, filterY, 58, 18, "МУТ", true,
                "mute".equals(typeFilter) ? 0xFFF59E0B : 0xFF33394B, () -> {
            typeFilter = "mute";
            currentPage = 0;
            rebuildUI();
        }));
        this.addRenderableWidget(new SimpleButton(contentLeft + 142, filterY, 58, 18, "БАН", true,
                "ban".equals(typeFilter) ? 0xFFF43F5E : 0xFF33394B, () -> {
            typeFilter = "ban";
            currentPage = 0;
            rebuildUI();
        }));

        List<MuteConfig.MuteRule> filtered = getFilteredRules();
        int totalPages = Math.max(1, (int) Math.ceil((double) filtered.size() / ITEMS_PER_PAGE));
        if (currentPage >= totalPages) currentPage = totalPages - 1;
        if (currentPage < 0) currentPage = 0;

        int listTop = top + 94;
        int rowHeight = 25;
        int spacing = 4;
        int startIndex = currentPage * ITEMS_PER_PAGE;

        for (int i = 0; i < ITEMS_PER_PAGE; i++) {
            int idx = startIndex + i;
            if (idx >= filtered.size()) break;

            MuteConfig.MuteRule rule = filtered.get(idx);
            int y = listTop + i * (rowHeight + spacing);
            boolean isBan = "ban".equalsIgnoreCase(rule.type);
            int accent = isBan ? 0xFFF43F5E : 0xFFF59E0B;

            String badge = isBan ? "БАН" : "МУТ";
            String num = rule.number != null && !rule.number.isEmpty() ? rule.number : "?";
            String rsn = rule.reason != null ? rule.reason : "";
            String dur = rule.durationLabel != null && !rule.durationLabel.isEmpty()
                    ? rule.durationLabel
                    : (rule.duration != null ? rule.duration : "");
            String customBadge = rule.customTime ? " §b• свой срок" : "";

            String title = "§f" + num + " §8— §7" + rsn + " §8(" + dur + ")" + customBadge;
            if (title.length() > 54) {
                title = title.substring(0, 51) + "...";
            }

            int rowWidth = contentWidth - 144;

            this.addRenderableWidget(new RuleRowButton(
                    contentLeft + 14, y, rowWidth, rowHeight,
                    badge, title, accent, () -> Minecraft.getInstance().setScreen(new RuleEditScreen(this, config, rule, false))
            ));

            this.addRenderableWidget(new SimpleButton(
                    contentLeft + 18 + rowWidth, y, 54, rowHeight,
                    "Копия", true, 0xFF38BDF8, () -> {
                MuteConfig.MuteRule copy = new MuteConfig.MuteRule(
                        rule.type, rule.number, rule.reason, rule.duration,
                        rule.durationLabel, rule.command, rule.customTime
                );
                int insertIndex = config.rules.indexOf(rule);
                if (insertIndex >= 0 && insertIndex + 1 <= config.rules.size()) {
                    config.rules.add(insertIndex + 1, copy);
                } else {
                    config.rules.add(copy);
                }
                config.save();
                QuickMuteClient.CONFIG = config;
                rebuildUI();
            }));

            this.addRenderableWidget(new SimpleButton(
                    contentLeft + 76 + rowWidth, y, 54, rowHeight,
                    "Удалить", true, 0xFFF43F5E, () -> {
                config.rules.remove(rule);
                config.save();
                QuickMuteClient.CONFIG = config;
                rebuildUI();
            }));
        }

        int navY = top + PANEL_HEIGHT - 32;
        this.addRenderableWidget(new SimpleButton(contentLeft + 14, navY, 78, 20, "< Назад", currentPage > 0, accentColor(), () -> {
            if (currentPage > 0) {
                currentPage--;
                rebuildUI();
            }
        }));
        this.addRenderableWidget(new SimpleButton(contentLeft + contentWidth - 92, navY, 78, 20, "Вперёд >", currentPage < totalPages - 1, accentColor(), () -> {
            if (currentPage < totalPages - 1) {
                currentPage++;
                rebuildUI();
            }
        }));
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if ("general".equals(activeTab)) {
            return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
        }
        int size = switch (activeTab) {
            case "history" -> PunishmentHistory.getAll().size();
            case "binder" -> config.binds != null ? config.binds.size() : 0;
            default -> getFilteredRules().size();
        };
        int totalPages = Math.max(1, (int) Math.ceil((double) size / ITEMS_PER_PAGE));
        if (scrollY < 0 && currentPage < totalPages - 1) {
            currentPage++;
            rebuildUI();
            return true;
        }
        if (scrollY > 0 && currentPage > 0) {
            currentPage--;
            rebuildUI();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        int left = (this.width - PANEL_WIDTH) / 2;
        int top = (this.height - PANEL_HEIGHT) / 2;
        int contentLeft = left + SIDEBAR_WIDTH;
        int contentWidth = PANEL_WIDTH - SIDEBAR_WIDTH;

        int primary = accentColor();
        int secondary = secondaryAccent();

        // Внешняя мягкая тень и неоновое свечение
        drawRoundedRect(graphics, left - 4, top - 4, PANEL_WIDTH + 8, PANEL_HEIGHT + 8, (primary & 0x00FFFFFF) | 0x22000000);
        drawRoundedRect(graphics, left - 2, top - 2, PANEL_WIDTH + 4, PANEL_HEIGHT + 4, (secondary & 0x00FFFFFF) | 0x33000000);

        // Основной стеклянный фон
        drawRoundedRect(graphics, left, top, PANEL_WIDTH, PANEL_HEIGHT, CONTENT_BG);

        // Левый сайдбар (стекло чуть плотнее)
        graphics.fill(left + 2, top + 1, contentLeft, top + PANEL_HEIGHT - 1, SIDEBAR_BG);
        graphics.fill(left + 1, top + 3, left + 2, top + PANEL_HEIGHT - 3, SIDEBAR_BG);

        // Тонкий вертикальный разделитель сайдбара
        graphics.fill(contentLeft, top + 1, contentLeft + 1, top + PANEL_HEIGHT - 1, 0xFF232838);

        // Контур всего окна с градиентным оттенком
        drawRoundedOutline(graphics, left, top, PANEL_WIDTH, PANEL_HEIGHT, (primary & 0x00FFFFFF) | 0xAA000000);

        // Плашка логотипа в сайдбаре
        int logoBoxX = left + 10;
        int logoBoxY = top + 10;
        int logoBoxW = SIDEBAR_WIDTH - 20;
        int logoBoxH = 44;
        drawRoundedRect(graphics, logoBoxX, logoBoxY, logoBoxW, logoBoxH, 0xFF181C2A);
        drawRoundedOutline(graphics, logoBoxX, logoBoxY, logoBoxW, logoBoxH, 0xFF2A3147);

        // Мини-иконка гуся
        int gx = logoBoxX + 8;
        int gy = logoBoxY + 12;
        drawRoundedRect(graphics, gx, gy, 18, 18, (primary & 0x00FFFFFF) | 0x33000000);
        graphics.fill(gx + 8, gy + 3, gx + 12, gy + 7, 0xFFFFFFFF);
        graphics.fill(gx + 12, gy + 4, gx + 15, gy + 6, 0xFFFBBF24);
        graphics.fill(gx + 7, gy + 7, gx + 11, gy + 12, 0xFFFFFFFF);
        graphics.fill(gx + 4, gy + 10, gx + 11, gy + 14, 0xFFE2E8F0);

        graphics.text(this.font, "§f§lGoose Tools", gx + 22, logoBoxY + 9, 0xFFFFFFFF, false);
        graphics.text(this.font, "§7v1.0.8 §8• §bUI", gx + 22, logoBoxY + 22, 0xFF94A3B8, false);

        // Разделитель шапки контента
        graphics.fill(contentLeft + 14, top + 36, left + PANEL_WIDTH - 14, top + 37, 0xFF1E2333);

        if ("general".equals(activeTab)) {
            graphics.text(this.font, "§f§lОсновные настройки", contentLeft + 14, top + 12, 0xFFFFFFFF, false);
            graphics.text(this.font, "§8Конфигурация чата и темы оформления", contentLeft + 14, top + 24, 0xFF64748B, false);
            graphics.text(this.font, "§7Формат локального сообщения о наказании:", contentLeft + 14, top + 48, 0xFFCBD5E1, false);
            graphics.text(this.font, "§8Переменные: {player}, {durationLabel}, {number}, {reason}", contentLeft + 14, top + 120, 0xFF64748B, false);
            graphics.text(this.font, "§7Акцентная тема интерфейса:", contentLeft + 14, top + 134, 0xFFCBD5E1, false);
            graphics.text(this.font, "§7Опасная зона (файл quickmute.json):", contentLeft + 14, top + 200, 0xFFCBD5E1, false);
            if (!statusMessage.isEmpty()) {
                graphics.text(this.font, statusMessage, contentLeft + 14, top + 252, 0xFFFFFFFF, false);
            }
        } else if ("binder".equals(activeTab)) {
            int count = config.binds != null ? config.binds.size() : 0;
            graphics.text(this.font, "§f§lБыстрый биндер", contentLeft + 14, top + 12, 0xFFFFFFFF, false);
            graphics.text(this.font, "§7Всего макросов: §f" + count, contentLeft + 14, top + 24, 0xFF94A3B8, false);
            if (!statusMessage.isEmpty()) {
                graphics.text(this.font, statusMessage, contentLeft + 194, top + 49, 0xFFFFFFFF, false);
            }
            int totalPages = Math.max(1, (int) Math.ceil((double) count / ITEMS_PER_PAGE));
            graphics.centeredText(this.font, "§7Стр. §f" + (currentPage + 1) + " §8/ §f" + totalPages + " §8(скролл)",
                    contentLeft + contentWidth / 2, top + PANEL_HEIGHT - 26, 0xFF94A3B8);
        } else if ("history".equals(activeTab)) {
            List<PunishmentHistory.Entry> entries = PunishmentHistory.getAll();
            graphics.text(this.font, "§f§lИстория наказаний", contentLeft + 14, top + 12, 0xFFFFFFFF, false);
            graphics.text(this.font, "§7Записей за сессию: §f" + entries.size(), contentLeft + 14, top + 24, 0xFF94A3B8, false);
            graphics.text(this.font, "§7Последние выданные наказания:", contentLeft + 14, top + 49, 0xFFCBD5E1, false);
            if (entries.isEmpty()) {
                graphics.centeredText(this.font, "§8История пока пуста", contentLeft + contentWidth / 2, top + 165, 0xFF64748B);
            }
            int totalPages = Math.max(1, (int) Math.ceil((double) entries.size() / ITEMS_PER_PAGE));
            graphics.centeredText(this.font, "§7Стр. §f" + (currentPage + 1) + " §8/ §f" + totalPages + " §8(скролл)",
                    contentLeft + contentWidth / 2, top + PANEL_HEIGHT - 26, 0xFF94A3B8);
        } else {
            List<MuteConfig.MuteRule> filtered = getFilteredRules();
            graphics.text(this.font, "§f§lУправление правилами", contentLeft + 14, top + 12, 0xFFFFFFFF, false);
            graphics.text(this.font, "§7Показано: §f" + filtered.size() + " §8/ §f" + config.rules.size() + " правил",
                    contentLeft + 14, top + 24, 0xFF94A3B8, false);

            if (filtered.isEmpty()) {
                graphics.centeredText(this.font, "§8Правила по текущему фильтру не найдены",
                        contentLeft + contentWidth / 2, top + 165, 0xFF64748B);
            }

            int totalPages = Math.max(1, (int) Math.ceil((double) filtered.size() / ITEMS_PER_PAGE));
            graphics.centeredText(this.font, "§7Стр. §f" + (currentPage + 1) + " §8/ §f" + totalPages + " §8(скролл)",
                    contentLeft + contentWidth / 2, top + PANEL_HEIGHT - 26, 0xFF94A3B8);
        }

        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // Вспомогательные методы отрисовки скруглённых прямоугольников и рамок
    private static void drawRoundedRect(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
        if (w <= 4 || h <= 4) {
            g.fill(x, y, x + w, y + h, color);
            return;
        }
        g.fill(x + 2, y, x + w - 2, y + h, color);
        g.fill(x + 1, y + 1, x + 2, y + h - 1, color);
        g.fill(x + w - 2, y + 1, x + w - 1, y + h - 1, color);
        g.fill(x, y + 2, x + 1, y + h - 2, color);
        g.fill(x + w - 1, y + 2, x + w, y + h - 2, color);
    }

    private static void drawRoundedOutline(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
        if (w <= 4 || h <= 4) {
            g.outline(x, y, w, h, color);
            return;
        }
        g.fill(x + 2, y, x + w - 2, y + 1, color);
        g.fill(x + 2, y + h - 1, x + w - 2, y + h, color);
        g.fill(x, y + 2, x + 1, y + h - 2, color);
        g.fill(x + w - 1, y + 2, x + w, y + h - 2, color);
        g.fill(x + 1, y + 1, x + 2, y + 2, color);
        g.fill(x + w - 2, y + 1, x + w - 1, y + 2, color);
        g.fill(x + 1, y + h - 2, x + 2, y + h - 1, color);
        g.fill(x + w - 2, y + h - 2, x + w - 1, y + h - 1, color);
    }

    private static int lerpColor(int c1, int c2, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int a1 = (c1 >>> 24) & 0xFF, r1 = (c1 >>> 16) & 0xFF, g1 = (c1 >>> 8) & 0xFF, b1 = c1 & 0xFF;
        int a2 = (c2 >>> 24) & 0xFF, r2 = (c2 >>> 16) & 0xFF, g2 = (c2 >>> 8) & 0xFF, b2 = c2 & 0xFF;
        int a = (int) (a1 + (a2 - a1) * t);
        int r = (int) (r1 + (r2 - r1) * t);
        int g = (int) (g1 + (g2 - g1) * t);
        int b = (int) (b1 + (b2 - b1) * t);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    private static class SidebarTabButton extends AbstractWidget {
        private final String label;
        private final boolean active;
        private final int accent;
        private final Runnable onPress;
        private float hoverAnim = 0f;

        public SidebarTabButton(int x, int y, int width, int height, String label, boolean active,
                                int accent, Runnable onPress) {
            super(x, y, width, height, Component.literal(label));
            this.label = label;
            this.active = active;
            this.accent = accent;
            this.onPress = onPress;
        }

        @Override
        protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
            float target = (active || this.isHovered()) ? 1f : 0f;
            hoverAnim += (target - hoverAnim) * Math.min(1f, partialTick * 0.45f + 0.15f);

            int activeBg = (accent & 0x00FFFFFF) | 0x44000000;
            int hoverBg = 0xFF1C2130;
            int bg = active ? activeBg : lerpColor(0x00121520, hoverBg, hoverAnim);

            drawRoundedRect(graphics, getX(), getY(), getWidth(), getHeight(), bg);

            if (active) {
                drawRoundedOutline(graphics, getX(), getY(), getWidth(), getHeight(), (accent & 0x00FFFFFF) | 0x99000000);
                graphics.fill(getX() + 1, getY() + 5, getX() + 3, getY() + getHeight() - 5, accent);
            }

            int textColor = active ? 0xFFFFFFFF : lerpColor(0xFF94A3B8, 0xFFE2E8F0, hoverAnim);
            graphics.text(Minecraft.getInstance().font, (active ? "▸ " : "  ") + label,
                    getX() + 8, getY() + (getHeight() - 8) / 2, textColor, false);
        }

        @Override
        public void onClick(MouseButtonEvent event, boolean doubleClick) {
            this.onPress.run();
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
        }
    }

    private static class RuleRowButton extends AbstractWidget {
        private final String badge;
        private final String label;
        private final int accent;
        private final Runnable onPress;
        private float hoverAnim = 0f;

        public RuleRowButton(int x, int y, int width, int height, String badge, String label, int accent, Runnable onPress) {
            super(x, y, width, height, Component.literal(label));
            this.badge = badge;
            this.label = label;
            this.accent = accent;
            this.onPress = onPress;
        }

        @Override
        protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
            float target = this.isHovered() ? 1f : 0f;
            hoverAnim += (target - hoverAnim) * Math.min(1f, partialTick * 0.45f + 0.15f);

            int bg = lerpColor(CARD_BG, CARD_HOVER_BG, hoverAnim);
            int border = lerpColor(0xFF232838, (accent & 0x00FFFFFF) | 0xBB000000, hoverAnim);

            drawRoundedRect(graphics, getX(), getY(), getWidth(), getHeight(), bg);
            drawRoundedOutline(graphics, getX(), getY(), getWidth(), getHeight(), border);

            int textStartX = getX() + 8;
            if (badge != null && !badge.isEmpty()) {
                int badgeW = 28;
                int badgeH = 15;
                int bx = getX() + 6;
                int by = getY() + (getHeight() - badgeH) / 2;
                drawRoundedRect(graphics, bx, by, badgeW, badgeH, (accent & 0x00FFFFFF) | 0x33000000);
                drawRoundedOutline(graphics, bx, by, badgeW, badgeH, (accent & 0x00FFFFFF) | 0x88000000);
                graphics.centeredText(Minecraft.getInstance().font, badge, bx + badgeW / 2, by + 4, accent);
                textStartX = bx + badgeW + 7;
            }

            graphics.text(Minecraft.getInstance().font, label, textStartX, getY() + (getHeight() - 8) / 2,
                    0xFFE2E8F0, false);
        }

        @Override
        public void onClick(MouseButtonEvent event, boolean doubleClick) {
            this.onPress.run();
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
        }
    }

    static class SimpleButton extends AbstractWidget {
        private final String label;
        private final boolean enabled;
        private final int accent;
        private final Runnable onPress;
        private float hoverAnim = 0f;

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
            float target = hovered ? 1f : 0f;
            hoverAnim += (target - hoverAnim) * Math.min(1f, partialTick * 0.45f + 0.15f);

            int bg;
            int border;
            int textColor;

            if (!this.enabled) {
                bg = 0x9912151E;
                border = 0xFF1E2230;
                textColor = 0xFF475569;
            } else {
                int baseBg = 0xCC181C28;
                int hoverBg = (accent & 0x00FFFFFF) | 0x3A000000;
                bg = lerpColor(baseBg, hoverBg, hoverAnim);
                border = lerpColor(0xFF2B3144, (accent & 0x00FFFFFF) | 0xCC000000, hoverAnim);
                textColor = lerpColor(0xFFCBD5E1, 0xFFFFFFFF, hoverAnim);
            }

            drawRoundedRect(graphics, getX(), getY(), getWidth(), getHeight(), bg);
            drawRoundedOutline(graphics, getX(), getY(), getWidth(), getHeight(), border);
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
