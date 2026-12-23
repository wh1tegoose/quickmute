package com.example.quickmute;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class BinderEditScreen extends Screen {
    private final Screen parent;
    private final MuteConfig config;
    private final MuteConfig.MacroBind bind;
    private final boolean isNew;

    private EditBox titleBox;
    private EditBox commandBox;

    public BinderEditScreen(Screen parent, MuteConfig config, MuteConfig.MacroBind bind, boolean isNew) {
        super(Component.literal(isNew ? "Новый бинд" : "Редактирование бинда"));
        this.parent = parent;
        this.config = config;
        this.bind = bind;
        this.isNew = isNew;
    }

    @Override
    protected void init() {
        int panelWidth = 360;
        int panelHeight = 186;
        int left = (this.width - panelWidth) / 2;
        int top = (this.height - panelHeight) / 2;

        titleBox = new EditBox(this.font, left + 20, top + 46, 320, 22, Component.literal("Название"));
        titleBox.setMaxLength(64);
        titleBox.setHint(Component.literal("§8Название (например: Размут)"));
        titleBox.setValue(bind.title != null ? bind.title : "");
        this.addRenderableWidget(titleBox);

        commandBox = new EditBox(this.font, left + 20, top + 92, 320, 22, Component.literal("Команда"));
        commandBox.setMaxLength(200);
        commandBox.setHint(Component.literal("§8Команда (например: unmute {player})"));
        commandBox.setValue(bind.command != null ? bind.command : "");
        this.addRenderableWidget(commandBox);

        this.addRenderableWidget(new RulesManagerScreen.SimpleButton(
                left + 20, top + 136, 155, 24, "Сохранить", true, 0xFF4ADE80, this::saveAndReturn
        ));
        this.addRenderableWidget(new RulesManagerScreen.SimpleButton(
                left + 185, top + 136, 155, 24, "Отмена", true, 0xFF777788,
                () -> Minecraft.getInstance().setScreen(parent)
        ));
    }

    private void saveAndReturn() {
        bind.title = titleBox.getValue().trim();
        bind.command = commandBox.getValue().trim();
        if (bind.title.isEmpty()) bind.title = "Команда";
        if (isNew) {
            config.binds.add(bind);
        }
        config.save();
        QuickMuteClient.CONFIG = config;
        Minecraft.getInstance().setScreen(parent);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        int panelWidth = 360;
        int panelHeight = 186;
        int left = (this.width - panelWidth) / 2;
        int top = (this.height - panelHeight) / 2;

        graphics.fill(left, top, left + panelWidth, top + panelHeight, 0xE612101A);
        graphics.outline(left, top, panelWidth, panelHeight, 0xCC7C3AED);
        graphics.fill(left + 1, top + 1, left + panelWidth - 1, top + 28, 0xFF1A1625);
        graphics.centeredText(this.font, isNew ? "§aНовый бинд" : "§eРедактирование бинда", this.width / 2, top + 10, 0xFFFFFFFF);
        graphics.text(this.font, "§7Переменная: {player}", left + 20, top + 120, 0xFF9CA3AF, false);

        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
