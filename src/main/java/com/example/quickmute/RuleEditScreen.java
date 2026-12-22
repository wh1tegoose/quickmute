package com.example.quickmute;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class RuleEditScreen extends Screen {
    private final Screen parent;
    private final MuteConfig config;
    private final MuteConfig.MuteRule rule;
    private final boolean isNew;

    private String selectedType;
    private boolean customTime;

    private EditBox numberBox;
    private EditBox reasonBox;
    private EditBox durationBox;
    private EditBox durationLabelBox;
    private EditBox commandBox;

    public RuleEditScreen(Screen parent, MuteConfig config, MuteConfig.MuteRule rule, boolean isNew) {
        super(Component.literal(isNew ? "Новое правило" : "Редактирование правила"));
        this.parent = parent;
        this.config = config;
        this.rule = rule;
        this.isNew = isNew;
        this.selectedType = rule.type != null ? rule.type : "mute";
        this.customTime = rule.customTime;
    }

    @Override
    protected void init() {
        int panelWidth = 360;
        int panelHeight = 250;
        int left = (this.width - panelWidth) / 2;
        int top = (this.height - panelHeight) / 2;

        // Тип (mute / ban)
        this.addRenderableWidget(new RulesManagerScreen.SimpleButton(left + 20, top + 34, 155, 20,
                "Тип: МУТ", true, "mute".equalsIgnoreCase(selectedType) ? 0xFFFFA726 : 0xFF555566, () -> {
            selectedType = "mute";
            init();
        }));
        this.addRenderableWidget(new RulesManagerScreen.SimpleButton(left + 185, top + 34, 155, 20,
                "Тип: БАН", true, "ban".equalsIgnoreCase(selectedType) ? 0xFFFF4D4D : 0xFF555566, () -> {
            selectedType = "ban";
            init();
        }));

        numberBox = addField(left + 20, top + 64, 100, "Номер (2.1)", rule.number != null ? rule.number : "");
        durationBox = addField(left + 130, top + 64, 100, "Срок (1h)", rule.duration != null ? rule.duration : "");
        durationLabelBox = addField(left + 240, top + 64, 100, "Текст срока", rule.durationLabel != null ? rule.durationLabel : "");

        reasonBox = addField(left + 20, top + 100, 320, "Причина", rule.reason != null ? rule.reason : "");
        commandBox = addField(left + 20, top + 136, 320, "Шаблон команды (пусто = стандарт)", rule.command != null ? rule.command : "");

        // Переключатель ручного ввода срока
        this.addRenderableWidget(new RulesManagerScreen.SimpleButton(left + 20, top + 170, 320, 20,
                "Ручной ввод срока: " + (customTime ? "ВКЛ" : "ВЫКЛ"), true, customTime ? 0xFF4ADE80 : 0xFF555566, () -> {
            customTime = !customTime;
            init();
        }));

        // Сохранить / Отмена
        this.addRenderableWidget(new RulesManagerScreen.SimpleButton(left + 20, top + 206, 155, 24,
                "Сохранить", true, 0xFF4ADE80, this::saveAndReturn));
        this.addRenderableWidget(new RulesManagerScreen.SimpleButton(left + 185, top + 206, 155, 24,
                "Отмена", true, 0xFF777788, () -> Minecraft.getInstance().setScreen(parent)));
    }

    private EditBox addField(int x, int y, int width, String hint, String value) {
        EditBox box = new EditBox(this.font, x, y, width, 20, Component.literal(hint));
        box.setMaxLength(128);
        box.setHint(Component.literal("§8" + hint));
        box.setValue(value);
        this.addRenderableWidget(box);
        return box;
    }

    private void saveAndReturn() {
        rule.type = selectedType;
        rule.number = numberBox.getValue().trim();
        rule.duration = durationBox.getValue().trim();
        rule.durationLabel = durationLabelBox.getValue().trim();
        rule.reason = reasonBox.getValue().trim();
        rule.command = commandBox.getValue().trim();
        rule.customTime = customTime;

        if (isNew) {
            config.rules.add(rule);
        }
        config.save();
        QuickMuteClient.CONFIG = config;
        Minecraft.getInstance().setScreen(parent);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        int panelWidth = 360;
        int panelHeight = 250;
        int left = (this.width - panelWidth) / 2;
        int top = (this.height - panelHeight) / 2;

        graphics.fill(left, top, left + panelWidth, top + panelHeight, 0xE6121318);
        graphics.outline(left, top, panelWidth, panelHeight, 0xAA4ADE80);
        graphics.fill(left + 1, top + 1, left + panelWidth - 1, top + 26, 0xFF191B22);
        graphics.centeredText(this.font, isNew ? "§aНовое правило" : "§eРедактирование правила", this.width / 2, top + 9, 0xFFFFFFFF);

        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
