package ru.zlyka.visuals;

import static ru.zlyka.visuals.Ink.*;
import static ru.zlyka.visuals.ZL.*;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;

final class PinEditor extends Screen {
  private final Panel back;
  private TextFieldWidget name, coords;
  private String error = "";

  PinEditor(Panel back) {
    super(Text.literal("Новая метка"));
    this.back = back;
  }

  @Override
  public boolean shouldPause() {
    return false;
  }

  @Override
  protected void init() {
    int x = width / 2 - 110, y = height / 2 - 40;
    String old = name == null ? "Метка" : name.getText();
    String xyz = coords == null ? client.player.getBlockPos().toShortString() : coords.getText();
    name =
        addDrawableChild(
            new TextFieldWidget(textRenderer, x, y, 220, 18, Text.literal("Название")));
    name.setMaxLength(30);
    name.setText(old);
    coords =
        addDrawableChild(
            new TextFieldWidget(textRenderer, x, y + 36, 220, 18, Text.literal("X Y Z")));
    coords.setMaxLength(48);
    coords.setText(xyz);
    addDrawableChild(
        ButtonWidget.builder(Text.literal("Сохранить"), b -> save())
            .dimensions(x, y + 76, 107, 20)
            .build());
    addDrawableChild(
        ButtonWidget.builder(Text.literal("Отмена"), b -> close())
            .dimensions(x + 113, y + 76, 107, 20)
            .build());
    setInitialFocus(name);
  }

  private void save() {
    String xyz = coords.getText().strip();
    if (!xyz.matches("[-+]?\\d{1,8}(?:[ ,;]+[-+]?\\d{1,8}){2}")) {
      error = "Введите X Y Z через пробелы";
      return;
    }
    Logic.Point pt = Logic.event("Координаты " + xyz.replaceAll("[ ,;]+", " "));
    if (pt == null) {
      error = "Точка за границами мира";
      return;
    }
    String s = name.getText().strip();
    nav.pin(new Mark(place, s.isBlank() ? "Метка" : s, pt));
    close();
  }

  @Override
  public boolean keyPressed(KeyInput key) {
    if (key.key() == 257 || key.key() == 335) {
      save();
      return true;
    }
    return super.keyPressed(key);
  }

  @Override
  public void close() {
    client.setScreen(back);
  }

  @Override
  public void render(DrawContext g, int mx, int my, float dt) {
    int x = width / 2 - 110, y = height / 2 - 40;
    box(g, x - 13, y - 37, 246, 146, 0xff121925);
    text(g, "Новая метка", x, y - 28, cfg.accent());
    text(g, "Название", x, y - 11, MUTED);
    text(g, "X  Y  Z", x, y + 25, MUTED);
    text(g, error, x, y + 61, RED);
    super.render(g, mx, my, dt);
  }
}
