package ru.zlyka.visuals;

import static ru.zlyka.visuals.Ink.*;
import static ru.zlyka.visuals.ZL.cfg;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.state.SkyRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Arm;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.world.dimension.DimensionType;

public final class Visuals {
  public static boolean replacesEffects() {
    var c = net.minecraft.client.MinecraftClient.getInstance();
    return cfg != null
        && !cfg.keepIcons
        && !LayoutScreen.Part.POTIONS.tile().hidden
        && c.currentScreen == null
        && c.player != null
        && c.player.getStatusEffects().size() <= 4;
  }

  public static boolean gauges() {
    return cfg != null && cfg.gauges;
  }

  public static void gauge(DrawContext g, int x, int y, boolean hp, int amount, int max) {
    int tint = hp ? RED : WARN;
    box(g, x, y, 81, 10, GLASS);
    if (hp) glyph(g, x + 3, y + 1, tint, 54, 127, 127, 127, 62, 28, 8);
    else glyph(g, x + 3, y + 1, tint, 14, 31, 31, 30, 8, 48, 80);
    bar(g, x + 13, y + 3, 51, 4, amount / (float) max, tint);
    for (int i = 1; i < 10; i++) rect(g, x + 13 + 5 * i, y + 3, 1, 4, 0x55202432);
    end(g, "" + amount, x + 79, y + 1, PAPER);
  }

  static final String[] SKIES = {"Обычное", "Аврора", "Сумерки", "Закат", "Космос"},
      LIGHTS = {"Обычный", "Лёд", "Сирень", "Тепло", "Мята"},
      SWINGS = {"Обычная", "Взмах", "Выпад", "Срез", "Поворот"};
  static final int[] SKY = {0, 0x269ea0, 0x674597, 0xf17b61, 0x141438},
      LIGHT = {0, 0x91ceff, 0xd398ff, 0xffbb82, 0x7affda};

  static int mix(int a, int b) {
    int result = a & 0xff000000;
    for (int i = 0; i < 24; i += 8)
      result |= (((a >> i & 255) * (10 - cfg.strength) + (b >> i & 255) * cfg.strength) / 10) << i;
    return result;
  }

  public static void sky(SkyRenderState state) {
    if (cfg == null || state.skybox != DimensionType.Skybox.OVERWORLD) return;
    if (cfg.sky != 0) state.skyColor = mix(state.skyColor, SKY[cfg.sky]);
    if (cfg.stars > 0) state.starBrightness = cfg.stars * .1f;
  }

  public static int light(int v) {
    return cfg == null || cfg.light == 0 ? v : mix(v, LIGHT[cfg.light]);
  }

  public static void hands(MatrixStack m, Arm arm) {
    if (cfg == null) return;
    boolean r = arm == Arm.RIGHT;
    m.translate(
        (r ? cfg.rightX : cfg.leftX) * .022f,
        (r ? cfg.rightY : cfg.leftY) * .022f,
        (r ? cfg.rightZ : cfg.leftZ) * .022f);
  }

  public static boolean swing(MatrixStack m, int sign, float t) {
    if (cfg == null || cfg.swing == 0) return false;
    float hit = (float) Math.sin(Math.PI * Math.pow(t, .67)) * cfg.power / 7f;
    float arc = (float) Math.sin(2 * Math.PI * t) * cfg.power / 7f;
    switch (cfg.swing) {
      case 1 -> {
        m.translate(-.25f * hit * sign, .12f * arc, -.12f * hit);
        m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-53 * hit * sign));
        m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-66 * hit));
      }
      case 2 -> {
        m.translate(-.18f * sign * hit, .09f * hit, -.48f * hit);
        m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-68 * hit));
      }
      case 3 -> {
        m.translate(-.38f * sign * hit, .125f * arc, 0);
        m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(73 * hit * sign));
        m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-45 * hit));
      }
      case 4 -> {
        m.translate(-sign * .19f * hit, .14f * hit, -.14f * hit);
        m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-360 * t * sign));
        m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(27 * arc * sign));
      }
    }
    return true;
  }

  public static boolean barSkin(DrawContext g, Identifier id, int x, int y, int w, int h) {
    if (cfg == null || !cfg.styled) return false;
    switch (id.getPath()) {
      case "hud/hotbar" -> {
        box(g, x - 2, y - 1, w + 4, h + 1, 0xd70c0c10);
        for (int i = 0; i < 9; i++) {
          int dx = x + 2 + i * 20;
          box(g, dx, y + 1, 18, 19, 0xbf222329);
          rect(g, dx, y + 20, 18, 1, cfg.tone(i * .048) & 0x69ffffff);
        }
      }
      case "hud/hotbar_selection" -> {
        int a = cfg.accent();
        box(g, x + 1, y, 22, 23, a);
        box(g, x + 2, y + 1, 20, 21, 0xff1a1b22);
        box(g, x + 2, y + 1, 20, 21, (a & 0xffffff) | 0x48000000);
        rect(g, x + 7, y, 10, 2, 0xfff6ffff);
      }
      case "hud/hotbar_offhand_left", "hud/hotbar_offhand_right" -> {
        box(g, x + 1, y + 1, w - 2, h - 2, GLASS);
        rect(g, x + 5, y + 2, w - 10, 1, cfg.accent());
      }
      default -> {
        return false;
      }
    }
    return true;
  }
}
