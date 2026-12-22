package ru.zlyka.visuals;

import static ru.zlyka.visuals.Feature.*;
import static ru.zlyka.visuals.ZL.*;

public final class Views {
  public static boolean edge() {
    return Helpers.edge();
  }

  public static boolean protect() {
    var p = net.minecraft.client.Minecraft.getInstance().player;
    return p != null && Helpers.protectedTool(p.getMainHandItem());
  }

  public static boolean lock(int index) {
    return LOCK.on() && index == cfg.lockSlot - 1;
  }

  public static boolean hurt() {
    return HURT.on();
  }

  public static boolean stream() {
    return STREAM.on();
  }

  public static boolean guarded() {
    return GUARD.on() && Helpers.combat > 0;
  }

  public static float score() {
    return SCORE.on() ? cfg.scoreScale * .01f : 1;
  }

  public static float gamma(double vanilla) {
    return BRIGHT.on() ? 15f : (float) vanilla;
  }

  public static float aspect() {
    return ASPECT.on() ? cfg.aspect * .01f : 1f;
  }

  private static final Motion zoom = new Motion();

  public static float fov(float vanilla) {
    double intro =
        FLOW.on() && Helpers.worldAge < 35 ? .32 * Math.pow(1 - Helpers.worldAge / 35., 3) : 0;
    return (float)
        (vanilla
            * (1 + intro)
            * zoom.follow(ZOOM.on() ? 1f / cfg.zoomFactor : 1f, 40 - 3 * cfg.zoomSpeed));
  }

  public static boolean wheel(double y) {
    if (!ZOOM.on()
        || y == 0
        || net.minecraft.client.Minecraft.getInstance().gui.screen() != null
        || net.minecraft.client.Minecraft.getInstance().player == null) return false;
    cfg.zoomFactor = Math.clamp(cfg.zoomFactor + (y > 0 ? 1 : -1), 2, 12);
    cfg.save();
    return true;
  }

  public static void weather(
      net.minecraft.client.renderer.state.level.WeatherRenderState s,
      net.minecraft.world.level.Level w,
      net.minecraft.world.phys.Vec3 at,
      int ticks) {
    if (cfg == null
        || !cfg.ambient
        || cfg.weather == 0
        || w.dimension() != net.minecraft.world.level.Level.OVERWORLD) return;
    s.reset();
    if (cfg.weather == 1) return;
    s.radius = 7;
    s.intensity = .8f;
    int x = net.minecraft.util.Mth.floor(at.x),
        z = net.minecraft.util.Mth.floor(at.z),
        y = net.minecraft.util.Mth.floor(at.y);
    for (int i = -7; i <= 7; i++)
      for (int j = -7; j <= 7; j++) {
        int bottom =
            Math.max(
                y - 8,
                w.getHeight(
                    net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING,
                    x + i,
                    z + j));
        if (bottom >= y + 8) continue;
        var piece =
            new net.minecraft.client.renderer.WeatherEffectRenderer.ColumnInstance(
                x + i,
                z + j,
                bottom,
                y + 8,
                0,
                ((x + i) * 31 + (z + j) * 11) % 17 * .06f
                    - (ticks % 100) * (cfg.weather == 2 ? .09f : .01f),
                0x00e000e0);
        (cfg.weather == 2 ? s.rainColumns : s.snowColumns).add(piece);
      }
  }

  public static void inventory(
      net.minecraft.client.gui.GuiGraphicsExtractor g, net.minecraft.world.inventory.Slot slot) {
    var it = slot.getItem();
    if (RARITY.on() && !it.isEmpty()) {
      int tint =
          switch (it.getRarity()) {
            case EPIC -> 0xffdd70ff;
            case RARE -> 0xff57bcff;
            case UNCOMMON -> 0xffecc859;
            default -> it.isEnchanted() ? 0xff8481ff : 0xff9fa9bc;
          };
      Ink.rect(g, slot.x, slot.y, 16, 16, GlowMesh.alpha(tint, .21));
      Ink.rect(g, slot.x, slot.y + 15, 16, 1, tint);
    }
    if (slot.container == net.minecraft.client.Minecraft.getInstance().player.getInventory()
        && lock(slot.getContainerSlot())) g.outline(slot.x, slot.y, 16, 16, Ink.RED);
  }

  public static void shulker(
      net.minecraft.client.gui.GuiGraphicsExtractor g,
      net.minecraft.world.inventory.Slot slot,
      int x,
      int y) {
    if (!SHULKER.on() || slot == null) return;
    var contents = slot.getItem().get(net.minecraft.core.component.DataComponents.CONTAINER);
    if (contents == null) return;
    var list = contents.allItemsCopyStream().limit(27).toList();
    int l = Math.clamp(x - 80, 1, Math.max(1, g.guiWidth() - 169)), t = y < 72 ? y + 14 : y - 68;
    Ink.box(g, l, t, 168, 60, 0xfa101526);
    for (int i = 0; i < 27; i++) {
      int a = l + 4 + i % 9 * 18, b = t + 4 + i / 9 * 18;
      Ink.box(g, a, b, 16, 16, 0x33ffffff);
      if (i < list.size() && !list.get(i).isEmpty()) {
        g.item(list.get(i), a, b);
        g.itemDecorations(Ink.font(), list.get(i), a, b);
      }
    }
  }

