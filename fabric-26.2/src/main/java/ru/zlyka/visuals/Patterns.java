package ru.zlyka.visuals;

import java.util.ArrayList;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;

final class Patterns {
  static final String[][] NAMES = {
    {"Без узора", "Лотос", "Схема", "Руны", "Луна"},
    {"Без узора", "Звёзды", "Сердца", "Бабочки", "Снежинки"},
    {"Без узора", "Перья", "Дракон", "Мотылёк", "Кристалл"},
    {"Без узора", "Трещины", "Галактика", "Соты", "Лёд", "По эффекту"}
  };
  private static final net.minecraft.resources.Identifier ATLAS = ZL.id("patterns.png");
  private static final net.minecraft.resources.Identifier HD = ZL.id("patterns4k.png");

  private record Quad(
      int tile,
      net.minecraft.world.phys.Vec3 a,
      net.minecraft.world.phys.Vec3 b,
      net.minecraft.world.phys.Vec3 c,
      net.minecraft.world.phys.Vec3 d,
      int first,
      int second) {}

  private final ArrayList<Quad> quads = new ArrayList<>();
  private final net.minecraft.world.phys.Vec3 eye;

  Patterns(LevelRenderContext ctx) {
    eye = ctx.levelState().cameraRenderState.pos;
  }

  static void preview(
      net.minecraft.client.gui.GuiGraphicsExtractor g, int tile, int x, int y, int size, int tint) {
    if (tile < 0 || tile >= 16) return;
    g.blit(
        net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED,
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

  void quad(
      int tile,
      net.minecraft.world.phys.Vec3 a,
      net.minecraft.world.phys.Vec3 b,
      net.minecraft.world.phys.Vec3 c,
      net.minecraft.world.phys.Vec3 d,
      int first,
      int second) {
    if (tile < 0 || tile >= 16 || quads.size() >= 256) return;
    quads.add(new Quad(tile, a, b, c, d, first, second));
  }

  void ring(
      int pattern,
      net.minecraft.world.phys.Vec3 center,
      double radius,
      double spin,
      int tint,
      int end,
      double alpha) {
    if (pattern == 0 || alpha <= 0) return;
    var right =
        new net.minecraft.world.phys.Vec3(Math.cos(spin) * radius, 0, Math.sin(spin) * radius);
    var up = new net.minecraft.world.phys.Vec3(-right.z, 0, right.x);
    plane(pattern - 1, center, right, up, tint, end, alpha);
  }

  void particle(
      int pattern,
      net.minecraft.world.phys.Vec3 center,
      double size,
      double rotation,
      int tint,
      double alpha) {
    if (pattern == 0 || alpha <= .01 || size < .005) return;
    var normal = eye.subtract(center).normalize();
    var side = normal.cross(new net.minecraft.world.phys.Vec3(0, 1, 0)).normalize().scale(size);
    var up = side.cross(normal);
    double c = Math.cos(rotation), s = Math.sin(rotation);
    plane(
        pattern + 3,
        center,
        side.scale(c).add(up.scale(s)),
        up.scale(c).subtract(side.scale(s)),
        tint,
        0xffffffff,
        alpha);
  }

  void plane(
      int tile,
      net.minecraft.world.phys.Vec3 center,
      net.minecraft.world.phys.Vec3 right,
      net.minecraft.world.phys.Vec3 up,
      int tint,
      int end,
      double alpha) {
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
      com.mojang.blaze3d.vertex.VertexConsumer out,
      org.joml.Matrix4f m,
      net.minecraft.world.phys.Vec3 p,
      net.minecraft.world.phys.Vec3 eye,
      int color,
      float u,
      float v) {
    out.addVertex(m, (float) (p.x - eye.x), (float) (p.y - eye.y), (float) (p.z - eye.z))
        .setColor(color)
        .setUv(u, v)
        .setOverlay(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY)
        .setLight(0x00f000f0)
        .setNormal(0, 1, 0);
  }

  // Acquire the texture buffer only once the caller has finished emitting lightning vertices.
  void draw(LevelRenderContext ctx) {
    if (quads.isEmpty()) return;
    var layer =
        net.minecraft.client.renderer.rendertype.RenderTypes.breezeEyes(Lobby.hd() ? HD : ATLAS);
    ctx.submitNodeCollector()
        .submitCustomGeometry(
            ctx.poseStack(),
            layer,
            (pose, out) -> {
              var m = pose.pose();
              for (var q : quads) {
                float u = (q.tile % 4 * 256 + 1) / 1024f,
                    v = (q.tile / 4 * 256 + 1) / 1024f,
                    d = 254 / 1024f;
                // Minecraft lights the back of a mirrored quad differently. Keep the UVs
                // anchored to the model while always drawing the face toward the camera.
                boolean front =
                    q.b.subtract(q.a).cross(q.d.subtract(q.a)).dot(eye.subtract(q.a)) >= 0;
                v(out, m, q.a, eye, q.first, u, v);
                if (front) v(out, m, q.b, eye, q.second, u + d, v);
                else v(out, m, q.d, eye, q.first, u, v + d);
                v(out, m, q.c, eye, q.second, u + d, v + d);
                if (front) v(out, m, q.d, eye, q.first, u, v + d);
                else v(out, m, q.b, eye, q.second, u + d, v);
              }
            });
  }
}
