package ru.zlyka.visuals;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

/** Additive camera-facing strips with a sharp core and a two-sided falloff. */
final class GlowMesh {
  final Vec3d eye;
  private final VertexConsumer out;
  private final Matrix4f matrix;

  GlowMesh(WorldRenderContext ctx) {
    matrix = ctx.matrices().peek().getPositionMatrix();
    eye = ctx.worldState().cameraRenderState.pos;
    out = ctx.consumers().getBuffer(RenderLayers.lightning());
  }

  static int alpha(int color, double opacity) {
    return (color & 0xffffff) | (Math.clamp((int) (255 * opacity), 0, 255) << 24);
  }

  static int blend(int first, int second, double t) {
    int result = 0xff000000;
    double f = Math.clamp(t, 0., 1.);
    for (int shift = 0; shift < 24; shift += 8)
      result |=
          (int) (((first >>> shift) & 255) * (1 - f) + ((second >>> shift) & 255) * f) << shift;
    return result;
  }

  void v(Vec3d p, int color) {
    out.vertex(matrix, (float) (p.x - eye.x), (float) (p.y - eye.y), (float) (p.z - eye.z))
        .color(color);
  }

  void face(Vec3d a, Vec3d b, Vec3d c, Vec3d d, int color) {
    v(a, color);
    v(b, color);
    v(c, color);
    v(d, color);
  }

  void beam(Vec3d a, Vec3d b, double width, int first, int second, double intensity, double glow) {
    Vec3d side = b.subtract(a).crossProduct(eye.subtract(a)).normalize().multiply(width);
    Vec3d wide = side.multiply(1 + glow * 4);
    int ac = alpha(first, intensity), bc = alpha(second, intensity);
    v(a.subtract(side), ac);
    v(b.subtract(side), bc);
    v(b.add(side), bc);
    v(a.add(side), ac);
    if (glow <= 0) return;
    for (int s = -1; s <= 1; s += 2) {
      var l = side.multiply(s);
      var r = wide.multiply(s);
      v(a.add(l), alpha(first, .44 * intensity));
      v(b.add(l), alpha(second, .44 * intensity));
      v(b.add(r), alpha(second, 0));
      v(a.add(r), alpha(first, 0));
    }
  }

  void star(Vec3d pos, double scale, int color, double fade) {
    var normal = eye.subtract(pos).normalize();
    var side = normal.crossProduct(new Vec3d(0, 1, 0)).normalize().multiply(scale);
    var up = normal.crossProduct(side).multiply(1.38);
    for (int i = 0; i < 2; i++) {
      double f = i == 0 ? 1 : .4;
      var x = side.multiply(f);
      var y = up.multiply(f);
      for (int a = -1; a <= 1; a += 2)
        for (int b = -1; b <= 1; b += 2) {
          v(pos, alpha(color, fade));
          v(pos.add(x.multiply(a)), alpha(color, 0));
          v(pos.add(x.multiply(.2 * a)).add(y.multiply(.2 * b)), alpha(color, fade * .38));
          v(pos.add(y.multiply(b)), alpha(color, 0));
        }
    }
  }
}
