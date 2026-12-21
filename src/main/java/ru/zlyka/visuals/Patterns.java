package ru.zlyka.visuals;

import java.util.ArrayList;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.*;
import net.minecraft.util.math.Vec3d;

final class Patterns {
  static final String[][] NAMES = {
    {"Без узора", "Лотос", "Схема", "Руны", "Луна"},
    {"Без узора", "Звёзды", "Сердца", "Бабочки", "Снежинки"},
    {"Без узора", "Перья", "Дракон", "Мотылёк", "Кристалл"},
    {"Без узора", "Трещины", "Галактика", "Соты", "Лёд", "По эффекту"}
  };
  private static final net.minecraft.util.Identifier ATLAS = ZL.id("patterns.png");
  private static final net.minecraft.util.Identifier HD = ZL.id("patterns4k.png");

  private record Quad(int tile, Vec3d a, Vec3d b, Vec3d c, Vec3d d, int first, int second) {}

  private final ArrayList<Quad> quads = new ArrayList<>();
  private final Vec3d eye;

  Patterns(WorldRenderContext ctx) {
    eye = ctx.worldState().cameraRenderState.pos;
  }

  static void preview(DrawContext g, int tile, int x, int y, int size, int tint) {
    if (tile < 0 || tile >= 16) return;
    g.drawTexture(
        RenderPipelines.GUI_TEXTURED,
        Lobby.hd() ? HD : ATLAS,
        x,
        y,
        (float) (tile % 4 * 256 + 1),
        (float) (tile / 4 * 256 + 1),
        size,
        size,
        254,
        254,
        1024,
        1024,
        tint);
  }

  void quad(int tile, Vec3d a, Vec3d b, Vec3d c, Vec3d d, int first, int second) {
    if (tile < 0 || tile >= 16 || quads.size() >= 256) return;
    quads.add(new Quad(tile, a, b, c, d, first, second));
  }

  void ring(
      int pattern, Vec3d center, double radius, double spin, int tint, int end, double alpha) {
    if (pattern == 0 || alpha <= 0) return;
    var right = new Vec3d(Math.cos(spin) * radius, 0, Math.sin(spin) * radius);
    var up = new Vec3d(-right.z, 0, right.x);
    plane(pattern - 1, center, right, up, tint, end, alpha);
  }

  void particle(int pattern, Vec3d center, double size, double rotation, int tint, double alpha) {
    if (pattern == 0 || alpha <= .01 || size < .005) return;
    var normal = eye.subtract(center).normalize();
    var side = normal.crossProduct(new Vec3d(0, 1, 0)).normalize().multiply(size);
    var up = side.crossProduct(normal);
    double c = Math.cos(rotation), s = Math.sin(rotation);
    plane(
        pattern + 3,
        center,
        side.multiply(c).add(up.multiply(s)),
        up.multiply(c).subtract(side.multiply(s)),
        tint,
        0xffffffff,
        alpha);
  }

  void plane(int tile, Vec3d center, Vec3d right, Vec3d up, int tint, int end, double alpha) {
    var a = center.subtract(right);
    var b = center.add(right);
    quad(
        tile,
        a.add(up),
        b.add(up),
        b.subtract(up),
        a.subtract(up),
        GlowMesh.alpha(tint, alpha),
        GlowMesh.alpha(end, alpha));
  }

  static int surface(int style, int mode) {
    if (style != 5) return style;
    return switch (mode) {
      case 1 -> 1;
      case 5 -> 2;
      case 3, 6 -> 3;
      case 2 -> 4;
      default -> 0;
    };
  }

  private static void v(
      VertexConsumer out, org.joml.Matrix4f m, Vec3d p, Vec3d eye, int color, float u, float v) {
    out.vertex(m, (float) (p.x - eye.x), (float) (p.y - eye.y), (float) (p.z - eye.z))
        .color(color)
        .texture(u, v)
        .overlay(OverlayTexture.DEFAULT_UV)
        .light(0x00f000f0)
        .normal(0, 1, 0);
  }

  // Acquire the texture buffer only once the caller has finished emitting lightning vertices.
  void draw(WorldRenderContext ctx) {
    if (quads.isEmpty()) return;
    var layer = RenderLayers.entityTranslucentEmissiveNoOutline(Lobby.hd() ? HD : ATLAS);
    var out = ctx.consumers().getBuffer(layer);
    var m = ctx.matrices().peek().getPositionMatrix();
    for (var q : quads) {
      float u = (q.tile % 4 * 256 + 1) / 1024f, v = (q.tile / 4 * 256 + 1) / 1024f, d = 254 / 1024f;
      // Minecraft lights the back of a mirrored quad differently. Keep the UVs
      // anchored to the model while always drawing the face toward the camera.
      boolean front =
          q.b.subtract(q.a).crossProduct(q.d.subtract(q.a)).dotProduct(eye.subtract(q.a)) >= 0;
      v(out, m, q.a, eye, q.first, u, v);
      if (front) v(out, m, q.b, eye, q.second, u + d, v);
      else v(out, m, q.d, eye, q.first, u, v + d);
      v(out, m, q.c, eye, q.second, u + d, v + d);
      if (front) v(out, m, q.d, eye, q.first, u, v + d);
      else v(out, m, q.b, eye, q.second, u + d, v);
    }
  }
}
