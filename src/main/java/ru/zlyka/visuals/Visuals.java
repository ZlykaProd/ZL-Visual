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
  private static final Motion selection = new Motion(),
      health = new Motion(),
      hunger = new Motion();

  static void reset() {
    selection.reset();
    health.reset();
    hunger.reset();
  }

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
    int tint = hp ? RED : 0xffffce77;
    float progress = (hp ? health : hunger).follow(amount / (float) max, 15);
    box(g, x, y, 81, 10, GLASS);
    if (hp) glyph(g, x + 3, y + 1, tint, 54, 127, 127, 127, 62, 28, 8);
    else glyph(g, x + 3, y + 1, tint, 14, 31, 31, 30, 8, 48, 80);
    bar(g, x + 13, y + 3, 51, 4, progress, tint);
    for (int i = 1; i < 10; i++) rect(g, x + 13 + 5 * i, y + 3, 1, 4, 0x55202432);
    end(g, "" + amount, x + 79, y + 1, PAPER);
  }

  static final String[] SKIES = {"Обычное", "Аврора", "Сумерки", "Закат", "Космос"},
      LIGHTS = {"Обычный", "Лёд", "Сирень", "Тепло", "Мята"},
      SWINGS = HandPose.STYLES;
  static final int[] SKY = {0, 0x269ea0, 0x674597, 0xf17b61, 0x141438},
      LIGHT = {0, 0x91ceff, 0xd398ff, 0xffbb82, 0x7affda};

  static int mix(int a, int b) {
    int result = a & 0xff000000;
    for (int i = 0; i < 24; i += 8)
      result |= (((a >> i & 255) * (10 - cfg.strength) + (b >> i & 255) * cfg.strength) / 10) << i;
    return result;
  }

  private static final int[][] BIOMES = {
    {0x9add69, 0x83dbc7, 0xf6b9d1},
    {0x79c33c, 0x238dde, 0x579b30},
    {0xd7a24a, 0x49859b, 0xdb6822},
    {0xe3f6ff, 0x7dc7f8, 0xc0e1ee}
  };
  private static volatile int landscape = -1;

  static void season(net.minecraft.client.MinecraftClient c) {
    int selected = Feature.SEASON.on() ? cfg.season : -1;
    if (landscape == selected || c.currentScreen != null) return;
    landscape = selected;
    c.worldRenderer.reload();
  }

  public static int biome(int original, net.minecraft.world.biome.ColorResolver resolver) {
    int style = landscape;
    if (style < 0) return original;
    int index =
        resolver == net.minecraft.client.color.world.BiomeColors.GRASS_COLOR
            ? 0
            : resolver == net.minecraft.client.color.world.BiomeColors.WATER_COLOR
                ? 1
                : (resolver == net.minecraft.client.color.world.BiomeColors.FOLIAGE_COLOR
                        || resolver
                            == net.minecraft.client.color.world.BiomeColors.DRY_FOLIAGE_COLOR)
                    ? 2
                    : -1;
    if (index < 0) return original;
    int tone = BIOMES[style][index];
    return (original & 0xff000000) | (((original & 0xfefefe) + (tone & 0xfefefe)) >> 1);
  }

  public static int clouds(int original) {
    return cfg == null || cfg.cloudHue == 0
        ? original
        : mix(original, Config.COLORS[cfg.cloudHue - 1]);
  }

  public static void sky(SkyRenderState state) {
    if (cfg == null || state.skybox != DimensionType.Skybox.OVERWORLD) return;
    if (cfg.ambient && cfg.worldTime != 0) {
      float a = (cfg.worldTime - 2) * (float) Math.PI * .5f;
      state.sunAngle = state.moonAngle = state.starAngle = a;
      state.skyColor = new int[] {0, 0xffca7497, 0xff69b1ff, 0xffe0794a, 0xff0a1234}[cfg.worldTime];
      state.starBrightness = cfg.worldTime == 4 ? 1 : 0;
    }
    if (cfg.ambient && cfg.weather != 0) state.rainGradient = cfg.weather == 1 ? 0 : .65f;
    if (Feature.SEASON.on())
      state.skyColor =
          mix(
              state.skyColor,
              new int[] {0xffa4dfec, 0xff69b8ff, 0xffefad73, 0xffc7e9ff}[cfg.season]);
    if (cfg.customSky)
      state.skyColor = mix(state.skyColor, 0xff000000 | cfg.red << 16 | cfg.green << 8 | cfg.blue);
    else if (cfg.sky != 0) state.skyColor = mix(state.skyColor, SKY[cfg.sky]);
    state.starAngle += (float) Math.toRadians(cfg.starRotation);
    if (cfg.stars > 0) state.starBrightness = cfg.stars * .1f;
  }

  public static int light(int v) {
    return cfg == null || cfg.light == 0 ? v : mix(v, LIGHT[cfg.light]);
  }

  public static void hands(MatrixStack m, Arm arm) {
    if (cfg == null) return;
    boolean r = arm == Arm.RIGHT;
    if (!(r ? Feature.HAND_R : Feature.HAND_L).on()) return;
    float scale = (r ? cfg.rightScale : cfg.leftScale) * .01f;
    float x = (r ? cfg.rightX : cfg.leftX) * .022f;
    float y = (r ? cfg.rightY : cfg.leftY) * .022f;
    float z = (r ? cfg.rightZ : cfg.leftZ) * .022f;
    float angle = wristAngle(r);
    if (Feature.HANDS.on()) {
      double t = System.nanoTime() / 4.1e8;
      y += (float) Math.sin(t) * .004f * cfg.armSway;
    }
    // Place the wrist in camera space first. Scale and rotate around the resting grip.
    float pivot = r ? .56f : -.56f;
    m.translate(x + pivot, y - .52f, z - .72f);
    m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(angle));
    m.scale(scale, scale, scale);
    m.translate(-pivot, .52f, .72f);
  }

  private static float wristAngle(boolean right) {
    if (!(right ? Feature.HAND_R : Feature.HAND_L).on()) return 0;
    float angle = right ? cfg.swingR : cfg.swingL;
    if (Feature.HANDS.on())
      angle += (float) Math.cos(System.nanoTime() / 4.1e8) * cfg.armSway * .34f;
    return angle;
  }

  private static long previewStart;

  static void preview() {
    previewStart = System.nanoTime();
  }

  static void cancelPreview() {
    previewStart = 0;
  }

  static boolean previewing() {
    return previewStart != 0 && System.nanoTime() - previewStart < 2100000000L;
  }

  public static boolean steadyGrip() {
    return cfg != null && cfg.steadyGrip && cfg.swing != 0;
  }

  public static boolean swing(MatrixStack m, int sign, float t, Arm arm) {
    return animate(m, sign, t, arm, false);
  }

  public static boolean punch(MatrixStack m, float t, Arm arm) {
    return animate(m, arm == Arm.RIGHT ? 1 : -1, t, arm, true);
  }

  private static boolean animate(MatrixStack m, int sign, float t, Arm arm, boolean empty) {
    if (cfg == null || cfg.swing == 0) return false;
    if (previewing()) {
      var p = net.minecraft.client.MinecraftClient.getInstance().player;
      if (p != null && arm == p.getMainArm())
        t = (System.nanoTime() - previewStart) % 1050000000L / 1050000000f;
    }
    if (t <= 0 || t >= 1) return true;
    var pose =
        HandPose.at(cfg.swing, t, cfg.power, cfg.swingTempo, cfg.swingLift, sign)
            .local(wristAngle(arm == Arm.RIGHT));
    m.translate(pose.x(), pose.y(), pose.z());
    if (empty) {
      // A fist can follow the same path, but must stay attached to the forearm.
      m.translate(sign * .64f, -.60f, -.72f);
      m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(pose.yaw() * .6f));
      m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(pose.pitch() * .4f));
      m.translate(-sign * .64f, .60f, .72f);
      return true;
    }
    m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(pose.roll()));
    m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(pose.yaw()));
    m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(pose.pitch()));
    return true;
  }

  public static boolean barSkin(DrawContext g, Identifier id, int x, int y, int w, int h) {
    if (cfg == null || !cfg.styled) return false;
    switch (id.getPath()) {
      case "hud/hotbar" -> {
        box(g, x - 2, y - 1, w + 4, h + 1, GLASS);
        for (int i = 0; i < 9; i++) {
          int dx = x + 2 + i * 20;
          box(g, dx, y + 1, 18, 19, 0xbf222329);
          if (cfg.hotbarNumbers) Face.print(g, "" + (i + 1), dx + 1, y + 1, 7, true, 0xb0ffffff);
        }
      }
      case "hud/hotbar_selection" -> {
        var player = net.minecraft.client.MinecraftClient.getInstance().player;
        if (player != null) {
          int slot = player.getInventory().getSelectedSlot();
          x += Math.round((selection.follow(slot, 22) - slot) * 20);
        }
        int a = cfg.accent();
        box(g, x + 1, y, 22, 23, a);
        box(g, x + 2, y + 1, 20, 21, 0xff1a1b22);
        box(g, x + 2, y + 1, 20, 21, (a & 0xffffff) | 0x48000000);
        spectrum(g, x + 5, y, 14, 2, .04);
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
