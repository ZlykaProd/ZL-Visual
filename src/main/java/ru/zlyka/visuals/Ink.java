package ru.zlyka.visuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

final class Ink {
  static void glyph(DrawContext g, int x, int y, int color, int... rows) {
    for (int i = 0; i < rows.length; i++)
      for (int j = 0; j < 7; j++)
        if ((rows[i] & (64 >> j)) != 0) rect(g, x + j, y + i, 1, 1, color);
  }

  static final int PAPER = 0xffedf5fb,
      MUTED = 0xffa4b1c6,
      SUB = 0xff8899b1,
      WARN = 0xffffbb73,
      RED = 0xffff7884;
  static final int GLASS = 0xe4121926;

  static TextRenderer font() {
    return MinecraftClient.getInstance().textRenderer;
  }

  static int width(String s) {
    return font().getWidth(s);
  }

  static String fit(String s, int w) {
    if (w <= 4) return "";
    return width(s) <= w ? s : font().trimToWidth(s, w - width("…")) + "…";
  }

  static void rect(DrawContext g, int x, int y, int w, int h, int color) {
    if (w > 0 && h > 0) g.fill(x, y, x + w, y + h, color);
  }

  static void box(DrawContext g, int x, int y, int w, int h, int color) {
    if (w < 6 || h < 6) {
      rect(g, x, y, w, h, color);
      return;
    }
    rect(g, x + 2, y, w - 4, 1, color);
    rect(g, x + 1, y + 1, w - 2, 1, color);
    rect(g, x, y + 2, w, h - 4, color);
    rect(g, x + 1, y + h - 2, w - 2, 1, color);
    rect(g, x + 2, y + h - 1, w - 4, 1, color);
  }

  static void text(DrawContext g, String s, int x, int y, int color) {
    g.drawText(font(), s, x, y, color, false);
  }

  static void end(DrawContext g, String s, int x, int y, int color) {
    text(g, s, x - width(s), y, color);
  }

  static void center(DrawContext g, String s, int x, int y, int color) {
    text(g, s, x - width(s) / 2, y, color);
  }

  static void bar(DrawContext g, int x, int y, int w, int h, float fraction, int color) {
    rect(g, x, y, w, h, 0xff38455a);
    rect(g, x, y, Math.round(w * Math.clamp(fraction, 0f, 1f)), h, color);
  }

  static void logo(DrawContext g, int x, int y, int color) {
    rect(g, x, y, 11, 3, color);
    rect(g, x, y + 10, 11, 3, color);
    for (int i = 0; i < 8; i++) rect(g, x + 7 - i, y + 2 + i, 4, 1, color);
    rect(g, x + 13, y, 3, 13, PAPER);
    rect(g, x + 13, y + 10, 9, 3, PAPER);
  }
}
