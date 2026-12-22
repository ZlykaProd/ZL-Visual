package ru.zlyka.visuals;

final class Ink {
  static void glyph(
      net.minecraft.client.gui.GuiGraphicsExtractor g, int x, int y, int color, int... rows) {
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

  static net.minecraft.client.gui.Font font() {
    return net.minecraft.client.Minecraft.getInstance().font;
  }

  static int width(String s) {
    return Math.round(Face.measure(s, 9.5f, true));
  }

  static String fit(String s, int w) {
    if (w <= 4) return "";
    return Face.clip(s, w, 9.5f, true);
  }

  static void rect(
      net.minecraft.client.gui.GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
    if (w > 0 && h > 0) g.fill(x, y, x + w, y + h, color);
  }

  static void box(
      net.minecraft.client.gui.GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
    if (color == GLASS) {
      var cfg = ZL.cfg;
      int style = cfg.hudStyle;
      int r = Math.min(style == 1 ? Math.min(3, cfg.hudRadius) : cfg.hudRadius, h / 3);
      boolean panel = w >= 50 && h >= 18;
      int accent = cfg.accent();
      if (panel && style != 1) {
        Face.round(g, x - 1, y + 1, w + 2, h + 1, r + 1, 0x31030815);
        Face.round(
            g, x - 1, y - 1, w + 2, h + 2, r + 1, GlowMesh.alpha(accent, style == 0 ? .22 : .36));
      }
      int tint = style == 1 ? 0x101116 : style == 2 ? 0x182338 : 0x090d1b;
      Face.round(g, x, y, w, h, r, ((opacity * (style == 2 ? 157 : 255) / 100) << 24) | tint);
      if (panel && style == 0) {
        Face.round(
            g,
            x + 2,
            y + 2,
            w - 4,
            Math.min(h - 4, 14),
            Math.max(1, r - 2),
            GlowMesh.alpha(accent, .06));
        rect(g, x + r, y, Math.min(w - 2 * r, 24), 1, GlowMesh.alpha(accent, .49));
      }
    } else Face.round(g, x, y, w, h, 3, color);
  }

  static void spectrum(
      net.minecraft.client.gui.GuiGraphicsExtractor g,
      int x,
      int y,
      int length,
      int height,
      double phase) {
    for (int u = 0; u < length; u += 3)
      rect(
          g,
          x + u,
          y,
          Math.min(3, length - u),
          height,
          ZL.cfg.tone(phase + .23 * u / Math.max(1, length)));
  }

  static void text(
      net.minecraft.client.gui.GuiGraphicsExtractor g, String s, int x, int y, int color) {
    Face.print(g, s, x, y - 1, 9.5f, true, color);
  }

  static void end(
      net.minecraft.client.gui.GuiGraphicsExtractor g, String s, int x, int y, int color) {
    text(g, s, x - width(s), y, color);
  }

  static void center(
      net.minecraft.client.gui.GuiGraphicsExtractor g, String s, int x, int y, int color) {
    text(g, s, x - width(s) / 2, y, color);
  }

  static void bar(
      net.minecraft.client.gui.GuiGraphicsExtractor g,
      int x,
      int y,
      int w,
      int h,
      float fraction,
      int color) {
    rect(g, x, y, w, h, 0xff38455a);
    rect(g, x, y, Math.round(w * Math.clamp(fraction, 0f, 1f)), h, color);
  }

  static void logo(net.minecraft.client.gui.GuiGraphicsExtractor g, int x, int y, int color) {
    rect(g, x, y, 11, 3, color);
    rect(g, x, y + 10, 11, 3, color);
    for (int i = 0; i < 8; i++) rect(g, x + 7 - i, y + 2 + i, 4, 1, color);
    rect(g, x + 13, y, 3, 13, PAPER);
    rect(g, x + 13, y + 10, 9, 3, PAPER);
  }
}
