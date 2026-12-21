package ru.zlyka.visuals;

import static ru.zlyka.visuals.Feature.*;
import static ru.zlyka.visuals.ZL.*;

import java.util.*;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.util.hit.*;
import net.minecraft.util.math.*;
import net.minecraft.world.*;

final class Scene {
  private static BlockPos pending;
  private static int check;
  private static LivingEntity attacked;
  private static int remaining;
  private static boolean grounded;
  private static final ArrayList<LivingEntity> seen = new ArrayList<>();

  private record Wave(Vec3d pos, int born, int type) {}

  private static final ArrayDeque<Wave> waves = new ArrayDeque<>();

  static void placement(World w, BlockHitResult h) {
    pending =
        w.getBlockState(h.getBlockPos()).isReplaceable()
            ? h.getBlockPos()
            : h.getBlockPos().offset(h.getSide());
    if (!w.getBlockState(pending).isReplaceable()) pending = null;
    check = 5;
  }

  static void watch(LivingEntity e) {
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

  static void tick(MinecraftClient c) {
    var p = c.player;
    if (pending != null) {
      if (!c.world.getBlockState(pending).isReplaceable()) {
        waves.add(new Wave(pending.toCenterPos(), Helpers.worldAge, 1));
        pending = null;
      } else if (--check <= 0) pending = null;
    }
    if (attacked != null) {
      if (attacked.getHealth() <= 0 && (KILL.on() || DEATH.on()) && p.canSee(attacked)) {
        waves.add(new Wave(attacked.getEntityPos(), Helpers.worldAge, 2));
        attacked = null;
      } else if (--remaining <= 0 || attacked.isRemoved()) attacked = null;
    }
    if (JUMP.on()
        && grounded
        && !p.isOnGround()
        && p.getVelocity().y > .1
        && !p.getAbilities().flying
        && !p.hasVehicle()
        && !p.isTouchingWater())
      waves.add(new Wave(p.getEntityPos().add(0, -.32, 0), Helpers.worldAge, 0));
    grounded = p.isOnGround();
    while (!waves.isEmpty()
        && (waves.size() > 24 || Helpers.worldAge - waves.getFirst().born >= 32))
      waves.removeFirst();
    if (Helpers.worldAge % 3 == 0) {
      seen.clear();
      if (HITBOX.on())
        for (var e :
            c.world.getEntitiesByClass(
                LivingEntity.class,
                p.getBoundingBox().expand(cfg.hitboxRange),
                e ->
                    e != p
                        && e.isAlive()
                        && !e.isSpectator()
                        && (!cfg.playersOnly || e instanceof PlayerEntity)
                        && !e.isInvisibleTo(p)
                        && p.distanceTo(e) <= cfg.hitboxRange
                        && p.canSee(e))) {
          seen.add(e);
          if (seen.size() >= 48) break;
        }
    }
  }

  private final GlowMesh m;
  private final Patterns ink;
  private final double t;

  private Scene(WorldRenderContext ctx, double t) {
    m = new GlowMesh(ctx);
    ink = new Patterns(ctx);
    this.t = t;
  }

  private int color(int n, double f) {
    return n == 0 ? cfg.tone(f) : cfg.paint(n - 1, f + t * .009);
  }

  private void line(Vec3d a, Vec3d b, double width, int tint, double strength) {
    m.beam(a, b, width, tint, tint, strength, .65);
  }

  private void ring(Vec3d at, double r, double width, int style, double alpha) {
    var prev = at.add(r, 0, 0);
    for (int i = 1; i <= 48; i++) {
      double a = i * Math.PI / 24;
      var end = at.add(r * Math.cos(a), 0, r * Math.sin(a));
      line(prev, end, width, color(style, i / 48.), alpha);
      prev = end;
    }
  }

  private void box(Box bb, double width, int tint, double alpha) {
    var pts = new Vec3d[8];
    for (int i = 0; i < 8; i++)
      pts[i] =
          new Vec3d(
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
        box(Box.of(q, 1, 1, 1).expand(.012 + f * .42), .012, color(cfg.hitTheme, f), 1 - f / .36);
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

  private void prediction(MinecraftClient c) {
    var p = c.player;
    var item = p.getMainHandStack();
    boolean potion = item.isOf(Items.SPLASH_POTION) || item.isOf(Items.LINGERING_POTION),
        exp = item.isOf(Items.EXPERIENCE_BOTTLE);
    if (!potion
        && !exp
        && !item.isOf(Items.ENDER_PEARL)
        && !item.isOf(Items.SNOWBALL)
        && !item.isOf(Items.EGG)) return;
    var at = p.getEyePos().add(0, -.10, 0);
    Vec3d v =
        Vec3d.fromPolar(p.getPitch() - (potion || exp ? 20 : 0), p.getYaw())
            .multiply(potion ? .5 : exp ? .7 : 1.5)
            .add(p.getVelocity().multiply(1, p.isOnGround() ? 0 : 1, 1));
    for (int j = 0; j < 110; j++) {
      var next = at.add(v);
      var hit =
          c.world.raycast(
              new RaycastContext(
                  at,
                  next,
                  RaycastContext.ShapeType.COLLIDER,
                  RaycastContext.FluidHandling.NONE,
                  p));
      boolean stop = hit.getType() == HitResult.Type.BLOCK;
      var end = stop ? hit.getPos() : next;
      if (j > 0) line(at, end, .013 + j * .0006, cfg.tone(j * .008), .83);
      if (stop) {
        ring(end.add(0, .025, 0), .32, .022, 0, .96);
        m.star(end, .25, cfg.accent(), 1);
        return;
      }
      at = end;
      v = v.multiply(.99).add(0, exp ? -.07 : potion ? -.05 : -.03, 0);
      if (at.y < c.world.getBottomY()) break;
    }
  }

  static void draw(WorldRenderContext ctx) {
    var c = MinecraftClient.getInstance();
    var p = c.player;
    if (p == null || p.isSpectator() || c.options.hudHidden) return;
    float delta = c.getRenderTickCounter().getTickProgress(false);
    var s = new Scene(ctx, Helpers.worldAge + delta);
    var pos = p.getLerpedPos(delta);
    boolean third = Effects.visible(ctx, c, delta);
    if (HITBOX.on())
      for (var e : seen)
        if (e.isAlive() && !e.isRemoved() && !e.isInvisibleTo(p) && p.canSee(e)) {
          var offset = e.getLerpedPos(delta).subtract(e.getEntityPos());
          s.box(e.getBoundingBox().offset(offset), .009, s.color(cfg.hitboxTheme, .25), .8);
        }
    if (AIM.on()) {
      var e = Feedback.focused(c);
      if (e != null) {
        var center = e.getBoundingBox().getCenter();
        var front = center.add(s.m.eye.subtract(center).normalize().multiply(e.getWidth() * .69));
        s.m.star(front, .12, cfg.accent(), 1);
      }
    }
    if (FLIGHT.on()) s.prediction(c);
    if (third && HAT.on()) {
      var base = pos.add(0, p.getHeight() + .06, 0);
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
      float yaw =
          net.minecraft.util.math.MathHelper.lerpAngleDegrees(delta, p.lastHeadYaw, p.headYaw);
      var f = Vec3d.fromPolar(p.getPitch(delta), yaw);
      var side = Vec3d.fromPolar(0, yaw + 90);
      var center = head.add(f.multiply(.314));
      for (int i = -1; i <= 1; i += 2)
        s.line(
            center.add(side.multiply(i * .04)),
            center.add(side.multiply(i * .20)).add(0, .037, 0),
            .028,
            cfg.tone(.12 * i),
            1);
    }
    if (REGION.on()) {
      var goal = nav.goal();
      var center =
          goal != null
              ? new Vec3d(goal.point().x() + .5, goal.point().y(), goal.point().z() + .5)
              : pos;
      double r = cfg.regionSize;
      double x = r == 0 ? Math.floor(pos.x / 16) * 16 : center.x - r,
          z = r == 0 ? Math.floor(pos.z / 16) * 16 : center.z - r,
          len = r == 0 ? 16 : 2 * r;
      for (int i = 0; i <= 4; i++)
        s.box(
            new Box(x, pos.y - 1 + i, z, x + len, pos.y + i, z + len),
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
    if (SKYFX.on() && (cfg.ambient && cfg.worldTime == 4 || c.world.isNight())) {
      for (int j = 0; j < 3; j++) {
        Vec3d prev = null;
        for (int i = 0; i <= 100; i++) {
          double a = i * Math.PI / 50, r = 59 + 9 * Math.sin(a * 3 + j + s.t * .009);
          var b =
              s.m.eye.add(
                  r * Math.sin(a), 32 + 6 * j + 10 * Math.cos(a * 4 + s.t * .014), r * Math.cos(a));
          if (prev != null) {
            int col =
                GlowMesh.blend(0xff32ffc6, 0xff9167ff, .5 + .5 * Math.sin(a * 3 + s.t * .022 + j));
            var up = new Vec3d(0, 10 + 6 * Math.cos(a * 7 + s.t * .025), 0);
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
