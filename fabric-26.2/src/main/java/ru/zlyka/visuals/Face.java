package ru.zlyka.visuals;

import java.io.*;
import java.util.*;

// Manrope and line icons share a filtered texture. No native font dependency at runtime.
final class Face {
  private static final net.minecraft.resources.Identifier ATLAS =
      net.minecraft.resources.Identifier.fromNamespaceAndPath("zlvisuals", "atlas.png");
  private static final net.minecraft.resources.Identifier HD =
      net.minecraft.resources.Identifier.fromNamespaceAndPath("zlvisuals", "atlas4k.png");

  private record Letter(int cell, float advance) {}

  private static final Map<Character, Letter> plain = new HashMap<>(), heavy = new HashMap<>();

  static {
    try (var r =
        new BufferedReader(
            new InputStreamReader(
                Face.class.getResourceAsStream("/assets/zlvisuals/widths.txt"),
                java.nio.charset.StandardCharsets.UTF_8))) {
      String s;
      while ((s = r.readLine()) != null) {
        String[] p = s.split(" ");
        char c = (char) Integer.parseInt(p[0]);
        float w = Float.parseFloat(p[2]);
        if (w > 0)
          (plain.containsKey(c) ? heavy : plain).put(c, new Letter(Integer.parseInt(p[1]), w));
      }
    } catch (IOException ex) {
      throw new ExceptionInInitializerError(ex);
    }
  }

  private static Letter get(char c, boolean bold) {
    return (bold ? heavy : plain).get(c);
  }

  static float measure(String s, float size, boolean bold) {
    float w = 0;
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      Letter a = get(c, bold);
      w += a != null ? a.advance : Ink.font().width(String.valueOf(c)) * 2.5f;
    }
    return w * size / 24;
  }

  static String clip(String s, int max, float size, boolean bold) {
    if (measure(s, size, bold) <= max) return s;
    float space = max - measure("…", size, bold);
    int i = 0;
    for (; i < s.length(); i++) {
      space -= measure(s.substring(i, i + 1), size, bold);
      if (space < 0) break;
    }
    return i == 0 ? "" : s.substring(0, i) + "…";
  }

  static void print(
      net.minecraft.client.gui.GuiGraphicsExtractor g,
      String s,
      float x,
      float y,
      float size,
      boolean bold,
      int color) {
    var m = g.pose();
    m.pushMatrix();
    m.translate(x, y);
    m.scale(size / 24f);
    m.translate(-3, -4);
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      var a = get(c, bold);
      if (a == null) {
        String other = String.valueOf(c);
        m.pushMatrix();
        m.translate(3, 5);
        m.scale(2.5f);
        g.text(Ink.font(), other, 0, 0, color, false);
        m.popMatrix();
        m.translate(Ink.font().width(other) * 2.5f, 0);
        continue;
      }
      if (c != ' ') sprite(g, 0, 0, 32, 32, a.cell % 32 * 32, a.cell / 32 * 32, 32, 32, color);
      m.translate(a.advance, 0);
    }
    m.popMatrix();
  }

  private static void sprite(
      net.minecraft.client.gui.GuiGraphicsExtractor g,
      int x,
      int y,
      int w,
      int h,
      int u,
      int v,
      int sw,
      int sh,
      int color) {
    g.blit(
        net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED,
        Lobby.hd() ? HD : ATLAS,
        x,
        y,
        (float) u,
        (float) v,
        w,
        h,
        sw,
        sh,
        1024,
        1024,
        color);
  }

  static void icon(
      net.minecraft.client.gui.GuiGraphicsExtractor g, int id, int x, int y, int size, int color) {
    sprite(g, x, y, size, size, id * 64, 512, 64, 64, color);
  }

  static void round(
      net.minecraft.client.gui.GuiGraphicsExtractor g,
      int x,
      int y,
      int w,
      int h,
      int radius,
      int color) {
    int r = Math.min(radius, Math.min(w, h) / 2);
    if (r < 1) {
      Ink.rect(g, x, y, w, h, color);
      return;
    }
    if (w == h && w == 2 * r) {
      sprite(g, x, y, w, h, 2, 450, 60, 60, color);
      return;
    }
    Ink.rect(g, x + r, y, w - 2 * r, h, color);
    for (int i = 0; i < 2; i++) {
      int u = 2 + i * 30, dx = x + i * (w - r);
      Ink.rect(g, dx, y + r, r, h - 2 * r, color);
      sprite(g, dx, y, r, r, u, 450, 30, 30, color);
      sprite(g, dx, y + h - r, r, r, u, 480, 30, 30, color);
    }
  }
}
