package ru.zlyka.visuals;

import static org.lwjgl.glfw.GLFW.*;
import static ru.zlyka.visuals.Ink.*;
import static ru.zlyka.visuals.ZL.*;

final class LayoutScreen extends net.minecraft.client.gui.screens.Screen {
  enum Part {
    BRAND("Статус", 240, 21, 7, 7),
    TARGET("Цель", 170, 114, 0, -94),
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
    SUPPLIES("Запасы", 148, 24, 7, 217),
    COMPASS("Компас", 176, 23, 0, 96),
    SESSION("Сессия", 144, 38, 7, 250),
    NEAR("Игроки", 130, 66, 7, 297),
    HELD("Предмет", 144, 29, 7, 370),
    PORTAL("Портал", 134, 20, 7, 404),
    BINDS("Бинды", 125, 78, -7, 181),
    TNT("Таймер TNT", 108, 23, 0, 126),
    MEDIA("Музыка", 148, 24, 0, 154),
    INSPECT("Дальномер", 148, 34, 0, 146),
    LIGHTS("Освещение", 130, 23, 7, 143),
    FRAMES("График FPS", 128, 40, 7, 95),
    BOW("Натяжение", 100, 25, 0, 239);
    boolean shown;
    private long enter;
    private boolean previous;

    void frame() {
      previous = shown;
      shown = false;
    }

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

    boolean enabled() {
      return !tile().hidden && (this != TARGET || cfg.hud) && (this != MEAL || cfg.food);
    }

    void toggle() {
      boolean on = !enabled();
      tile().hidden = !on;
      if (this == TARGET) cfg.hud = on;
      if (this == MEAL) cfg.food = on;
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

    void draw(net.minecraft.client.gui.GuiGraphicsExtractor g, Runnable render) {
      if (tile().hidden) return;
      if (!previous) enter = System.nanoTime();
      shown = true;
      Ink.opacity = tile().opacity;
      int width = g.guiWidth(), height = g.guiHeight();
      var m = g.pose();
      m.pushMatrix();
      m.translate(px(width, height), py(width, height));
      m.scale(scale(width, height));
      if (Feature.MOTION.on()
          && net.minecraft.client.Minecraft.getInstance().gui.screen() == null) {
        float t =
            Math.min(1f, (System.nanoTime() - enter) * (.4f + .1f * cfg.motionSpeed) / 240000000f);
        float remaining = (1 - t) * (1 - t) * (1 - t);
        float k = 1 - .12f * remaining;
        m.translate(this.w * .5f * (1 - k), 8 * remaining);
        m.scale(k);
      }
      try {
        render.run();
      } finally {
        Ink.opacity = 80;
        m.popMatrix();
      }
    }
  }

  private final net.minecraft.client.gui.screens.Screen back;
  private Part moving;
  private double dx, dy;

  LayoutScreen(net.minecraft.client.gui.screens.Screen back) {
    super(net.minecraft.network.chat.Component.literal("Редактор HUD"));
    this.back = back;
  }

  @Override
  public boolean isPauseScreen() {
    return false;
  }

  @Override
  public void extractBackground(
      net.minecraft.client.gui.GuiGraphicsExtractor g, int x, int y, float dt) {
    g.fill(0, 0, width, height, 0x99061222);
  }

  @Override
  public void onClose() {
    cfg.save();
    minecraft.gui.setScreen(back);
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
  public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent c, boolean dbl) {
    Part p = hit(c.x(), c.y());
    if (p == null) return false;
    if (c.button() == 1) p.toggle();
    else if (c.button() == 0) {
      moving = p;
      p.tile().group = "";
      dx = c.x() - p.px(width, height);
      dy = c.y() - p.py(width, height);
    }
    return true;
  }

  @Override
  public boolean mouseDragged(net.minecraft.client.input.MouseButtonEvent c, double x, double y) {
    if (moving == null) return false;
    moving.tile().x = Math.clamp((c.x() - dx) / (width - moving.wide(width, height)), 0, 1);
    moving.tile().y = Math.clamp((c.y() - dy) / (height - moving.high(width, height)), 0, 1);
    return true;
  }

  @Override
  public boolean mouseReleased(net.minecraft.client.input.MouseButtonEvent c) {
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
  public boolean keyPressed(net.minecraft.client.input.KeyEvent k) {
    if (k.key() == GLFW_KEY_R) {
      cfg.layout.clear();
      cfg.hud = cfg.food = true;
      moving = null;
      return true;
    }
    if (k.key() == GLFW_KEY_ENTER) {
      onClose();
      return true;
    }
    return super.keyPressed(k);
  }

  @Override
  public void extractRenderState(
      net.minecraft.client.gui.GuiGraphicsExtractor g, int mx, int my, float dt) {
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
    hud.paint(g);
    for (Part p : Part.values()) {
      int x = p.px(width, height),
          y = p.py(width, height),
          w = p.wide(width, height),
          h = p.high(width, height);
      boolean enabled = p.enabled();
      int a = enabled ? p == hover ? PAPER : cfg.accent() : 0xffdf98ae;
      if (!enabled || !p.shown || p == Part.MEAL || p == Part.ROUTE || p == Part.MODES) {
        String label = (enabled ? "" : "× ") + p.title;
        if (!enabled || !p.shown) {
          Face.round(g, x, y, w, h, 4, enabled ? 0x99101524 : 0xa8261725);
          center(g, fit(label, w - 4), x + w / 2, y + h / 2 - 4, a);
        } else if (p == Part.MEAL) {
          text(g, label, x + 3, y + h - 10, a);
        }
      }
      g.outline(x, y, w, h, p == hover ? PAPER : GlowMesh.alpha(a, .56));
    }
    if (hover != null) {
      String label = hover.title + "  •  " + hover.tile().scale + " %";
      int sw = width(label) + 12;
      int xx = Math.clamp(mx - sw / 2, 1, Math.max(1, width - sw - 1)),
          yy = my < 26 ? my + 9 : my - 21;
      box(g, xx, yy, sw, 16, 0xfc12182a);
      text(g, label, xx + 6, yy + 4, PAPER);
    }
  }
}
