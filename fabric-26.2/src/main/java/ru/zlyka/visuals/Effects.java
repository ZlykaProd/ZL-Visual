package ru.zlyka.visuals;

import static ru.zlyka.visuals.ZL.cfg;

import java.util.ArrayDeque;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;

final class Effects {
  record Step(net.minecraft.world.phys.Vec3 pos, net.minecraft.world.phys.Vec3 forward, int born) {}

  private static final ArrayDeque<Step> footprints = new ArrayDeque<>();
  private static net.minecraft.world.phys.Vec3 last;
  private static int tick;
  private static boolean right;

  static void reset() {
    footprints.clear();
    last = null;
    right = false;
    tick = 0;
  }

  static void tick(net.minecraft.client.Minecraft c) {
    tick++;
    var p = c.player;
    var pos = p.position();
    if (!Feature.STEPS.on() || p.isSpectator() || p.isInvisible()) {
      footprints.clear();
      last = null;
      return;
    }
    while (!footprints.isEmpty() && tick - footprints.getFirst().born >= cfg.stepLife)
      footprints.removeFirst();
    if (last == null || pos.distanceToSqr(last) > 16) {
      last = pos;
      return;
    }
    if (!p.onGround() || p.isPassenger() || p.isInWater()) {
      last = pos;
      return;
    }
    var diff = pos.subtract(last).multiply(1, 0, 1);
    if (diff.lengthSqr() > .24) {
      var f = diff.normalize();
      var offset = f.cross(new net.minecraft.world.phys.Vec3(0, 1, 0)).scale(right ? .135 : -.135);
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

  static boolean visible(LevelRenderContext ctx, net.minecraft.client.Minecraft c, float t) {
    var p = c.player;
    return !c.options.getCameraType().isFirstPerson()
        && c.getCameraEntity() == p
        && Views.followPearl() == null
        && !p.isInvisible()
        && !p.isSleeping()
        && ctx.levelState()
                .cameraRenderState
                .pos
                .distanceToSqr(p.getPosition(t).add(0, p.getEyeHeight(), 0))
            > 1.0;
  }

  static void draw(LevelRenderContext ctx) {
    var c = net.minecraft.client.Minecraft.getInstance();
    var p = c.player;
    if (p == null || p.isSpectator() || c.gui.hud.isHidden() || c.getCameraEntity() != p) return;
    boolean third = visible(ctx, c, c.getDeltaTracker().getGameTimeDeltaPartialTick(false));
    boolean stars = Feature.SPARKS.on() && Feedback.burst != null && Feedback.age() < cfg.sparkLife;
    var target = Feature.FOCUS.on() ? Feedback.focused(c) : null;
    if (!stars
        && target == null
        && footprints.isEmpty()
        && (!third || (!Feature.AURA.on() && !Feature.WINGS.on() && !Feature.ORBIT.on()))) return;
    var mesh = new GlowMesh(ctx);
    var ink = new Patterns(ctx);
    float delta = c.getDeltaTracker().getGameTimeDeltaPartialTick(false);
    double time = tick + delta;
    var at = p.getPosition(delta);
    if (third && Feature.AURA.on() && !p.isFallFlying() && !p.isSwimming()) {
      double phase = time * .012 * cfg.auraSpeed, r = cfg.auraRadius * .1;
      var center = at.add(0, .035, 0);
      ink.ring(
          cfg.auraStyle + 1,
          center,
          r,
          phase,
          shade(cfg.auraTheme, 0),
          shade(cfg.auraTheme, .24),
          .83);
      for (int i = 0; i < 18; i++) {
        double t = (phase * .18 + i * .618) % 1, angle = i * 2.4 + phase * .4;
        var point =
            center.add(Math.cos(angle) * r * .77, t * p.getBbHeight(), Math.sin(angle) * r * .77);
        ink.particle(
            cfg.auraStyle + 1,
            point,
            .069,
            phase * .55 + i,
            shade(cfg.auraTheme, i * .048),
            Math.sin(t * Math.PI) * .93);
      }
    }
    if (third && Feature.WINGS.on() && !p.isFallFlying() && !p.isSwimming() && !p.isPassenger()) {
      double yaw = Math.toRadians(net.minecraft.util.Mth.rotLerp(delta, p.yBodyRotO, p.yBodyRot));
      var back = new net.minecraft.world.phys.Vec3(Math.sin(yaw), 0, -Math.cos(yaw));
      var root = at.add(0, p.getBbHeight() * .71, 0).add(back.scale(p.isCrouching() ? .28 : .20));
      for (int sign = -1; sign <= 1; sign += 2) {
        double flap = .33 + .23 * Math.sin(time * .046 * cfg.flapSpeed);
        var axis =
            new net.minecraft.world.phys.Vec3(Math.cos(yaw) * sign, 0, Math.sin(yaw) * sign)
                .scale(Math.cos(flap))
                .add(back.scale(Math.sin(flap)));
        double span = cfg.wingsSize * .1;
        if (cfg.wingsPattern != 0) {
          double flex = Math.sin(time * .046 * cfg.flapSpeed - .28);
          var lift = new net.minecraft.world.phys.Vec3(0, .86 * span, 0);
          var tip = root.add(axis.scale(1.48 * span)).add(0, span * (.07 + .12 * flex), 0);
          int base = GlowMesh.alpha(shade(cfg.wingsTheme, time * .011 + .03), .86),
              end = GlowMesh.alpha(shade(cfg.wingsTheme, time * .011 + .27), .97);
          ink.quad(
              7 + cfg.wingsPattern,
              root.add(lift),
              tip.add(lift),
              tip.subtract(lift),
              root.subtract(lift),
              base,
              end);
          for (int i = 0; i < 5; i++) {
            double f = (i + .5) / 5.;
            mesh.star(
                root.add(axis.scale(span * (.3 + f))).add(0, span * (.3 + .38 * f + flex * .1), 0),
                .064,
                shade(cfg.wingsTheme, time * .01 + f * .23),
                .6 + .32 * Math.sin(i + time * .17));
          }
          continue;
        }
        for (int feather = 0; feather < 7; feather++) {
          double f = feather / 6.;
          var base =
              root.add(axis.scale(span * (.10 + .42 * (1 - f)))).add(0, span * (.32 - .55 * f), 0);
          var tip =
              root.add(axis.scale(span * (1.3 - .85 * f)))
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
        net.minecraft.world.phys.Vec3 prev = null;
        for (int j = 0; j <= 15; j++) {
          double angle = time * cfg.orbitSpeed * .019 + i * Math.PI * 2 / cfg.orbitCount - j * .049;
          var q =
              at.add(
                  Math.cos(angle) * cfg.orbitSize * .1,
                  p.getBbHeight() * .56 + .41 * Math.sin(angle * 2 + time * .06),
                  Math.sin(angle) * cfg.orbitSize * .1);
          int color = shade(cfg.orbitTheme, angle / 6.283);
          if (prev == null) {
            mesh.star(q, .17, color, .78);
            ink.particle(cfg.orbitPattern, q, .136, Math.sin(time * .2) * .22, color, .97);
          } else mesh.beam(prev, q, .026 * (1 - j / 16.), color, color, 1 - j / 16., 1);
          prev = q;
        }
      }
    }
    for (var step : footprints) {
      double t = (time - step.born) / cfg.stepLife;
      int color = shade(cfg.stepTheme, step.born * .018);
      var f = step.forward;
      var q = step.pos;
      if (cfg.stepsPattern > 0) {
        ink.plane(
            cfg.stepsPattern + 3,
            q,
            new net.minecraft.world.phys.Vec3(-f.z, 0, f.x).scale(.146),
            f.scale(.146),
            color,
            color,
            1 - t);
        continue;
      }
      mesh.beam(q.add(f.scale(-.14)), q.add(f.scale(-.065)), .04, color, color, 1 - t, .37);
      mesh.beam(q.add(f.scale(-.03)), q.add(f.scale(.12)), .05, color, color, 1 - t, .4);
    }
    if (stars) {
      double t = (Feedback.age() + delta) / cfg.sparkLife;
      for (int i = 0; i < cfg.sparkCount; i++) {
        double a = i * 2.39996,
            r = (.18 + .65 * (1 - (1 - t) * (1 - t))) * (.84 + .16 * Math.cos(i));
        var pos =
            Feedback.burst.add(
                Math.cos(a) * r, t * (.55 + Math.sin(i * 12.98)) - .68 * t * t, Math.sin(a) * r);
        ink.particle(
            cfg.sparksPattern,
            pos,
            cfg.sparkSize * .016 * (1 - t * t),
            a + t * 1.7,
            shade(cfg.sparkTheme, i * .073 + t * .28),
            1 - t * t);
        mesh.star(
            pos,
            cfg.sparkSize * .016 * (1 - t * t),
            shade(cfg.sparkTheme, i * .073 + t * .28),
            1 - t * t);
      }
    }
    if (target != null) {
      var q = target.getPosition(delta).add(0, .035 + .06 * (1 + Math.sin(time * .21)), 0);
      double r = (target.getBbWidth() * .55 + .21) * cfg.focusSize / 9.;
      ink.ring(
          cfg.focusPattern,
          q,
          r,
          -time * .04,
          shade(cfg.focusTheme, .1),
          shade(cfg.focusTheme, .26),
          .8);
      net.minecraft.world.phys.Vec3 prev = q.add(r, 0, 0);
      for (int j = 1; j <= 56; j++) {
        double f = j / 56., a = f * 2 * Math.PI;
        var pt = q.add(Math.cos(a) * r, 0, Math.sin(a) * r);
        int color = shade(cfg.focusTheme, f + .014 * time);
        mesh.beam(prev, pt, .013, color, color, .74 + .25 * Math.sin(3 * a - time * .23), .9);
        prev = pt;
      }
    }
    ink.draw(ctx);
  }
}
