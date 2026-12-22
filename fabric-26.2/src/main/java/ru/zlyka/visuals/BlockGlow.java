package ru.zlyka.visuals;

import static ru.zlyka.visuals.GlowMesh.*;
import static ru.zlyka.visuals.ZL.cfg;

import net.fabricmc.fabric.api.client.rendering.v1.level.*;

final class BlockGlow {
  static final String[] STYLES = {
    "Тема ZL", "Магма", "Лёд", "Электро", "Пульс", "Космос", "Радуга", "Default"
  };
  private final GlowMesh mesh;
  private final Patterns ink;
  private final net.minecraft.world.phys.Vec3 origin;
  private final double time;
  private int edges;

  private BlockGlow(
      LevelRenderContext ctx,
      net.minecraft.client.renderer.state.level.BlockOutlineRenderState state) {
    mesh = new GlowMesh(ctx);
    ink = new Patterns(ctx);
    origin = net.minecraft.world.phys.Vec3.atLowerCornerOf(state.pos());
    time = System.nanoTime() * 1e-9 * cfg.outlineSpeed * .55;
  }

  static boolean skip(net.minecraft.client.renderer.state.level.BlockOutlineRenderState state) {
    if (cfg.outlineMode == 7
        || !Feature.OUTLINE.on()
        || state == null
        || state.shape().isEmpty()
        || net.minecraft.client.Minecraft.getInstance().gui.hud.isHidden()) return true;
    return false;
  }

  static boolean draw(
      LevelRenderContext ctx,
      net.minecraft.client.renderer.state.level.BlockOutlineRenderState state) {
    if (skip(state)) return true;
    var glow = new BlockGlow(ctx, state);
    state.shape().forAllEdges(glow::edge);
    if (cfg.outlineFill > 0) state.shape().forAllBoxes(glow::fill);
    glow.ink.draw(ctx);
    return false;
  }

  private net.minecraft.world.phys.Vec3 point(double x, double y, double z) {
    // Expand a fraction of a pixel to keep surfaces distinct from the block model.
    net.minecraft.world.phys.Vec3 at =
        origin.add(x * 1.006 - .003, y * 1.006 - .003, z * 1.006 - .003);
    return at.add(mesh.eye.subtract(at).normalize().scale(.008));
  }

  private int color(double u) {
    double wave = .5 + .5 * Math.sin(10 * u - time * 2);
    return switch (cfg.outlineMode) {
      case 1 ->
          blend(
              0xffed2203,
              0xffffda47,
              Math.pow(.5 + .5 * Math.sin(u * 19 - time * 3 + .8 * Math.cos(8 * u + time)), 2));
      case 2 -> blend(0xff288fff, 0xffe6ffff, Math.pow(wave, 3));
      case 3 -> blend(0xff754dff, 0xff88ffff, .5 + .5 * Math.cos(u * 22 + time * 5));
      case 4 -> cfg.outlineColor > 0 ? Config.COLORS[cfg.outlineColor - 1] : cfg.accent();
      case 5 -> blend(0xff9135ff, 0xff51d9ff, wave);
      case 6 -> cfg.paint(0, u * .31 - time * .11);
      default ->
          cfg.outlineColor > 0
              ? Config.COLORS[cfg.outlineColor - 1]
              : cfg.wave ? cfg.paint(cfg.theme, u * .22 - time * .08) : cfg.accent();
    };
  }

