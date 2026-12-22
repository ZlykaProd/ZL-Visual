package ru.zlyka.visuals;

import static ru.zlyka.visuals.Feature.*;
import static ru.zlyka.visuals.ZL.*;

import java.util.*;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;

final class Scene {
  private static net.minecraft.core.BlockPos pending;
  private static int check;
  private static net.minecraft.world.entity.LivingEntity attacked;
  private static int remaining;
  private static boolean grounded;
  private static final ArrayList<net.minecraft.world.entity.LivingEntity> seen = new ArrayList<>();

  private record Wave(net.minecraft.world.phys.Vec3 pos, int born, int type) {}

  private static final ArrayDeque<Wave> waves = new ArrayDeque<>();

  static void placement(
      net.minecraft.world.level.Level w, net.minecraft.world.phys.BlockHitResult h) {
    pending =
        w.getBlockState(h.getBlockPos()).canBeReplaced()
            ? h.getBlockPos()
            : h.getBlockPos().relative(h.getDirection());
    if (!w.getBlockState(pending).canBeReplaced()) pending = null;
    check = 5;
  }

  static void watch(net.minecraft.world.entity.LivingEntity e) {
    attacked = e;
    remaining = 35;
  }

  static void reset() {
    pending = null;
    attacked = null;
    seen.clear();
    waves.clear();
    grounded = false;
  }

  static void tick(net.minecraft.client.Minecraft c) {
    var p = c.player;
    if (pending != null) {
      if (!c.level.getBlockState(pending).canBeReplaced()) {
        waves.add(new Wave(net.minecraft.world.phys.Vec3.atCenterOf(pending), Helpers.worldAge, 1));
        pending = null;
      } else if (--check <= 0) pending = null;
    }
    if (attacked != null) {
      if (attacked.getHealth() <= 0 && (KILL.on() || DEATH.on()) && p.hasLineOfSight(attacked)) {
        waves.add(new Wave(attacked.position(), Helpers.worldAge, 2));
        attacked = null;
      } else if (--remaining <= 0 || attacked.isRemoved()) attacked = null;
    }
    if (JUMP.on()
        && grounded
        && !p.onGround()
        && p.getDeltaMovement().y > .1
        && !p.getAbilities().flying
        && !p.isPassenger()
        && !p.isInWater()) waves.add(new Wave(p.position().add(0, -.32, 0), Helpers.worldAge, 0));
    grounded = p.onGround();
    while (!waves.isEmpty()
        && (waves.size() > 24 || Helpers.worldAge - waves.getFirst().born >= 32))
      waves.removeFirst();
    if (Helpers.worldAge % 3 == 0) {
      seen.clear();
      if (HITBOX.on())
        for (var e :
            c.level.getEntitiesOfClass(
                net.minecraft.world.entity.LivingEntity.class,
                p.getBoundingBox().inflate(cfg.hitboxRange),
                e ->
                    e != p
                        && e.isAlive()
                        && !e.isSpectator()
                        && (!cfg.playersOnly
                            || e instanceof net.minecraft.world.entity.player.Player)
                        && !e.isInvisibleTo(p)
                        && p.distanceTo(e) <= cfg.hitboxRange
                        && p.hasLineOfSight(e))) {
          seen.add(e);
          if (seen.size() >= 48) break;
        }
    }
  }

  private final GlowMesh m;
  private final Patterns ink;
  private final double t;

  private Scene(LevelRenderContext ctx, double t) {
    m = new GlowMesh(ctx);
    ink = new Patterns(ctx);
    this.t = t;
  }

  private int color(int n, double f) {
    return n == 0 ? cfg.tone(f) : cfg.paint(n - 1, f + t * .009);
  }

  private void line(
      net.minecraft.world.phys.Vec3 a,
      net.minecraft.world.phys.Vec3 b,
      double width,
      int tint,
      double strength) {
    m.beam(a, b, width, tint, tint, strength, .65);
  }

  private void ring(
      net.minecraft.world.phys.Vec3 at, double r, double width, int style, double alpha) {
    var prev = at.add(r, 0, 0);
    for (int i = 1; i <= 48; i++) {
      double a = i * Math.PI / 24;
      var end = at.add(r * Math.cos(a), 0, r * Math.sin(a));
      line(prev, end, width, color(style, i / 48.), alpha);
      prev = end;
    }
  }

