package com.example.quickmute;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class MuteScreen extends Screen {
    private final String targetPlayer;
    private final MuteConfig config;
    private int scrollOffset = 0;

    public MuteScreen(String targetPlayer, MuteConfig config) {
        super(Component.literal("Наказание игрока: " + targetPlayer));
        this.targetPlayer = targetPlayer;
        this.config = config;
    }

    @Override
    protected void init() {
        rebuildButtons();
    }

    private void rebuildButtons() {
        this.clearWidgets();

        int panelWidth = 360;
        int panelHeight = 230;
        int left = (this.width - panelWidth) / 2;
        int top = (this.height - panelHeight) / 2;

        int listTop = top + 34;
        int buttonHeight = 22;
        int spacing = 4;
        int visibleRows = 6;

        for (int i = 0; i < visibleRows; i++) {
            int ruleIndex = i + scrollOffset;
            if (ruleIndex >= config.rules.size()) break;

            MuteConfig.MuteRule rule = config.rules.get(ruleIndex);
            String label = rule.number + ". " + rule.reason + " — " + rule.durationLabel;

            this.addRenderableWidget(Button.builder(Component.literal(label), btn -> applyMute(rule))
                    .bounds(left + 12, listTop + i * (buttonHeight + spacing), panelWidth - 24, buttonHeight)
                    .build());
        }

        this.addRenderableWidget(Button.builder(Component.literal("Отмена"), btn -> this.onClose())
                .bounds(left + panelWidth / 2 - 50, top + panelHeight - 28, 100, 20)
                .build());
    }

    private void applyMute(MuteConfig.MuteRule rule) {
        Minecraft client = Minecraft.getInstance();
        this.onClose();

        if (client.player != null && client.getConnection() != null) {
            String template = (rule.command != null && !rule.command.isEmpty())
                    ? rule.command
                    : "mute {player} {duration} {number} {reason}";

            String cmd = template
                    .replace("{player}", targetPlayer)
                    .replace("{duration}", rule.duration)
                    .replace("{reason}", rule.reason)
                    .replace("{number}", rule.number);

            if (cmd.startsWith("/")) {
                cmd = cmd.substring(1);
            }
            client.getConnection().sendCommand(cmd);

            String feedback = config.localChatFormat
                    .replace("{player}", targetPlayer)
                    .replace("{durationLabel}", rule.durationLabel)
                    .replace("{reason}", rule.reason)
                    .replace("{number}", rule.number);

            client.player.sendSystemMessage(Component.literal(feedback));
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        int maxScroll = Math.max(0, config.rules.size() - 6);
        if (verticalAmount < 0 && scrollOffset < maxScroll) {
            scrollOffset++;
            rebuildButtons();
            return true;
        } else if (verticalAmount > 0 && scrollOffset > 0) {
            scrollOffset--;
            rebuildButtons();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        int panelWidth = 360;
        int panelHeight = 230;
        int left = (this.width - panelWidth) / 2;
        int top = (this.height - panelHeight) / 2;

        graphics.fill(left, top, left + panelWidth, top + panelHeight, 0xCC141414);
        graphics.outline(left, top, panelWidth, panelHeight, 0xFF555555);

        graphics.centeredText(this.font, "§fВыдать наказание игроку: §e" + targetPlayer, this.width / 2, top + 12, 0xFFFFFFFF);

        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
