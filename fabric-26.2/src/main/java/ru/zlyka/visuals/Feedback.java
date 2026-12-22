package ru.zlyka.visuals;

import static ru.zlyka.visuals.Ink.*;
import static ru.zlyka.visuals.ZL.*;

public final class Feedback {
  static final String[] SOUNDS = {
    "Кристалл", "Стрела", "Опыт", "Колокол", "Арфа", "Крит", "Свой WAV"
  };
  private static net.minecraft.world.entity.LivingEntity candidate;
  private static int pending, age;
  private static float health, loss;
  static net.minecraft.world.phys.Vec3 burst;
  private static net.minecraft.world.item.Item worn;
  private static boolean full;

  static void reset() {
    candidate = null;
    burst = null;
    worn = null;
    full = false;
    pending = 0;
    age = 100;
  }

  static void watch(net.minecraft.world.entity.LivingEntity e) {
    Helpers.combat = cfg.guardTime * 20;
    if (cfg.shift && cfg.pose != 0) Helpers.crouch = 3;
    Scene.watch(e);
    critical = -1;
    candidate = e;
    pending = 9;
    health = e.getHealth() + e.getAbsorptionAmount();
  }

  private static int critical = -1;

  public static void critical(net.minecraft.world.entity.Entity entity) {
    critical(entity.getId());
  }

  public static void critical(int id) {
    if (candidate != null && candidate.getId() == id) critical = id;
  }

  static void play(net.minecraft.client.Minecraft c) {
    play(c, false);
  }

  static void play(net.minecraft.client.Minecraft c, boolean crit) {
    int selection = crit ? cfg.crit : cfg.chime;
    float volume = (crit ? cfg.critVol : cfg.volume) * .1f;
    if (selection == 6) {
      HitAudio.play(c, crit, volume);
      return;
    }
    if (c.player != null)
      c.player.playSound(
          switch (selection) {
            case 1 -> net.minecraft.sounds.SoundEvents.ARROW_HIT_PLAYER;
            case 2 -> net.minecraft.sounds.SoundEvents.EXPERIENCE_ORB_PICKUP;
            case 3 -> net.minecraft.sounds.SoundEvents.BELL_BLOCK;
            case 4 -> net.minecraft.sounds.SoundEvents.NOTE_BLOCK_HARP.value();
            case 5 -> net.minecraft.sounds.SoundEvents.PLAYER_ATTACK_CRIT;
            default -> net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_CHIME;
          },
          volume,
          1.3f);
  }

  static int age() {
    return age;
  }

  static net.minecraft.world.entity.LivingEntity focused(net.minecraft.client.Minecraft c) {
    if (c.hitResult instanceof net.minecraft.world.phys.EntityHitResult hit
        && hit.getEntity() instanceof net.minecraft.world.entity.LivingEntity e
        && e.isAlive()
        && !e.isInvisibleTo(c.player)
        && c.player.hasLineOfSight(e)) return e;
    return null;
  }

  static void tick(net.minecraft.client.Minecraft c) {
    var p = c.player;
    if (age < 100) age++;
    if (candidate != null) {
      if (--pending <= 0
          || candidate.isRemoved()
          || candidate.isInvisibleTo(p)
          || !p.hasLineOfSight(candidate)) candidate = null;
      else {
        float change = health - candidate.getHealth() - candidate.getAbsorptionAmount();
        if (change > .01f) {
          loss = change;
          age = 0;
          burst = candidate.position().add(0, candidate.getBbHeight() * .6, 0);
          if (Feature.CHIME.on()) play(c, cfg.critSound && critical == candidate.getId());
          candidate = null;
        }
      }
    }
    var tool = p.getMainHandItem();
    if (Feature.TOOLS.on()
        && tool.isDamageableItem()
        && (long) (tool.getMaxDamage() - tool.getDamageValue()) * 100
            <= (long) cfg.toolAlert * tool.getMaxDamage()) {
      if (worn != tool.getItem())
        hud.notice(
            tool.getHoverName().getString()
                + "  •  "
                + (tool.getMaxDamage() - tool.getDamageValue())
                + " ед. прочности");
      worn = tool.getItem();
    } else worn = null;
    boolean packed = Feature.FULL.on() && p.getInventory().getFreeSlot() < 0;
    if (packed && !full) hud.notice("Инвентарь заполнен");
    full = packed;
    if (Feature.EXPIRY.on())
      for (var e : p.getActiveEffects())
        if (!e.isInfiniteDuration() && e.getDuration() == cfg.expireSec * 20)
          hud.notice(
              e.getEffect().value().getDisplayName().getString()
                  + "  •  осталось "
                  + cfg.expireSec
                  + " с");
  }

  static void draw(
      net.minecraft.client.gui.GuiGraphicsExtractor g, net.minecraft.client.Minecraft c) {
    int w = g.guiWidth(), h = g.guiHeight(), x = w / 2, y = h / 2;
    if (Helpers.timer > 0) {
      box(g, x - 23, 24, 46, 15, 0xcf101222);
      center(g, ((Helpers.timer + 19) / 20) + " с", x, 28, cfg.accent());
    }
    if (Feature.RECALL.on()) {
      box(g, x - 20, 5, 40, 14, 0xcf101222);
      center(g, "● REC", x, 8, RED);
    }
    if (c.player.isSpectator()) return;
    if (Feature.HP.on()) {
      var e = focused(c);
      if (e != null) {
        String s = (int) Math.ceil(e.getHealth() + e.getAbsorptionAmount()) + " HP";
        int yy = y + 20;
        box(g, x - 26, yy, 52, 18, 0xdc101322);
        center(g, s, x, yy + 3, PAPER);
        bar(g, x - 21, yy + 13, 42, 2, e.getHealth() / Math.max(1, e.getMaxHealth()), cfg.accent());
      }
    }
    if (Feature.HEALTH.on()
        && c.player.getHealth() <= cfg.lowHp
        && !c.player.getAbilities().instabuild) {
      int a = GlowMesh.alpha(RED, .19 + .095 * Math.sin(System.nanoTime() / 1.9e8));
      g.fillGradient(0, 0, w, h / 8, a, 0x00ff4455);
      g.fillGradient(0, h - h / 8, w, h, 0x00ff4455, a);
    }
    float t = age + c.getDeltaTracker().getGameTimeDeltaPartialTick(false);
    if (Feature.MARKER.on() && t < cfg.hitTime) {
      float f = t / cfg.hitTime;
      int color = GlowMesh.alpha(cfg.accent(), 1 - f * f);
      int gap = 5 + Math.round(5 * f);
      for (int i = gap; i < gap + cfg.markerSize; i++) {
        rect(g, x + i, y - i, 1, 1, color);
        rect(g, x - i, y + i, 1, 1, color);
        rect(g, x - i, y - i, 1, 1, color);
        rect(g, x + i, y + i, 1, 1, color);
      }
    }
    if (Feature.DAMAGE.on() && t < cfg.damageTime) {
      double f = t / cfg.damageTime;
      var s = "−" + Math.round(loss * 10) / 10f + " HP";
      int yy = y - 14 - (int) (18 * f);
      text(g, s, x + 12, yy + 1, GlowMesh.alpha(0xff100c14, 1 - f));
      text(g, s, x + 12, yy, GlowMesh.alpha(RED, 1 - f * f));
    }
  }
}