  private void box(net.minecraft.world.phys.AABB bb, double width, int tint, double alpha) {
    var pts = new net.minecraft.world.phys.Vec3[8];
    for (int i = 0; i < 8; i++)
      pts[i] =
          new net.minecraft.world.phys.Vec3(
              (i & 1) == 0 ? bb.minX : bb.maxX,
              (i & 2) == 0 ? bb.minY : bb.maxY,
              (i & 4) == 0 ? bb.minZ : bb.maxZ);
    for (int i = 0; i < 8; i++)
      for (int j = 1; j <= 4; j *= 2)
        if ((i & j) == 0) line(pts[i], pts[i | j], width, tint, alpha);
  }

  private void effect(Wave w) {
    double f = (t - w.born) / 32;
    var q = w.pos;
    if (w.type == 1) {
      if (f < .36 && PLACE.on())
        box(
            net.minecraft.world.phys.AABB.ofSize(q, 1, 1, 1).inflate(.012 + f * .42),
            .012,
            color(cfg.hitTheme, f),
            1 - f / .36);
      return;
    }
    if (w.type == 2 && DEATH.on()) {
      ring(q.add(0, .1 + 2 * f, 0), .43 + f, .035, cfg.hitTheme, 1 - f);
      ring(q.add(0, .06, 0), .45 + 1.6 * f, .025, cfg.hitTheme, 1 - f);
    }
    if (w.type == 2 ? !KILL.on() : !JUMP.on()) return;
    for (int i = 0; i < 24; i++) {
      double a = i * 2.399 + f, r = (w.type == 2 ? .25 : .36) + f * .8;
      double y =
          w.type == 2
              ? f * (3 + 1.7 * Math.sin(i))
              : Math.max(0, 4 * f * (.72 - f)) * (.4 + .2 * Math.cos(i));
      ink.particle(
          w.type == 2 ? cfg.killPattern : cfg.jumpPattern,
          q.add(r * Math.sin(a), y + .08, r * Math.cos(a)),
          .105,
          a + f * 2,
          color(cfg.hitTheme, i / 24.),
          1 - f);
      m.star(
          q.add(r * Math.sin(a), y + .08, r * Math.cos(a)),
          .105,
          color(cfg.hitTheme, i / 24.),
          1 - f);
    }
  }

  private void prediction(net.minecraft.client.Minecraft c) {
    var p = c.player;
    var item = p.getMainHandItem();
    boolean
        potion =
            item.is(net.minecraft.world.item.Items.SPLASH_POTION)
                || item.is(net.minecraft.world.item.Items.LINGERING_POTION),
        exp = item.is(net.minecraft.world.item.Items.EXPERIENCE_BOTTLE);
    if (!potion
        && !exp
        && !item.is(net.minecraft.world.item.Items.ENDER_PEARL)
        && !item.is(net.minecraft.world.item.Items.SNOWBALL)
        && !item.is(net.minecraft.world.item.Items.EGG)) return;
    var at = p.getEyePosition().add(0, -.10, 0);
    net.minecraft.world.phys.Vec3 v =
        net.minecraft.world.phys.Vec3.directionFromRotation(
                p.getXRot() - (potion || exp ? 20 : 0), p.getYRot())
            .scale(potion ? .5 : exp ? .7 : 1.5)
            .add(p.getDeltaMovement().multiply(1, p.onGround() ? 0 : 1, 1));
    for (int j = 0; j < 110; j++) {
      var next = at.add(v);
      var hit =
          c.level.clip(
              new net.minecraft.world.level.ClipContext(
                  at,
                  next,
                  net.minecraft.world.level.ClipContext.Block.COLLIDER,
                  net.minecraft.world.level.ClipContext.Fluid.NONE,
                  p));
      boolean stop = hit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK;
      var end = stop ? hit.getLocation() : next;
      if (j > 0) line(at, end, .013 + j * .0006, cfg.tone(j * .008), .83);
      if (stop) {
        ring(end.add(0, .025, 0), .32, .022, 0, .96);
        m.star(end, .25, cfg.accent(), 1);
        return;
      }
      at = end;
      v = v.scale(.99).add(0, exp ? -.07 : potion ? -.05 : -.03, 0);
      if (at.y < c.level.getMinY()) break;
    }
  }

