package ru.zlyka.visuals;

import static ru.zlyka.visuals.Ink.*;
import static ru.zlyka.visuals.ZL.*;

final class PinEditor extends net.minecraft.client.gui.screens.Screen {
  private final Panel back;
  private net.minecraft.client.gui.components.EditBox name, coords;
  private String error = "";

  PinEditor(Panel back) {
    super(net.minecraft.network.chat.Component.literal("Новая метка"));
    this.back = back;
  }

  @Override
  public boolean isPauseScreen() {
    return false;
  }

  @Override
  protected void init() {
    int x = width / 2 - 110, y = height / 2 - 40;
    String old = name == null ? "Метка" : name.getValue();
    String xyz =
        coords == null ? minecraft.player.blockPosition().toShortString() : coords.getValue();
    name =
        addRenderableWidget(
            new net.minecraft.client.gui.components.EditBox(
                font, x, y, 220, 18, net.minecraft.network.chat.Component.literal("Название")));
    name.setMaxLength(30);
    name.setValue(old);
    coords =
        addRenderableWidget(
            new net.minecraft.client.gui.components.EditBox(
                font, x, y + 36, 220, 18, net.minecraft.network.chat.Component.literal("X Y Z")));
    coords.setMaxLength(48);
    coords.setValue(xyz);
    addRenderableWidget(
        net.minecraft.client.gui.components.Button.builder(
                net.minecraft.network.chat.Component.literal("Сохранить"), b -> save())
            .bounds(x, y + 76, 107, 20)
            .build());
    addRenderableWidget(
        net.minecraft.client.gui.components.Button.builder(
                net.minecraft.network.chat.Component.literal("Отмена"), b -> onClose())
            .bounds(x + 113, y + 76, 107, 20)
            .build());
    setInitialFocus(name);
  }

  private void save() {
    String xyz = coords.getValue().strip();
    if (!xyz.matches("[-+]?\\d{1,8}(?:[ ,;]+[-+]?\\d{1,8}){2}")) {
      error = "Введите X Y Z через пробелы";
      return;
    }
    Logic.Point pt = Logic.event("Координаты " + xyz.replaceAll("[ ,;]+", " "));
    if (pt == null) {
      error = "Точка за границами мира";
      return;
    }
    String s = name.getValue().strip();
    nav.pin(new Mark(place, s.isBlank() ? "Метка" : s, pt));
    onClose();
  }

  @Override
  public boolean keyPressed(net.minecraft.client.input.KeyEvent key) {
    if (key.key() == 257 || key.key() == 335) {
      save();
      return true;
    }
    return super.keyPressed(key);
  }

  @Override
  public void onClose() {
    minecraft.gui.setScreen(back);
  }

  @Override
  public void extractRenderState(
      net.minecraft.client.gui.GuiGraphicsExtractor g, int mx, int my, float dt) {
    int x = width / 2 - 110, y = height / 2 - 40;
    box(g, x - 13, y - 37, 246, 146, 0xff121925);
    text(g, "Новая метка", x, y - 28, cfg.accent());
    text(g, "Название", x, y - 11, MUTED);
    text(g, "X  Y  Z", x, y + 25, MUTED);
    text(g, error, x, y + 61, RED);
    super.extractRenderState(g, mx, my, dt);
  }
}
