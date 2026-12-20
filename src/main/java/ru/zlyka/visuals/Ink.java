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
      MUTED = 0xffb3b4be,
      SUB = 0xff93959e,
      WARN = 0xffffbb73,
      RED = 0xffff7884;
  static int opacity = 80;
  static final int GLASS = 0xd212141a;

  static TextRenderer font() {
    return MinecraftClient.getInstance().textRenderer;
  }

  static int width(String s) {
    return Math.round(Face.measure(s, 9.5f, true));
  }

  static String fit(String s, int w) {
    if (w <= 4) return "";
    return Face.clip(s, w, 9.5f, true);
  }

  static void rect(DrawContext g, int x, int y, int w, int h, int color) {
    if (w > 0 && h > 0) g.fill(x, y, x + w, y + h, color);
  }

  static void box(DrawContext g, int x, int y, int w, int h, int color) {
    if (color == GLASS) {
      Face.round(g, x - 1, y + 1, w + 2, h + 1, 6, 0x26000000);
      Face.round(g, x, y, w, h, 6, ((opacity * 255 / 100) << 24) | 0x0a0e1e);
    } else Face.round(g, x, y, w, h, 3, color);
  }

  static void text(DrawContext g, String s, int x, int y, int color) {
    Face.print(g, s, x, y - 1, 9.5f, true, color);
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
