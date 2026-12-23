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

    private static final int PANEL_WIDTH = 516;
    private static final int PANEL_HEIGHT = 310;
    private static final int SIDEBAR_WIDTH = 116;
    private static final int ITEMS_PER_PAGE = 6;

    private static final int CONTENT_BG = 0xF012101A;
    private static final int TOPBAR_BG = 0xFF1A1625;

    public RulesManagerScreen(MuteConfig config) {
        super(Component.literal("Goose Tools"));
        this.config = config;
    }

    private int sidebarBg() {
        return switch (safeTheme()) {
            case "cyan" -> 0xFF0E7490;
            case "green" -> 0xFF15803D;
            default -> 0xFF6D28D9;
        };
    }

    private int sidebarHeaderBg() {
        return switch (safeTheme()) {
            case "cyan" -> 0xFF155E75;
            case "green" -> 0xFF166534;
            default -> 0xFF5B21B6;
        };
    }

    private int sidebarActiveBg() {
        return switch (safeTheme()) {
            case "cyan" -> 0xFF06B6D4;
            case "green" -> 0xFF22C55E;
            default -> 0xFF8B5CF6;
        };
    }

    private int accentColor() {
        return switch (safeTheme()) {
            case "cyan" -> 0xFF22D3EE;
            case "green" -> 0xFF4ADE80;
            default -> 0xFFA78BFA;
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
                left + 8, top + 74, SIDEBAR_WIDTH - 16, 24,
                "Правила", "rules".equals(activeTab), sidebarBg(), sidebarActiveBg(), accentColor(), () -> {
            activeTab = "rules";
            currentPage = 0;
            confirmReset = false;
            statusMessage = "";
            rebuildUI();
        }));

        this.addRenderableWidget(new SidebarTabButton(
                left + 8, top + 104, SIDEBAR_WIDTH - 16, 24,
                "Основное", "general".equals(activeTab), sidebarBg(), sidebarActiveBg(), accentColor(), () -> {
            activeTab = "general";
            confirmReset = false;
            statusMessage = "";
            rebuildUI();
        }));

        this.addRenderableWidget(new SidebarTabButton(
                left + 8, top + 134, SIDEBAR_WIDTH - 16, 24,
                "Биндер", "binder".equals(activeTab), sidebarBg(), sidebarActiveBg(), accentColor(), () -> {
            activeTab = "binder";
            currentPage = 0;
            confirmReset = false;
            statusMessage = "";
            rebuildUI();
        }));

        this.addRenderableWidget(new SidebarTabButton(
                left + 8, top + 164, SIDEBAR_WIDTH - 16, 24,
                "История", "history".equals(activeTab), sidebarBg(), sidebarActiveBg(), accentColor(), () -> {
            activeTab = "history";
            currentPage = 0;
            confirmReset = false;
            statusMessage = "";
            rebuildUI();
        }));

        // Кнопка закрытия "X"
        this.addRenderableWidget(new SimpleButton(
                left + PANEL_WIDTH - 26, top + 6, 20, 18,
                "X", true, 0xFFF43F5E, this::onClose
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

        playerBox = new EditBox(this.font, contentLeft + 14, top + 38, 170, 20, Component.literal("Ник"));
        playerBox.setMaxLength(32);
        playerBox.setHint(Component.literal("§8Ник игрока ({player})"));
        playerBox.setValue(targetPlayer);
        this.addRenderableWidget(playerBox);

        this.addRenderableWidget(new SimpleButton(
                contentLeft + contentWidth - 102, top + 38, 88, 20,
                "+ Бинд", true, 0xFF4ADE80, () -> {
            MuteConfig.MacroBind newBind = new MuteConfig.MacroBind("Новый бинд", "msg {player} ");
            Minecraft.getInstance().setScreen(new BinderEditScreen(this, config, newBind, true));
        }));

        List<MuteConfig.MacroBind> binds = config.binds;
        int totalPages = Math.max(1, (int) Math.ceil((double) binds.size() / ITEMS_PER_PAGE));
        if (currentPage >= totalPages) currentPage = totalPages - 1;
        if (currentPage < 0) currentPage = 0;

        int listTop = top + 68;
        int rowHeight = 25;
        int spacing = 4;
        int startIndex = currentPage * ITEMS_PER_PAGE;

        for (int i = 0; i < ITEMS_PER_PAGE; i++) {
            int idx = startIndex + i;
            if (idx >= binds.size()) break;

            MuteConfig.MacroBind bind = binds.get(idx);
            int y = listTop + i * (rowHeight + spacing);
            String title = (bind.title != null ? bind.title : "Бинд") + " — " + (bind.command != null ? bind.command : "");
            if (title.length() > 44) {
                title = title.substring(0, 41) + "...";
            }

            int rowWidth = contentWidth - 144;

            // Клик по строке выполняет команду
            this.addRenderableWidget(new RuleRowButton(
                    contentLeft + 14, y, rowWidth, rowHeight,
                    title, accentColor(), () -> executeBind(bind)
            ));

            this.addRenderableWidget(new SimpleButton(
                    contentLeft + 18 + rowWidth, y, 54, rowHeight,
                    "Изм.", true, 0xFF38BDF8,
                    () -> Minecraft.getInstance().setScreen(new BinderEditScreen(this, config, bind, false))
            ));

            this.addRenderableWidget(new SimpleButton(
                    contentLeft + 76 + rowWidth, y, 54, rowHeight,
                    "Удал.", true, 0xFFFF5555, () -> {
                binds.remove(bind);
                config.save();
                QuickMuteClient.CONFIG = config;
                rebuildUI();
            }));
        }

        int navY = top + PANEL_HEIGHT - 34;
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
                contentLeft + contentWidth - 102, top + 38, 88, 20,
                "Очистить", !entries.isEmpty(), 0xFFFF5555, () -> {
            PunishmentHistory.clear();
            currentPage = 0;
            rebuildUI();
        }));

        int listTop = top + 66;
        int rowHeight = 25;
        int spacing = 4;
        int startIndex = currentPage * ITEMS_PER_PAGE;

        for (int i = 0; i < ITEMS_PER_PAGE; i++) {
            int idx = startIndex + i;
            if (idx >= entries.size()) break;

            PunishmentHistory.Entry e = entries.get(idx);
            int y = listTop + i * (rowHeight + spacing);
            boolean isBan = "ban".equalsIgnoreCase(e.type);
            int accent = isBan ? 0xFFFF4D4D : 0xFFFFA726;
            String tag = isBan ? "[БАН] " : "[МУТ] ";
            String line = e.time + " " + tag + e.player + " • " + e.number + " (" + e.durationLabel + ") — " + e.reason;
            if (line.length() > 64) {
                line = line.substring(0, 61) + "...";
            }

            this.addRenderableWidget(new RuleRowButton(
                    contentLeft + 14, y, contentWidth - 28, rowHeight,
                    line, accent, () -> {}
            ));
        }

        int navY = top + PANEL_HEIGHT - 34;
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
        this.chatFormatBox = new EditBox(this.font, contentLeft + 14, top + 58, contentWidth - 28, 22,
                Component.literal("Формат чата"));
        this.chatFormatBox.setMaxLength(256);
        this.chatFormatBox.setValue(prevFormat != null ? prevFormat : "");
        this.addRenderableWidget(this.chatFormatBox);

        this.addRenderableWidget(new SimpleButton(
                contentLeft + 14, top + 88, 150, 20,
                "Сохранить формат", true, 0xFF4ADE80, () -> {
            config.localChatFormat = this.chatFormatBox.getValue();
            config.save();
            QuickMuteClient.CONFIG = config;
            statusMessage = "§aФормат чата сохранён в quickmute.json";
            rebuildUI();
        }));

        int themeY = top + 142;
        this.addRenderableWidget(new SimpleButton(contentLeft + 14, themeY, 110, 22,
                "Фиолетовый", true, "purple".equals(safeTheme()) ? 0xFFA78BFA : 0xFF4B4563, () -> {
            config.accentTheme = "purple";
            config.save();
            statusMessage = "§aТема: Фиолетовый";
            rebuildUI();
        }));
        this.addRenderableWidget(new SimpleButton(contentLeft + 132, themeY, 110, 22,
                "Циан", true, "cyan".equals(safeTheme()) ? 0xFF22D3EE : 0xFF4B4563, () -> {
            config.accentTheme = "cyan";
            config.save();
            statusMessage = "§aТема: Циан";
            rebuildUI();
        }));
        this.addRenderableWidget(new SimpleButton(contentLeft + 250, themeY, 110, 22,
                "Зелёный", true, "green".equals(safeTheme()) ? 0xFF4ADE80 : 0xFF4B4563, () -> {
            config.accentTheme = "green";
            config.save();
            statusMessage = "§aТема: Зелёный";
            rebuildUI();
        }));

        String resetLabel = confirmReset ? "Подтвердить сброс!" : "Сбросить конфиг";
        int resetAccent = confirmReset ? 0xFFFF4D4D : 0xFFF59E0B;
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
        this.searchBox = new EditBox(this.font, contentLeft + 14, top + 38, searchWidth, 20, Component.literal("Поиск"));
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
                contentLeft + contentWidth - 102, top + 38, 88, 20,
                "+ Добавить", true, 0xFF4ADE80, () -> {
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

        int filterY = top + 64;
        this.addRenderableWidget(new SimpleButton(contentLeft + 14, filterY, 62, 18, "ВСЕ", true,
                "all".equals(typeFilter) ? accentColor() : 0xFF4B4563, () -> {
            typeFilter = "all";
            currentPage = 0;
            rebuildUI();
        }));
        this.addRenderableWidget(new SimpleButton(contentLeft + 82, filterY, 62, 18, "МУТ", true,
                "mute".equals(typeFilter) ? 0xFFFFA726 : 0xFF4B4563, () -> {
            typeFilter = "mute";
            currentPage = 0;
            rebuildUI();
        }));
        this.addRenderableWidget(new SimpleButton(contentLeft + 150, filterY, 62, 18, "БАН", true,
                "ban".equals(typeFilter) ? 0xFFFF4D4D : 0xFF4B4563, () -> {
            typeFilter = "ban";
            currentPage = 0;
            rebuildUI();
        }));

        List<MuteConfig.MuteRule> filtered = getFilteredRules();
        int totalPages = Math.max(1, (int) Math.ceil((double) filtered.size() / ITEMS_PER_PAGE));
        if (currentPage >= totalPages) currentPage = totalPages - 1;
        if (currentPage < 0) currentPage = 0;

        int listTop = top + 90;
        int rowHeight = 25;
        int spacing = 4;
        int startIndex = currentPage * ITEMS_PER_PAGE;

        for (int i = 0; i < ITEMS_PER_PAGE; i++) {
            int idx = startIndex + i;
            if (idx >= filtered.size()) break;

            MuteConfig.MuteRule rule = filtered.get(idx);
            int y = listTop + i * (rowHeight + spacing);
            boolean isBan = "ban".equalsIgnoreCase(rule.type);
            int accent = isBan ? 0xFFFF4D4D : 0xFFFFA726;

            String tag = isBan ? "[БАН] " : "[МУТ] ";
            String num = rule.number != null && !rule.number.isEmpty() ? rule.number : "?";
            String rsn = rule.reason != null ? rule.reason : "";
            String dur = rule.durationLabel != null && !rule.durationLabel.isEmpty()
                    ? rule.durationLabel
                    : (rule.duration != null ? rule.duration : "");
            String customBadge = rule.customTime ? " • свой срок" : "";

            String title = tag + num + " — " + rsn + " (" + dur + customBadge + ")";
            if (title.length() > 50) {
                title = title.substring(0, 47) + "...";
            }

            int rowWidth = contentWidth - 144;

            this.addRenderableWidget(new RuleRowButton(
                    contentLeft + 14, y, rowWidth, rowHeight,
                    title, accent, () -> Minecraft.getInstance().setScreen(new RuleEditScreen(this, config, rule, false))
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
                    "Удалить", true, 0xFFFF5555, () -> {
                config.rules.remove(rule);
                config.save();
                QuickMuteClient.CONFIG = config;
                rebuildUI();
            }));
        }

        int navY = top + PANEL_HEIGHT - 34;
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
        int border = (accentColor() & 0x00FFFFFF) | 0xCC000000;

        graphics.fill(left - 2, top - 2, left + PANEL_WIDTH + 2, top + PANEL_HEIGHT + 2, (accentColor() & 0x00FFFFFF) | 0x44000000);
        graphics.fill(left, top, left + PANEL_WIDTH, top + PANEL_HEIGHT, CONTENT_BG);
        graphics.outline(left, top, PANEL_WIDTH, PANEL_HEIGHT, border);

        graphics.fill(left + 1, top + 1, contentLeft, top + PANEL_HEIGHT - 1, sidebarBg());
        graphics.fill(left + 1, top + 1, contentLeft, top + 62, sidebarHeaderBg());
        graphics.fill(contentLeft, top + 1, contentLeft + 1, top + PANEL_HEIGHT - 1, accentColor());

        int gx = left + SIDEBAR_WIDTH / 2 - 4;
        int gy = top + 7;
        graphics.fill(gx + 4, gy, gx + 8, gy + 3, 0xFFFFFFFF);
        graphics.fill(gx + 8, gy + 1, gx + 11, gy + 2, 0xFFFBBF24);
        graphics.fill(gx + 3, gy + 3, gx + 7, gy + 7, 0xFFFFFFFF);
        graphics.fill(gx + 1, gy + 5, gx + 7, gy + 8, 0xFFE9D5FF);

        graphics.centeredText(this.font, "§f§lGoose Tools", left + SIDEBAR_WIDTH / 2, top + 20, 0xFFFFFFFF);
        graphics.centeredText(this.font, "§fВерсия 1.0.8", left + SIDEBAR_WIDTH / 2, top + 36, 0xFFE5E7EB);

        graphics.fill(contentLeft + 1, top + 1, left + PANEL_WIDTH - 1, top + 30, TOPBAR_BG);
        graphics.fill(contentLeft + 1, top + 30, left + PANEL_WIDTH - 1, top + 31, 0xFF3B2F54);

        if ("general".equals(activeTab)) {
            graphics.text(this.font, "§fGoose Tools §8• §fОсновное", contentLeft + 14, top + 11, 0xFFFFFFFF, false);
            graphics.text(this.font, "§7Формат локального сообщения о наказании:", contentLeft + 14, top + 42, 0xFFCCCCCC, false);
            graphics.text(this.font, "§8Переменные: {player}, {durationLabel}, {number}, {reason}", contentLeft + 14, top + 114, 0xFF9CA3AF, false);
            graphics.text(this.font, "§7Акцентная тема интерфейса:", contentLeft + 14, top + 128, 0xFFCCCCCC, false);
            graphics.text(this.font, "§7Опасная зона (конфиг: quickmute.json):", contentLeft + 14, top + 200, 0xFFCCCCCC, false);
            if (!statusMessage.isEmpty()) {
                graphics.text(this.font, statusMessage, contentLeft + 14, top + 252, 0xFFFFFFFF, false);
            }
        } else if ("binder".equals(activeTab)) {
            int count = config.binds != null ? config.binds.size() : 0;
            graphics.text(this.font, "§fGoose Tools §8• §fБиндер", contentLeft + 14, top + 11, 0xFFFFFFFF, false);
            graphics.text(this.font, "§7Бинд-команд: §f" + count, contentLeft + 142, top + 11, 0xFFCCCCCC, false);
            if (!statusMessage.isEmpty()) {
                graphics.text(this.font, statusMessage, contentLeft + 194, top + 43, 0xFFFFFFFF, false);
            }
            int totalPages = Math.max(1, (int) Math.ceil((double) count / ITEMS_PER_PAGE));
            graphics.centeredText(this.font, "§7Стр. §f" + (currentPage + 1) + " §7/ §f" + totalPages + " §8(скролл)",
                    contentLeft + contentWidth / 2, top + PANEL_HEIGHT - 28, 0xFFDDDDDD);
        } else if ("history".equals(activeTab)) {
            List<PunishmentHistory.Entry> entries = PunishmentHistory.getAll();
            graphics.text(this.font, "§fGoose Tools §8• §fИстория", contentLeft + 14, top + 11, 0xFFFFFFFF, false);
            graphics.text(this.font, "§7Записей за сессию: §f" + entries.size(), contentLeft + 142, top + 11, 0xFFCCCCCC, false);
            graphics.text(this.font, "§7Последние выданные /m и /ban:", contentLeft + 14, top + 43, 0xFFCCCCCC, false);
            if (entries.isEmpty()) {
                graphics.centeredText(this.font, "§7История пока пуста", contentLeft + contentWidth / 2, top + 165, 0xFFAAAAAA);
            }
            int totalPages = Math.max(1, (int) Math.ceil((double) entries.size() / ITEMS_PER_PAGE));
            graphics.centeredText(this.font, "§7Стр. §f" + (currentPage + 1) + " §7/ §f" + totalPages + " §8(скролл)",
                    contentLeft + contentWidth / 2, top + PANEL_HEIGHT - 28, 0xFFDDDDDD);
        } else {
            List<MuteConfig.MuteRule> filtered = getFilteredRules();
            graphics.text(this.font, "§fGoose Tools §8• §fПравила", contentLeft + 14, top + 11, 0xFFFFFFFF, false);
            graphics.text(this.font, "§7Показано: §f" + filtered.size() + " §7/ §f" + config.rules.size(),
                    contentLeft + 142, top + 11, 0xFFCCCCCC, false);

            if (filtered.isEmpty()) {
                graphics.centeredText(this.font, "§7Правила по текущему фильтру не найдены",
                        contentLeft + contentWidth / 2, top + 165, 0xFFAAAAAA);
            }

            int totalPages = Math.max(1, (int) Math.ceil((double) filtered.size() / ITEMS_PER_PAGE));
            graphics.centeredText(this.font, "§7Стр. §f" + (currentPage + 1) + " §7/ §f" + totalPages + " §8(скролл)",
                    contentLeft + contentWidth / 2, top + PANEL_HEIGHT - 28, 0xFFDDDDDD);
        }

        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private static class SidebarTabButton extends AbstractWidget {
        private final String label;
        private final boolean active;
        private final int baseBg;
        private final int activeBg;
        private final int border;
        private final Runnable onPress;

        public SidebarTabButton(int x, int y, int width, int height, String label, boolean active,
                                int baseBg, int activeBg, int border, Runnable onPress) {
            super(x, y, width, height, Component.literal(label));
            this.label = label;
            this.active = active;
            this.baseBg = baseBg;
            this.activeBg = activeBg;
            this.border = border;
            this.onPress = onPress;
        }

        @Override
        protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
            int bg = active ? activeBg : (this.isHovered() ? activeBg : baseBg);
            graphics.fill(getX(), getY(), getX() + getWidth(), getY() + getHeight(), bg);
            if (active) {
                graphics.fill(getX(), getY(), getX() + 3, getY() + getHeight(), 0xFFFFFFFF);
                graphics.outline(getX(), getY(), getWidth(), getHeight(), border);
            }
            graphics.text(Minecraft.getInstance().font, "≡ " + label, getX() + 10, getY() + (getHeight() - 8) / 2, 0xFFFFFFFF, false);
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
        private final String label;
        private final int accent;
        private final Runnable onPress;

        public RuleRowButton(int x, int y, int width, int height, String label, int accent, Runnable onPress) {
            super(x, y, width, height, Component.literal(label));
            this.label = label;
            this.accent = accent;
            this.onPress = onPress;
        }

        @Override
        protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
            boolean hovered = this.isHovered();
            int bg = hovered ? 0xFF282238 : 0xFF1B1726;
            int border = hovered ? accent : 0xFF3A3250;

            graphics.fill(getX(), getY(), getX() + getWidth(), getY() + getHeight(), bg);
            graphics.outline(getX(), getY(), getWidth(), getHeight(), border);
            graphics.fill(getX(), getY(), getX() + 3, getY() + getHeight(), accent);
            graphics.text(Minecraft.getInstance().font, label, getX() + 9, getY() + (getHeight() - 8) / 2,
                    hovered ? 0xFFFFFFFF : 0xFFE2E0EC, false);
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
            int bg = !this.enabled ? 0xFF14121B : (hovered ? 0xFF2D2540 : 0xFF1B1726);
            int border = !this.enabled ? 0xFF252133 : (hovered ? accent : 0xFF3F3757);
            int textColor = !this.enabled ? 0xFF5D5770 : (hovered ? 0xFFFFFFFF : 0xFFDDDDDD);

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
