package ru.zlyka.visuals;

import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;

/** Additive camera-facing strips with a sharp core and a two-sided falloff. */
final class GlowMesh {
  final net.minecraft.world.phys.Vec3 eye;
  private final GlowBatch out;

  GlowMesh(LevelRenderContext ctx) {
    eye = ctx.levelState().cameraRenderState.pos;
    out = new GlowBatch(ctx);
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

  void v(net.minecraft.world.phys.Vec3 p, int color) {
    out.addVertex((float) (p.x - eye.x), (float) (p.y - eye.y), (float) (p.z - eye.z))
        .setColor(color);
  }

  void face(
      net.minecraft.world.phys.Vec3 a,
      net.minecraft.world.phys.Vec3 b,
      net.minecraft.world.phys.Vec3 c,
      net.minecraft.world.phys.Vec3 d,
      int color) {
    v(a, color);
    v(b, color);
    v(c, color);
    v(d, color);
  }

  void beam(
      net.minecraft.world.phys.Vec3 a,
      net.minecraft.world.phys.Vec3 b,
      double width,
      int first,
      int second,
      double intensity,
      double glow) {
    net.minecraft.world.phys.Vec3 side =
        b.subtract(a).cross(eye.subtract(a)).normalize().scale(width);
    net.minecraft.world.phys.Vec3 wide = side.scale(1 + glow * 4);
    int ac = alpha(first, intensity), bc = alpha(second, intensity);
    v(a.subtract(side), ac);
    v(b.subtract(side), bc);
    v(b.add(side), bc);
    v(a.add(side), ac);
    if (glow <= 0) return;
    for (int s = -1; s <= 1; s += 2) {
      var l = side.scale(s);
      var r = wide.scale(s);
      v(a.add(l), alpha(first, .44 * intensity));
      v(b.add(l), alpha(second, .44 * intensity));
      v(b.add(r), alpha(second, 0));
      v(a.add(r), alpha(first, 0));
    }
  }

  void star(net.minecraft.world.phys.Vec3 pos, double scale, int color, double fade) {
    var normal = eye.subtract(pos).normalize();
    var side = normal.cross(new net.minecraft.world.phys.Vec3(0, 1, 0)).normalize().scale(scale);
    var up = normal.cross(side).scale(1.38);
    for (int i = 0; i < 2; i++) {
      double f = i == 0 ? 1 : .4;
      var x = side.scale(f);
      var y = up.scale(f);
      for (int a = -1; a <= 1; a += 2)
        for (int b = -1; b <= 1; b += 2) {
          v(pos, alpha(color, fade));
          v(pos.add(x.scale(a)), alpha(color, 0));
          v(pos.add(x.scale(.2 * a)).add(y.scale(.2 * b)), alpha(color, fade * .38));
          v(pos.add(y.scale(b)), alpha(color, 0));
        }
    }
  }
}
