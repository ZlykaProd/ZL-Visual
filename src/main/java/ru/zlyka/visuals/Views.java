package ru.zlyka.visuals;

import static ru.zlyka.visuals.Feature.*;
import static ru.zlyka.visuals.ZL.*;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.state.WeatherRenderState;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.*;
import net.minecraft.screen.slot.Slot;
import net.minecraft.util.math.*;

public final class Views {
  public static boolean edge() {
    return Helpers.edge();
  }

  public static boolean protect() {
    var p = MinecraftClient.getInstance().player;
    return p != null && Helpers.protectedTool(p.getMainHandStack());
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
        || MinecraftClient.getInstance().currentScreen != null
        || MinecraftClient.getInstance().player == null) return false;
    cfg.zoomFactor = Math.clamp(cfg.zoomFactor + (y > 0 ? 1 : -1), 2, 12);
    cfg.save();
    return true;
  }

  public static void weather(
      WeatherRenderState s, net.minecraft.world.World w, Vec3d at, int ticks) {
    if (cfg == null
        || !cfg.ambient
        || cfg.weather == 0
        || w.getRegistryKey() != net.minecraft.world.World.OVERWORLD) return;
    s.clear();
    if (cfg.weather == 1) return;
    s.radius = 7;
    s.intensity = .8f;
    int x = MathHelper.floor(at.x), z = MathHelper.floor(at.z), y = MathHelper.floor(at.y);
    for (int i = -7; i <= 7; i++)
      for (int j = -7; j <= 7; j++) {
        int bottom =
            Math.max(
                y - 8, w.getTopY(net.minecraft.world.Heightmap.Type.MOTION_BLOCKING, x + i, z + j));
        if (bottom >= y + 8) continue;
        var piece =
            new net.minecraft.client.render.WeatherRendering.Piece(
                x + i,
                z + j,
                bottom,
                y + 8,
                0,
                ((x + i) * 31 + (z + j) * 11) % 17 * .06f
                    - (ticks % 100) * (cfg.weather == 2 ? .09f : .01f),
                0x00e000e0);
        (cfg.weather == 2 ? s.rainPieces : s.snowPieces).add(piece);
      }
  }

  public static void inventory(DrawContext g, Slot slot) {
    var it = slot.getStack();
    if (RARITY.on() && !it.isEmpty()) {
      int tint =
          switch (it.getRarity()) {
            case EPIC -> 0xffdd70ff;
            case RARE -> 0xff57bcff;
            case UNCOMMON -> 0xffecc859;
            default -> it.hasEnchantments() ? 0xff8481ff : 0xff9fa9bc;
          };
      Ink.rect(g, slot.x, slot.y, 16, 16, GlowMesh.alpha(tint, .21));
      Ink.rect(g, slot.x, slot.y + 15, 16, 1, tint);
    }
    if (slot.inventory == MinecraftClient.getInstance().player.getInventory()
        && lock(slot.getIndex())) g.drawStrokedRectangle(slot.x, slot.y, 16, 16, Ink.RED);
  }

  public static void shulker(DrawContext g, Slot slot, int x, int y) {
    if (!SHULKER.on() || slot == null) return;
    var contents = slot.getStack().get(DataComponentTypes.CONTAINER);
    if (contents == null) return;
    var list = contents.stream().limit(27).toList();
    int l = Math.clamp(x - 80, 1, Math.max(1, g.getScaledWindowWidth() - 169)),
        t = y < 72 ? y + 14 : y - 68;
    Ink.box(g, l, t, 168, 60, 0xfa101526);
    for (int i = 0; i < 27; i++) {
      int a = l + 4 + i % 9 * 18, b = t + 4 + i / 9 * 18;
      Ink.box(g, a, b, 16, 16, 0x33ffffff);
      if (i < list.size() && !list.get(i).isEmpty()) {
        g.drawItem(list.get(i), a, b);
        g.drawStackOverlay(Ink.font(), list.get(i), a, b);
      }
    }
  }

  public static boolean scroll(Slot slot) {
    var c = MinecraftClient.getInstance();
    if (!SCROLL.on()
        || slot == null
        || !slot.hasStack()
        || !c.isShiftPressed()
        || c.player == null
        || !c.player.currentScreenHandler.getCursorStack().isEmpty()) return false;
    c.interactionManager.clickSlot(
        c.player.currentScreenHandler.syncId,
        slot.id,
        0,
        net.minecraft.screen.slot.SlotActionType.QUICK_MOVE,
        c.player);
    return true;
  }

  public static void model(
      net.minecraft.client.render.entity.state.PlayerEntityRenderState s,
      net.minecraft.client.util.math.MatrixStack m) {
    var p = MinecraftClient.getInstance().player;
    if (!MODEL.on() || p == null || p.getId() != s.id) return;
    if (cfg.model == 0) m.scale(.62f, .62f, .62f);
    else {
      m.translate(0, s.height, 0);
      m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(180));
    }
  }

  private static net.minecraft.client.option.Perspective previous;
  public static float yaw, pitch;

  static void restore() {
    pearl = null;
    if (previous != null) {
      MinecraftClient.getInstance().options.setPerspective(previous);
      previous = null;
    }
  }

  static void cameraTick(MinecraftClient c) {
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
    var rear = net.minecraft.client.option.Perspective.THIRD_PERSON_BACK;
    if (previous == null) {
      previous = c.options.getPerspective();
      yaw = c.player.getYaw();
      pitch = c.player.getPitch();
      c.options.setPerspective(rear);
    } else if (c.options.getPerspective() != rear) {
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

  private static net.minecraft.entity.projectile.thrown.EnderPearlEntity pearl;

  static void track(net.minecraft.entity.projectile.thrown.EnderPearlEntity e) {
    var p = MinecraftClient.getInstance().player;
    if (PEARL.on() && p != null && e.getOwner() == p) pearl = e;
  }

  public static net.minecraft.entity.projectile.thrown.EnderPearlEntity followPearl() {
    var c = MinecraftClient.getInstance();
    if (pearl == null) return null;
    if (!PEARL.on()
        || pearl.isRemoved()
        || pearl.age > 180
        || pearl.getEntityWorld() != c.world
        || c.player == null
        || !c.player.isAlive()
        || pearl.squaredDistanceTo(c.player) > 128 * 128
        || c.currentScreen != null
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
      net.minecraft.client.render.entity.model.PlayerEntityModel m,
      net.minecraft.client.render.entity.state.PlayerEntityRenderState s) {
    var p = MinecraftClient.getInstance().player;
    if (!BODY.on()
        || p == null
        || s.id != p.getId()
        || s.isGliding
        || s.isSwimming
        || s.hasVehicle
        || s.isUsingItem
        || s.spectator) return;
    float walk = Math.min(s.limbSwingAmplitude, 1),
        swing = (float) Math.sin(s.limbSwingAnimationProgress * .6662) * walk;
    float scale = cfg.bodyMotion * .01f;
    float sway = scale * (float) Math.sin(s.age * .107) * (1 - walk);
    m.body.roll += scale * swing * .46f;
    m.body.pitch += sway * .23f;
    m.rightArm.roll += sway * .5f;
    m.leftArm.roll -= sway * .5f;
    m.leftArm.pitch += scale * swing * 1.6f;
    m.rightArm.pitch -= scale * swing * 1.6f;
    m.rightLeg.roll += swing * scale * .42f;
    m.leftLeg.roll -= swing * scale * .42f;
    m.jacket.setTransform(m.body.getTransform());
    m.leftSleeve.setTransform(m.leftArm.getTransform());
    m.rightSleeve.setTransform(m.rightArm.getTransform());
    m.leftPants.setTransform(m.leftLeg.getTransform());
    m.rightPants.setTransform(m.rightLeg.getTransform());
  }

  public static final class Entrance {
    private long opened, last;

    public void begin(DrawContext g, boolean active, int distance) {
      var m = g.getMatrices();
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
