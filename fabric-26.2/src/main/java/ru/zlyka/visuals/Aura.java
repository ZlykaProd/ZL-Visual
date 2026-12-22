package ru.zlyka.visuals;

import static ru.zlyka.visuals.ZL.cfg;

import java.util.ArrayList;
import net.fabricmc.fabric.api.client.rendering.v1.level.*;

/** Concentric alpha bands on the additive lightning layer, in camera-relative world coordinates. */
final class Aura {
  private record Sample(net.minecraft.world.phys.Vec3 at, int born) {}

  private static final ArrayList<Sample> path = new ArrayList<>(), jumps = new ArrayList<>();
  private static int clock;
  private static net.minecraft.world.phys.Vec3 previous;
  private static boolean grounded;

  static void register() {
    LevelRenderEvents.BEFORE_BLOCK_OUTLINE.register((ctx, state) -> BlockGlow.skip(state));
    LevelRenderEvents.COLLECT_SUBMITS.register(
        ctx -> BlockGlow.draw(ctx, ctx.levelState().blockOutlineRenderState));
    LevelRenderEvents.COLLECT_SUBMITS.register(Aura::draw);
    LevelRenderEvents.COLLECT_SUBMITS.register(Effects::draw);
  }

  static void reset() {
    path.clear();
    jumps.clear();
    previous = null;
    clock = 0;
    grounded = false;
  }

  static void tick(net.minecraft.client.Minecraft c) {
    var p = c.player;
    var at = p.position();
    clock++;
    if (previous == null || previous.distanceToSqr(at) > 16) {
      reset();
      previous = at;
    }
    if (cfg.rings
        && grounded
        && !p.onGround()
        && at.y - previous.y > .12
        && !p.getAbilities().flying
        && !p.isInWater()
        && !p.isPassenger()) jumps.add(new Sample(previous.add(0, .034, 0), clock));
    grounded = p.onGround();
    previous = at;
    if (!cfg.trail || c.options.getCameraType().isFirstPerson()) path.clear();
    else if (path.isEmpty() || at.distanceToSqr(path.getLast().at) > .001)
      path.add(new Sample(at, clock));
    if (!cfg.rings) jumps.clear();
    path.removeIf(s -> clock - s.born > cfg.length);
    jumps.removeIf(s -> clock - s.born >= cfg.ringTime);
  }

  private final GlowBatch buffer;
  private final net.minecraft.world.phys.Vec3 eye;

  private Aura(LevelRenderContext ctx) {
    eye = ctx.levelState().cameraRenderState.pos;
    buffer = new GlowBatch(ctx);
  }

  private static void draw(LevelRenderContext ctx) {
    var c = net.minecraft.client.Minecraft.getInstance();
    var p = c.player;
    if (p == null
        || p.isSpectator()
        || p.isInvisible()
        || c.getCameraEntity() != p
        || c.gui.hud.isHidden()) return;
    boolean third = Effects.visible(ctx, c, c.getDeltaTracker().getGameTimeDeltaPartialTick(false));
    if ((!third || (!cfg.halo && !cfg.trail)) && jumps.isEmpty()) return;
    float delta = c.getDeltaTracker().getGameTimeDeltaPartialTick(false);
    Aura a = new Aura(ctx);
    var ink = new Patterns(ctx);
    net.minecraft.world.phys.Vec3 at = p.getPosition(delta);
    double time = clock + delta;
    if (third && cfg.halo && !p.isFallFlying() && !p.isSwimming()) {
      net.minecraft.world.phys.Vec3 center =
          at.add(0, p.getBbHeight() + cfg.haloHeight * .01 + .028 * Math.sin(time * .15), 0);
      a.power = cfg.haloGlow;
      a.style = cfg.haloTheme;
      ink.ring(
          cfg.haloPattern,
          center,
          cfg.haloSize * .012,
          time * .006 * cfg.haloSpeed,
          cfg.tone(0),
          cfg.tone(.18),
          cfg.haloGlow * .095);
      a.circle(center, cfg.haloSize * .01, .022, 1, time, true);
    }
    if (third && cfg.trail && path.size() > 1) {
      a.power = cfg.trailGlow;
      a.style = cfg.trailTheme;
      net.minecraft.world.phys.Vec3 end = at;
      for (int i = path.size() - 2; i >= 0; i--) {
        var s = path.get(i);
        double fade = 1 - (time - s.born) / (cfg.length + 1);
        if (fade > 0 && end.distanceToSqr(s.at) > .00001)
          a.ribbon(s.at, end, fade, Math.min(1, fade + 1.0 / cfg.length), time);
        if ((i & 1) == 0)
          ink.particle(
              cfg.trailPattern,
              s.at.add(0, .63 + Math.sin(i * .85 + time * .13) * .24, 0),
              .108 * fade,
              time * .03 + i * .5,
              a.color(i * .06, 1),
              fade * cfg.trailGlow * .09);
        end = s.at;
      }
    }
    if (cfg.rings)
      for (var j : jumps) {
        a.power = cfg.ringGlow;
        a.style = cfg.ringTheme;
        double t = (time - j.born) / cfg.ringTime,
            rad = cfg.ringSize * .1 * (1 - Math.pow(1 - t, 3));
        ink.ring(
            cfg.ringsPattern,
            j.at,
            .22 + rad,
            time * .008 * cfg.textureSpeed,
            a.color(.04 * time, 1),
            a.color(.04 * time + .25, 1),
            cfg.ringGlow * .095 * (1 - t * t));
        a.circle(j.at, .22 + rad, .035, 1 - t * t, time, false);
        a.circle(j.at, .17 + rad * .81, .013, (1 - t) * .65, time, true);
      }
    ink.draw(ctx);
  }

