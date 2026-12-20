package ru.zlyka.visuals;

import static org.lwjgl.glfw.GLFW.*;
import static ru.zlyka.visuals.Ink.*;
import static ru.zlyka.visuals.ZL.*;

import net.minecraft.client.gui.*;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;

final class LayoutScreen extends Screen {
  enum Part {
    BRAND("Статус", 240, 21, 7, 7),
    TARGET("Цель", 153, 106, 0, -94),
    ROUTE("Навигация", 165, 64, 7, 108),
    COOLDOWNS("Перезарядки", 132, 71, 402, 7),
    POSITION("Координаты", 177, 20, 7, 32),
    ARMOR("Броня", 105, 46, -7, -111),
    MODES("Функции", 111, 165, -7, 7),
    POTIONS("Эффекты", 130, 81, 259, 7),
    MEAL("Еда", 112, 32, 7, 179),
    KEYS("Клавиши", 76, 96, -130, 7),
    GRAPH("Скорость", 110, 33, 7, 59),
    CLOCK("Часы", 76, 20, 127, 59),
    BAG("Инвентарь", 179, 78, -7, -26),
    SUPPLIES("Запасы", 148, 24, 7, 217);
    boolean shown;
    final String title;
    final int w, h, x, y;

    Part(String title, int w, int h, int x, int y) {
      this.title = title;
      this.w = w;
      this.h = h;
      this.x = x;
      this.y = y;
    }

    Config.Tile tile() {
      return cfg.tile(name());
    }

    float scale(int w, int h) {
      return tile().scale * .01f * Math.min(1f, Math.min(w / 785f, h / 430f));
    }

    int wide(int w, int h) {
      return Math.round(this.w * scale(w, h));
    }

    int high(int w, int h) {
      return Math.round((this == TARGET ? hud.targetHeight() : this.h) * scale(w, h));
    }

    int px(int w, int h) {
      int mx = w - wide(w, h);
      return tile().x >= 0
          ? (int) Math.round(mx * tile().x)
          : x == 0
              ? mx / 2
              : x < 0
                  ? mx - 7 + Math.round((x + 7) * Math.min(1f, Math.min(w / 785f, h / 430f)))
                  : 7 + Math.round((x - 7) * Math.min(1f, Math.min(w / 785f, h / 430f)));
    }

    int py(int w, int h) {
      int my = h - high(w, h);
      if (tile().y < 0 && (this == BAG || this == ARMOR) && w / 2 - 110 < BAG.wide(w, h) + 7)
        return Math.max(0, my - 54 - (this == ARMOR ? BAG.high(w, h) + 4 : 0));
      if (this == TARGET && tile().y < 0) return Math.max(0, my - 59);
      return tile().y >= 0
          ? (int) Math.round(my * tile().y)
          : y < 0
              ? my + Math.round(y * Math.min(1f, Math.min(w / 785f, h / 430f)))
              : Math.round(y * Math.min(1f, Math.min(w / 785f, h / 430f)));
    }

    void draw(DrawContext g, Runnable render) {
      if (tile().hidden) return;
      shown = true;
      Ink.opacity = tile().opacity;
      int width = g.getScaledWindowWidth(), height = g.getScaledWindowHeight();
      var m = g.getMatrices();
      m.pushMatrix();
      m.translate(px(width, height), py(width, height));
      m.scale(scale(width, height));
      try {
        render.run();
      } finally {
        Ink.opacity = 80;
        m.popMatrix();
      }
    }
  }

  private final Screen back;
  private Part moving;
  private double dx, dy;

  LayoutScreen(Screen back) {
    super(Text.literal("Редактор HUD"));
    this.back = back;
  }

  @Override
  public boolean shouldPause() {
    return false;
  }

  @Override
  public void renderBackground(DrawContext g, int x, int y, float dt) {
    g.fill(0, 0, width, height, 0x99061222);
  }

  @Override
  public void close() {
    cfg.save();
    client.setScreen(back);
  }

  private Part hit(double x, double y) {
    Part found = null;
    for (Part p : Part.values()) {
      int l = p.px(width, height), t = p.py(width, height);
      if (x >= l && y >= t && x < l + p.wide(width, height) && y < t + p.high(width, height))
        found = p;
    }
    return found;
  }

  @Override
  public boolean mouseClicked(Click c, boolean dbl) {
    Part p = hit(c.x(), c.y());
    if (p == null) return false;
    if (c.button() == 1) p.tile().hidden = !p.tile().hidden;
    else if (c.button() == 0) {
      moving = p;
      p.tile().group = "";
      dx = c.x() - p.px(width, height);
      dy = c.y() - p.py(width, height);
    }
    return true;
  }

  @Override
  public boolean mouseDragged(Click c, double x, double y) {
    if (moving == null) return false;
    moving.tile().x = Math.clamp((c.x() - dx) / (width - moving.wide(width, height)), 0, 1);
    moving.tile().y = Math.clamp((c.y() - dy) / (height - moving.high(width, height)), 0, 1);
    return true;
  }

  @Override
  public boolean mouseReleased(Click c) {
    moving = null;
    return true;
  }

  @Override
  public boolean mouseScrolled(double x, double y, double sx, double sy) {
    var p = hit(x, y);
    if (p == null) return false;
    p.tile().scale = Math.clamp(p.tile().scale + (sy > 0 ? 5 : -5), 60, 150);
    return true;
  }

  @Override
  public boolean keyPressed(KeyInput k) {
    if (k.key() == GLFW_KEY_R) {
      cfg.layout.clear();
      moving = null;
      return true;
    }
    if (k.key() == GLFW_KEY_ENTER) {
      close();
      return true;
    }
    return super.keyPressed(k);
  }

  @Override
  public void render(DrawContext g, int mx, int my, float dt) {
    for (int x = width / 2 % 16; x < width; x += 16) rect(g, x, 0, 1, height, 0x16b8c5dd);
    for (int y = height / 2 % 16; y < height; y += 16) rect(g, 0, y, width, 1, 0x16b8c5dd);
    Part hover = moving == null ? hit(mx, my) : moving;
    int mid = width / 2;
    if (moving == null) {
      int top = height / 2 - 48;
      box(g, mid - 66, top, 132, 94, 0xf315151a);
      center(g, "Редактор HUD", mid, top + 9, cfg.accent());
      String[] lines = {
        "ЛКМ · переместить",
        "ПКМ · скрыть / вернуть",
        "Колесо · масштаб",
        "R · сбросить сетку",
        "Esc · готово"
      };
      for (int i = 0; i < lines.length; i++)
        center(g, lines[i], mid, top + 27 + i * 12, i == 4 ? PAPER : MUTED);
    }
    for (Part p : Part.values()) {
      int x = p.px(width, height),
          y = p.py(width, height),
          w = p.wide(width, height),
          h = p.high(width, height);
      int a = p.tile().hidden ? 0xffab8c98 : p == hover ? PAPER : cfg.accent();
      Face.round(g, x, y, w, h, 5, a);
      Face.round(g, x + 1, y + 1, w - 2, h - 2, 4, p.tile().hidden ? 0xff392631 : 0xff18191f);
      String label = (p.tile().hidden ? "× " : "") + p.title;
      if (p == hover) label += " " + p.tile().scale + "%";
      center(g, fit(label, w - 4), x + w / 2, y + h / 2 - 4, a);
    }
  }
}
