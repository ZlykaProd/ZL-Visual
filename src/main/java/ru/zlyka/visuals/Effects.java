package ru.zlyka.visuals;

import static ru.zlyka.visuals.ZL.cfg;

import java.util.ArrayDeque;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.Vec3d;

final class Effects {
  record Step(Vec3d pos, Vec3d forward, int born) {}

  private static final ArrayDeque<Step> footprints = new ArrayDeque<>();
  private static Vec3d last;
  private static int tick;
  private static boolean right;

  static void reset() {
    footprints.clear();
    last = null;
    right = false;
    tick = 0;
  }

  static void tick(MinecraftClient c) {
    tick++;
    var p = c.player;
    var pos = p.getEntityPos();
    if (!Feature.STEPS.on() || p.isSpectator() || p.isInvisible()) {
      footprints.clear();
      last = null;
      return;
    }
    while (!footprints.isEmpty() && tick - footprints.getFirst().born >= cfg.stepLife)
      footprints.removeFirst();
    if (last == null || pos.squaredDistanceTo(last) > 16) {
      last = pos;
      return;
    }
    if (!p.isOnGround() || p.hasVehicle() || p.isTouchingWater()) {
      last = pos;
      return;
    }
    var diff = pos.subtract(last).multiply(1, 0, 1);
    if (diff.lengthSquared() > .24) {
      var f = diff.normalize();
      var offset = f.crossProduct(new Vec3d(0, 1, 0)).multiply(right ? .135 : -.135);
      footprints.add(new Step(pos.add(offset).add(0, .026, 0), f, tick));
      right = !right;
      last = pos;
    }
  }

  private static int shade(int theme, double phase) {
    return theme == 0
        ? (cfg.wave ? cfg.paint(cfg.theme, phase) : cfg.accent())
        : cfg.paint(theme - 1, phase);
  }

  static void draw(WorldRenderContext ctx) {
    var c = MinecraftClient.getInstance();
    var p = c.player;
    if (p == null || p.isSpectator() || c.options.hudHidden || c.getCameraEntity() != p) return;
    boolean third = !c.options.getPerspective().isFirstPerson() && !p.isInvisible();
    boolean stars = Feature.SPARKS.on() && Feedback.burst != null && Feedback.age() < cfg.sparkLife;
    var target = Feature.FOCUS.on() ? Feedback.focused(c) : null;
    if (!stars
        && target == null
        && footprints.isEmpty()
        && (!third || (!Feature.WINGS.on() && !Feature.ORBIT.on()))) return;
    var mesh = new GlowMesh(ctx);
    float delta = c.getRenderTickCounter().getTickProgress(false);
    double time = tick + delta;
    var at = p.getLerpedPos(delta);
    if (third && Feature.WINGS.on() && !p.isGliding() && !p.isSwimming() && !p.hasVehicle()) {
      double yaw = Math.toRadians(p.bodyYaw);
      var back = new Vec3d(Math.sin(yaw), 0, -Math.cos(yaw));
      var root = at.add(0, p.getHeight() * .71, 0).add(back.multiply(.19));
      for (int sign = -1; sign <= 1; sign += 2) {
        double flap = .48 + .25 * Math.sin(time * .23);
        var axis =
            new Vec3d(Math.cos(yaw) * sign, 0, Math.sin(yaw) * sign)
                .multiply(Math.cos(flap))
                .add(back.multiply(Math.sin(flap)));
        double span = cfg.wingsSize * .1;
        for (int feather = 0; feather < 7; feather++) {
          double f = feather / 6.;
          var base =
              root.add(axis.multiply(span * (.10 + .42 * (1 - f))))
                  .add(0, span * (.32 - .55 * f), 0);
          var tip =
              root.add(axis.multiply(span * (1.3 - .85 * f)))
                  .add(0, span * (.91 - 1.6 * f + .06 * Math.sin(time * .21 + f * 3)), 0);
          int a = shade(cfg.wingsTheme, time * .011 + .23 * f),
              b = shade(cfg.wingsTheme, time * .011 + .23 * f + .11);
          mesh.beam(root, base, .012, a, a, .65, .6);
          mesh.beam(base, tip, .026, a, b, .85, .85);
          mesh.beam(tip, base.add(0, -.13 * span, 0), .013, b, a, .71, .83);
          mesh.star(tip, .087, b, .92);
        }
      }
    }
    if (third && Feature.ORBIT.on()) {
      for (int i = 0; i < cfg.orbitCount; i++) {
        Vec3d prev = null;
        for (int j = 0; j <= 15; j++) {
          double angle = time * cfg.orbitSpeed * .019 + i * Math.PI * 2 / cfg.orbitCount - j * .049;
          var q =
              at.add(
                  Math.cos(angle) * cfg.orbitSize * .1,
                  p.getHeight() * .56 + .41 * Math.sin(angle * 2 + time * .06),
                  Math.sin(angle) * cfg.orbitSize * .1);
          int color = shade(cfg.orbitTheme, angle / 6.283);
          if (prev == null) mesh.star(q, .17, color, 1);
          else mesh.beam(prev, q, .026 * (1 - j / 16.), color, color, 1 - j / 16., 1);
          prev = q;
        }
      }
    }
    for (var step : footprints) {
      double t = (time - step.born) / cfg.stepLife;
      int color = shade(cfg.stepTheme, step.born * .018);
      var f = step.forward;
      var q = step.pos;
      mesh.beam(q.add(f.multiply(-.14)), q.add(f.multiply(-.065)), .04, color, color, 1 - t, .37);
      mesh.beam(q.add(f.multiply(-.03)), q.add(f.multiply(.12)), .05, color, color, 1 - t, .4);
    }
    if (stars) {
      double t = (Feedback.age() + delta) / cfg.sparkLife;
      for (int i = 0; i < cfg.sparkCount; i++) {
        double a = i * 2.39996,
            r = (.18 + .65 * (1 - (1 - t) * (1 - t))) * (.84 + .16 * Math.cos(i));
        var pos =
            Feedback.burst.add(
                Math.cos(a) * r, t * (.55 + Math.sin(i * 12.98)) - .68 * t * t, Math.sin(a) * r);
        mesh.star(
            pos,
            cfg.sparkSize * .016 * (1 - t * t),
            shade(cfg.sparkTheme, i * .073 + t * .28),
            1 - t * t);
      }
    }
    if (target != null) {
      var q = target.getLerpedPos(delta).add(0, .035 + .06 * (1 + Math.sin(time * .21)), 0);
      double r = (target.getWidth() * .55 + .21) * cfg.focusSize / 9.;
      Vec3d prev = q.add(r, 0, 0);
      for (int j = 1; j <= 56; j++) {
        double f = j / 56., a = f * 2 * Math.PI;
        var pt = q.add(Math.cos(a) * r, 0, Math.sin(a) * r);
        int color = shade(cfg.focusTheme, f + .014 * time);
        mesh.beam(prev, pt, .013, color, color, .74 + .25 * Math.sin(3 * a - time * .23), .9);
        prev = pt;
      }
    }
  }
}
