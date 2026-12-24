package ru.minecrafthelper.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.Items;

/** Vanilla-style starter menu. Search and full quest/reward flows are marked for expansion. */
public class HelperScreen extends Screen {
    private String page = "Главная";
    public HelperScreen() { super(Component.literal("Minecraft Helper")); }

    @Override
    protected void init() {
        int left = this.width / 2 - 100;
        int top = this.height / 2 - 65;
        addRenderableWidget(Button.builder(Component.literal("Поиск ресурсов и структур"), b -> page = "Поиск")
                .bounds(left, top, 200, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Задания и награды"), b -> page = "Задания")
                .bounds(left, top + 26, 200, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Закрыть"), b -> onClose())
                .bounds(left, top + 78, 200, 20).build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(font, "Minecraft Helper", width / 2, height / 2 - 100, 0xFFFFFF);
        graphics.drawCenteredString(font, page, width / 2, height / 2 - 82, 0xAAAAAA);
        if ("Поиск".equals(page)) {
            graphics.drawCenteredString(font, "Поиск руд и структур — следующий этап реализации", width / 2, height / 2 + 25, 0xFFFFFF);
        } else if ("Задания".equals(page)) {
            graphics.drawCenteredString(font, "Лёгкие задания: убей зомби / прыгни 10 раз", width / 2, height / 2 + 25, 0xFFFFFF);
            graphics.drawCenteredString(font, "Награды 80% руда / 20% редкий предмет", width / 2, height / 2 + 38, 0xAAAAAA);
        }
    }
}