  private void fill(double x, double y, double z, double X, double Y, double Z) {
    var a = point(x, y, z);
    var b = point(X, y, z);
    var c = point(X, y, Z);
    var d = point(x, y, Z);
    var e = point(x, Y, z);
    var f = point(X, Y, z);
    var g = point(X, Y, Z);
    var h = point(x, Y, Z);
    int tint =
        alpha(
            color(x + z),
            cfg.outlineFill * .006 * (cfg.outlineMode == 4 ? .55 + .45 * Math.sin(time * 2) : 1));
    int texture = Patterns.surface(cfg.outlinePattern, cfg.outlineMode);
    if (texture != 0) {
      int tile = 11 + texture;
      double opacity =
          cfg.outlineAlpha
              * .01
              * Math.min(.94, cfg.outlineFill * .045)
              * (.81 + .19 * Math.cos(time * 2.7));
      int first = alpha(color(x + z), opacity), end = alpha(color(x + z + .5), opacity);
      ink.quad(tile, a, b, c, d, first, end);
      ink.quad(tile, e, h, g, f, first, end);
      ink.quad(tile, a, e, f, b, first, end);
      ink.quad(tile, c, g, h, d, first, end);
      ink.quad(tile, d, h, e, a, first, end);
      ink.quad(tile, b, f, g, c, first, end);
    }
    mesh.face(a, b, c, d, tint);
    mesh.face(e, h, g, f, tint);
    mesh.face(a, e, f, b, tint);
    mesh.face(c, g, h, d, tint);
    mesh.face(d, h, e, a, tint);
    if (cfg.outlineMode == 5 && edges < 80) {
      for (int i = 1; i <= 38; i++) {
        double u = (i * .618033) % 1, v = (i * .413) % 1;
        double pulse = .5 + .5 * Math.sin(i * 9 + time * 1.6);
        net.minecraft.world.phys.Vec3 pos =
            switch (i % 6) {
              case 0 -> point(x + (X - x) * u, y + (Y - y) * v, z);
              case 1 -> point(x + (X - x) * u, y + (Y - y) * v, Z);
              case 2 -> point(x, y + (Y - y) * v, z + (Z - z) * u);
              case 3 -> point(X, y + (Y - y) * v, z + (Z - z) * u);
              case 4 -> point(x + (X - x) * u, Y, z + (Z - z) * v);
              default -> point(x + (X - x) * u, y, z + (Z - z) * v);
            };
        mesh.star(pos, .02 + .032 * pulse, 0xfff0daff, pulse * cfg.outlineAlpha * .01);
        mesh.star(pos, .19, color(u + v), .12 * pulse * cfg.outlineFill / 18.);
      }
    }
    mesh.face(b, f, g, c, tint);
  }

  private void edge(double x, double y, double z, double X, double Y, double Z) {
    net.minecraft.world.phys.Vec3 a = point(x, y, z), b = point(X, Y, Z);
    int segments = ++edges > 128 ? 1 : Math.max(1, (int) Math.ceil(a.distanceTo(b) * 16));
    double start = x + y + z, length = X + Y + Z - start;
    double width = cfg.outlineSize * .0029;
    double power = cfg.outlineMode == 4 ? .68 + .28 * Math.sin(2 * time) : .94;
    power *= cfg.outlineAlpha * .01;
    if (cfg.outlineThrough) {
      net.minecraft.world.phys.Vec3 l = mesh.eye.lerp(a, .17), r = mesh.eye.lerp(b, .17);
      mesh.beam(l, r, width * .11, color(start), color(start + length), power * .36, .12);
    }
    net.minecraft.world.phys.Vec3 prev = a;
    int last = color(start);
    for (int i = 1; i <= segments; i++) {
      double f = i / (double) segments, u = start + length * f;
      var p = a.lerp(b, f);
      int next = color(u);
      mesh.beam(prev, p, width, last, next, power, cfg.outlineGlow * .14);
      if (cfg.outlineMode == 1) {
        double heat = .5 + .5 * Math.sin(13 * u - time * 4.3);
        mesh.beam(
            prev,
            p,
            width * (.2 + .22 * heat),
            0xffff841b,
            0xffffee88,
            (.65 + .34 * heat) * cfg.outlineAlpha * .01,
            .15);
      }
      if (cfg.outlineMode == 3) {
        net.minecraft.world.phys.Vec3 r =
            i == segments
                ? p
                : p.add(
                    .018 * Math.sin(i * 37 + time * 14),
                    .026 * Math.cos(i * 17 - time * 11),
                    .014 * Math.sin(i + time * 9));
        net.minecraft.world.phys.Vec3 l =
            i == 1
                ? a
                : prev.add(
                    .018 * Math.sin((i - 1) * 37 + time * 14),
                    .026 * Math.cos((i - 1) * 17 - time * 11),
                    .014 * Math.sin(i - 1 + time * 9));
        mesh.beam(l, r, width * .48, 0xffd6eeff, next, .88 * power, .4);
      } else if (cfg.outlineMode == 2) {
        double glint = Math.pow(Math.max(0, Math.sin(4 * u - time * 1.6)), 80);
        if (glint > .04) mesh.star(p, .065, 0xffbcfaff, glint);
      } else if (cfg.outlineMode == 1 && i % 5 == 0) {
        double t = (time * .48 + edges * .332 + i * .13) % 1;
        mesh.star(
            p.add(.032 * Math.sin(i + time), .26 * t, .04 * Math.cos(time)), .056, next, 1 - t);
      }
      prev = p;
      last = next;
    }
  }
}