  public static boolean scroll(net.minecraft.world.inventory.Slot slot) {
    var c = net.minecraft.client.Minecraft.getInstance();
    if (!SCROLL.on()
        || slot == null
        || !slot.hasItem()
        || !c.hasShiftDown()
        || c.player == null
        || !c.player.containerMenu.getCarried().isEmpty()) return false;
    c.gameMode.handleContainerInput(
        c.player.containerMenu.containerId,
        slot.index,
        0,
        net.minecraft.world.inventory.ContainerInput.QUICK_MOVE,
        c.player);
    return true;
  }

  public static void model(
      net.minecraft.client.renderer.entity.state.AvatarRenderState s,
      com.mojang.blaze3d.vertex.PoseStack m) {
    var p = net.minecraft.client.Minecraft.getInstance().player;
    if (!MODEL.on() || p == null || p.getId() != s.id) return;
    if (cfg.model == 0) m.scale(.62f, .62f, .62f);
    else {
      m.translate(0, s.boundingBoxHeight, 0);
      m.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(180));
    }
  }

  private static net.minecraft.client.CameraType previous;
  public static float yaw, pitch;

  static void restore() {
    pearl = null;
    if (previous != null) {
      net.minecraft.client.Minecraft.getInstance().options.setCameraType(previous);
      previous = null;
    }
  }

  static void cameraTick(net.minecraft.client.Minecraft c) {
    if (!FREE.on()
        || !c.player.isAlive()
        || c.player.isSleeping()
        || c.getCameraEntity() != c.player) {
      if (previous != null) {
        cfg.modules.remove("FREE");
        restore();
      }
      return;
    }
    var rear = net.minecraft.client.CameraType.THIRD_PERSON_BACK;
    if (previous == null) {
      previous = c.options.getCameraType();
      yaw = c.player.getYRot();
      pitch = c.player.getXRot();
      c.options.setCameraType(rear);
    } else if (c.options.getCameraType() != rear) {
      previous = null;
      cfg.modules.remove("FREE");
    }
  }

  public static boolean looking() {
    return previous != null && FREE.on();
  }

  public static float distance(float vanilla) {
    return looking() ? cfg.orbitDistance : vanilla;
  }

  private static net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl
      pearl;

  static void track(
      net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl e) {
    var p = net.minecraft.client.Minecraft.getInstance().player;
    if (PEARL.on() && p != null && e.getOwner() == p) pearl = e;
  }

  public static net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl
      followPearl() {
    var c = net.minecraft.client.Minecraft.getInstance();
    if (pearl == null) return null;
    if (!PEARL.on()
        || pearl.isRemoved()
        || pearl.tickCount > 180
        || pearl.level() != c.level
        || c.player == null
        || !c.player.isAlive()
        || pearl.distanceToSqr(c.player) > 128 * 128
        || c.gui.screen() != null
        || looking()) pearl = null;
    return pearl;
  }

  public static double chunkFade(double vanilla) {
    return CHUNKS.on() ? cfg.fadeTime * .1 : vanilla;
  }

  public static void turn(double x, double y) {
    yaw += (float) (x * .15);
    pitch = Math.clamp(pitch + (float) (y * .15), -90, 90);
  }

  public static boolean drops() {
    return DROP.on();
  }

  public static boolean flash() {
    return FLASH.on();
  }

  public static int flashColor() {
    return cfg.hitColor == 0
        ? cfg.accent()
        : cfg.paint(cfg.hitColor - 1, System.nanoTime() * 1e-10);
  }

  public static void body(
      net.minecraft.client.model.player.PlayerModel m,
      net.minecraft.client.renderer.entity.state.AvatarRenderState s) {
    var p = net.minecraft.client.Minecraft.getInstance().player;
    if (!BODY.on()
        || p == null
        || s.id != p.getId()
        || s.isFallFlying
        || s.isVisuallySwimming
        || s.isPassenger
        || s.isUsingItem
        || s.isSpectator) return;
    float walk = Math.min(s.walkAnimationSpeed, 1),
        swing = (float) Math.sin(s.walkAnimationPos * .6662) * walk;
    float scale = cfg.bodyMotion * .01f;
    float sway = scale * (float) Math.sin(s.ageInTicks * .107) * (1 - walk);
    m.body.zRot += scale * swing * .46f;
    m.body.xRot += sway * .23f;
    m.rightArm.zRot += sway * .5f;
    m.leftArm.zRot -= sway * .5f;
    m.leftArm.xRot += scale * swing * 1.6f;
    m.rightArm.xRot -= scale * swing * 1.6f;
    m.rightLeg.zRot += swing * scale * .42f;
    m.leftLeg.zRot -= swing * scale * .42f;
    m.jacket.loadPose(m.body.storePose());
    m.leftSleeve.loadPose(m.leftArm.storePose());
    m.rightSleeve.loadPose(m.rightArm.storePose());
    m.leftPants.loadPose(m.leftLeg.storePose());
    m.rightPants.loadPose(m.rightLeg.storePose());
  }

  public static final class Entrance {
    private long opened, last;

    public void begin(
        net.minecraft.client.gui.GuiGraphicsExtractor g, boolean active, int distance) {
      var m = g.pose();
      m.pushMatrix();
      if (!active || !WINDOWS.on()) {
        opened = 0;
        return;
      }
      long now = System.nanoTime();
      if (opened == 0 || now - last > 350_000_000L) opened = now;
      last = now;
      float f = Math.min(1, (now - opened) * (.5f + cfg.motionSpeed * .09f) / 180000000f);
      m.translate(0, distance * (1 - f) * (1 - f) * (1 - f));
    }
  }
}