  static void draw(LevelRenderContext ctx) {
    var c = net.minecraft.client.Minecraft.getInstance();
    var p = c.player;
    if (p == null || p.isSpectator() || c.gui.hud.isHidden()) return;
    float delta = c.getDeltaTracker().getGameTimeDeltaPartialTick(false);
    var s = new Scene(ctx, Helpers.worldAge + delta);
    var pos = p.getPosition(delta);
    boolean third = Effects.visible(ctx, c, delta);
    if (HITBOX.on())
      for (var e : seen)
        if (e.isAlive() && !e.isRemoved() && !e.isInvisibleTo(p) && p.hasLineOfSight(e)) {
          var offset = e.getPosition(delta).subtract(e.position());
          s.box(e.getBoundingBox().move(offset), .009, s.color(cfg.hitboxTheme, .25), .8);
        }
    if (AIM.on()) {
      var e = Feedback.focused(c);
      if (e != null) {
        var center = e.getBoundingBox().getCenter();
        var front = center.add(s.m.eye.subtract(center).normalize().scale(e.getBbWidth() * .69));
        s.m.star(front, .12, cfg.accent(), 1);
      }
    }
    if (FLIGHT.on()) s.prediction(c);
    if (third && HAT.on()) {
      var base = pos.add(0, p.getBbHeight() + .06, 0);
      var apex = base.add(0, .39, 0);
      double r = cfg.hatSize * .1;
      s.ring(base, r, .02, cfg.hatTheme, .95);
      for (int i = 0; i < 32; i++) {
        var a = base.add(r * Math.cos(i * Math.PI / 16), 0, r * Math.sin(i * Math.PI / 16));
        s.line(a, apex, .011, s.color(cfg.hatTheme, i / 32.), .52);
      }
    }
    if (third && CAPE.on()) {
      var head = pos.add(0, p.getEyeHeight(p.getPose()), 0);
      float yaw = net.minecraft.util.Mth.rotLerp(delta, p.yHeadRotO, p.yHeadRot);
      var f = net.minecraft.world.phys.Vec3.directionFromRotation(p.getXRot(delta), yaw);
      var side = net.minecraft.world.phys.Vec3.directionFromRotation(0, yaw + 90);
      var center = head.add(f.scale(.314));
      for (int i = -1; i <= 1; i += 2)
        s.line(
            center.add(side.scale(i * .04)),
            center.add(side.scale(i * .20)).add(0, .037, 0),
            .028,
            cfg.tone(.12 * i),
            1);
    }
    if (REGION.on()) {
      var goal = nav.goal();
      var center =
          goal != null
              ? new net.minecraft.world.phys.Vec3(
                  goal.point().x() + .5, goal.point().y(), goal.point().z() + .5)
              : pos;
      double r = cfg.regionSize;
      double x = r == 0 ? Math.floor(pos.x / 16) * 16 : center.x - r,
          z = r == 0 ? Math.floor(pos.z / 16) * 16 : center.z - r,
          len = r == 0 ? 16 : 2 * r;
      for (int i = 0; i <= 4; i++)
        s.box(
            new net.minecraft.world.phys.AABB(x, pos.y - 1 + i, z, x + len, pos.y + i, z + len),
            .014,
            cfg.tone(i * .07),
            .45);
    }
    if (BUBBLES.on() && Feedback.burst != null && Feedback.age() < 14) {
      double a = (Feedback.age() + delta) / 14;
      for (int i = -1; i <= 1; i++)
        s.ring(Feedback.burst.add(0, i * a * .5, 0), .25 + a, .019, cfg.hitTheme, 1 - a);
    }
    for (var w : waves) s.effect(w);
    if (SKYFX.on() && (cfg.ambient && cfg.worldTime == 4 || c.level.isDarkOutside())) {
      for (int j = 0; j < 3; j++) {
        net.minecraft.world.phys.Vec3 prev = null;
        for (int i = 0; i <= 100; i++) {
          double a = i * Math.PI / 50, r = 59 + 9 * Math.sin(a * 3 + j + s.t * .009);
          var b =
              s.m.eye.add(
                  r * Math.sin(a), 32 + 6 * j + 10 * Math.cos(a * 4 + s.t * .014), r * Math.cos(a));
          if (prev != null) {
            int col =
                GlowMesh.blend(0xff32ffc6, 0xff9167ff, .5 + .5 * Math.sin(a * 3 + s.t * .022 + j));
            var up = new net.minecraft.world.phys.Vec3(0, 10 + 6 * Math.cos(a * 7 + s.t * .025), 0);
            s.m.v(prev, GlowMesh.alpha(col, .2));
            s.m.v(b, GlowMesh.alpha(col, .2));
            s.m.v(b.add(up), GlowMesh.alpha(col, 0));
            s.m.v(prev.add(up), GlowMesh.alpha(col, 0));
          }
          prev = b;
        }
      }
    }
    s.ink.draw(ctx);
  }
}
