package com.example.quickmute;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.stream.Collectors;

public class MuteScreen extends Screen {
    private final String targetPlayer;
    private final MuteConfig config;
    private final String mode; // "mute" или "ban"
    private final List<MuteConfig.MuteRule> filteredRules;

    private int currentPage = 0;
    private static final int ITEMS_PER_PAGE = 6;

    // Поля для окна ручного ввода срока
    private MuteConfig.MuteRule customRule = null;
    private EditBox durationInput;

    public MuteScreen(String targetPlayer, MuteConfig config, String mode) {
        super(Component.literal("Наказание: " + targetPlayer));
        this.targetPlayer = targetPlayer;
        this.config = config;
        this.mode = mode;
        this.filteredRules = config.rules.stream()
                .filter(r -> r.type != null && r.type.equalsIgnoreCase(mode))
                .collect(Collectors.toList());
    }

    @Override
    protected void init() {
        rebuildUI();
    }

    private void rebuildUI() {
        this.clearWidgets();

        int panelWidth = 370;
        int panelHeight = 250;
        int left = (this.width - panelWidth) / 2;
        int top = (this.height - panelHeight) / 2;

        // Режим ввода своего срока (когда выбрано правило с customTime = true)
        if (customRule != null) {
            this.durationInput = new EditBox(this.font, left + 45, top + 108, panelWidth - 90, 22, Component.literal("Срок"));
            this.durationInput.setMaxLength(32);
            this.durationInput.setValue(customRule.duration != null ? customRule.duration : "");
            this.addRenderableWidget(this.durationInput);
            this.setInitialFocus(this.durationInput);

            this.addRenderableWidget(Button.builder(Component.literal("§aВыдать наказание"), btn -> {
                String entered = this.durationInput.getValue().trim();
                if (!entered.isEmpty()) {
                    executePunishment(customRule, entered, entered);
                }
            }).bounds(left + 45, top + 145, 135, 22).build());

            this.addRenderableWidget(Button.builder(Component.literal("Назад к списку"), btn -> {
                this.customRule = null;
                rebuildUI();
            }).bounds(left + panelWidth - 180, top + 145, 135, 22).build());

            return;
        }

        // Обычный режим выбора правила по страницам
        int totalPages = Math.max(1, (int) Math.ceil((double) filteredRules.size() / ITEMS_PER_PAGE));
        if (currentPage >= totalPages) currentPage = totalPages - 1;
        if (currentPage < 0) currentPage = 0;

        int listTop = top + 34;
        int buttonHeight = 22;
        int spacing = 4;
        int startIndex = currentPage * ITEMS_PER_PAGE;

        for (int i = 0; i < ITEMS_PER_PAGE; i++) {
            int ruleIndex = startIndex + i;
            if (ruleIndex >= filteredRules.size()) break;

            MuteConfig.MuteRule rule = filteredRules.get(ruleIndex);
            String label = rule.number + ". " + rule.reason + " — " + rule.durationLabel;

            this.addRenderableWidget(Button.builder(Component.literal(label), btn -> {
                if (rule.customTime) {
                    this.customRule = rule;
                    rebuildUI();
                } else {
                    executePunishment(rule, rule.duration, rule.durationLabel);
                }
            }).bounds(left + 14, listTop + i * (buttonHeight + spacing), panelWidth - 28, buttonHeight).build());
        }

        // Панель страниц внизу (< Назад | Стр. X/Y | Вперёд >)
        int navY = top + panelHeight - 54;
        Button prevBtn = Button.builder(Component.literal("< Назад"), btn -> {
            if (currentPage > 0) {
                currentPage--;
                rebuildUI();
            }
        }).bounds(left + 14, navY, 80, 20).build();
        prevBtn.active = currentPage > 0;
        this.addRenderableWidget(prevBtn);

        Button nextBtn = Button.builder(Component.literal("Вперёд >"), btn -> {
            if (currentPage < totalPages - 1) {
                currentPage++;
                rebuildUI();
            }
        }).bounds(left + panelWidth - 94, navY, 80, 20).build();
        nextBtn.active = currentPage < totalPages - 1;
        this.addRenderableWidget(nextBtn);

        // Кнопка закрытия
        this.addRenderableWidget(Button.builder(Component.literal("Отмена"), btn -> this.onClose())
                .bounds(left + panelWidth / 2 - 50, top + panelHeight - 28, 100, 20)
                .build());
    }

    private void executePunishment(MuteConfig.MuteRule rule, String finalDuration, String finalDurationLabel) {
        Minecraft client = Minecraft.getInstance();
        this.onClose();

        if (client.player != null && client.getConnection() != null) {
            String defaultCmd = mode.equalsIgnoreCase("ban")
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
        int panelWidth = 370;
        int panelHeight = 250;
        int left = (this.width - panelWidth) / 2;
        int top = (this.height - panelHeight) / 2;

        graphics.fill(left, top, left + panelWidth, top + panelHeight, 0xCC141414);
        graphics.outline(left, top, panelWidth, panelHeight, 0xFF555555);

        if (customRule != null) {
            String actionTitle = mode.equalsIgnoreCase("ban") ? "§cБан игрока: §e" : "§6Мут игрока: §e";
            graphics.centeredText(this.font, actionTitle + targetPlayer, this.width / 2, top + 16, 0xFFFFFFFF);
            graphics.centeredText(this.font, "§fПричина: §e" + customRule.number + ". " + customRule.reason, this.width / 2, top + 44, 0xFFFFFFFF);
            graphics.centeredText(this.font, "§7Введите срок (например: 2h, 3d, 30m или perm):", this.width / 2, top + 84, 0xFFFFFFFF);
        } else {
            String title = mode.equalsIgnoreCase("ban")
                    ? "§cВыдать БАН игроку: §e" + targetPlayer
                    : "§6Выдать МУТ игроку: §e" + targetPlayer;
            graphics.centeredText(this.font, title, this.width / 2, top + 12, 0xFFFFFFFF);

            int totalPages = Math.max(1, (int) Math.ceil((double) filteredRules.size() / ITEMS_PER_PAGE));
            String pageText = "§7Страница §f" + (currentPage + 1) + " §7из §f" + totalPages;
            graphics.centeredText(this.font, pageText, this.width / 2, top + panelHeight - 48, 0xFFFFFFFF);
        }

        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