  private int style, power;

  private int color(double phase, double alpha) {
    int rgb =
        style == 0
            ? (cfg.wave ? cfg.paint(cfg.theme, phase) : cfg.accent())
            : cfg.paint(style - 1, phase);
    return (Math.clamp((int) (alpha * cfg.glow * power * 3.2), 0, 255) << 24) | (rgb & 0xffffff);
  }

  private void vertex(net.minecraft.world.phys.Vec3 v, int color) {
    buffer
        .addVertex((float) (v.x - eye.x), (float) (v.y - eye.y), (float) (v.z - eye.z))
        .setColor(color);
  }

  private static final double[] BAND = {-4, -1.7, -.45, .45, 1.7, 4},
      ALPHA = {0, .18, .98, .98, .18, 0};

  private void circle(
      net.minecraft.world.phys.Vec3 center,
      double radius,
      double width,
      double strength,
      double time,
      boolean tilted) {
    int segments = 64;
    for (int i = 0; i < segments; i++) {
      double u = i / (double) segments, v = (i + 1) / (double) segments;
      double a = u * 2 * Math.PI, b = v * 2 * Math.PI;
      double tilt = tilted ? .15 : 0;
      net.minecraft.world.phys.Vec3 dir =
          new net.minecraft.world.phys.Vec3(
              Math.cos(a), tilt * Math.sin(a + time * .05), Math.sin(a));
      net.minecraft.world.phys.Vec3 next =
          new net.minecraft.world.phys.Vec3(
              Math.cos(b), tilt * Math.sin(b + time * .05), Math.sin(b));
      for (int k = 0; k < 5; k++) {
        double inner = radius + BAND[k] * width, outer = radius + BAND[k + 1] * width;
        double phase = time * .013;
        vertex(center.add(dir.scale(inner)), color(u + phase, strength * ALPHA[k]));
        vertex(center.add(next.scale(inner)), color(v + phase, strength * ALPHA[k]));
        vertex(center.add(next.scale(outer)), color(v + phase, strength * ALPHA[k + 1]));
        vertex(center.add(dir.scale(outer)), color(u + phase, strength * ALPHA[k + 1]));
      }
    }
  }

  private void ribbon(
      net.minecraft.world.phys.Vec3 from,
      net.minecraft.world.phys.Vec3 to,
      double f,
      double g,
      double time) {
    var side = eye.subtract(to).cross(to.subtract(from)).normalize();
    for (int strand = -1; strand <= 1; strand++) {
      double height = .58 + strand * .155;
      double phase = time * .011 + strand * .08;
      var start = from.add(0, height + .075 * Math.sin(f * 7 + time * .08), 0);
      var end = to.add(0, height + .075 * Math.sin(g * 7 + time * .08), 0);
      double width = cfg.trailWidth * (strand == 0 ? .01 : .0042);
      for (int k = 0; k < 5; k++) {
        var l = side.scale(BAND[k] * width);
        var r = side.scale(BAND[k + 1] * width);
        vertex(start.add(l.scale(f)), color(phase + f * .42, ALPHA[k] * f));
        vertex(end.add(l.scale(g)), color(phase + g * .42, ALPHA[k] * g));
        vertex(end.add(r.scale(g)), color(phase + g * .42, ALPHA[k + 1] * g));
        vertex(start.add(r.scale(f)), color(phase + f * .42, ALPHA[k + 1] * f));
      }
    }
  }
}
