package ru.zlyka.visuals;

import static ru.zlyka.visuals.Ink.*;
import static ru.zlyka.visuals.ZL.*;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Item;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.Vec3d;

public final class Feedback {
  static final String[] SOUNDS = {
    "Кристалл", "Стрела", "Опыт", "Колокол", "Арфа", "Крит", "Свой WAV"
  };
  private static LivingEntity candidate;
  private static int pending, age;
  private static float health, loss;
  static Vec3d burst;
  private static Item worn;
  private static boolean full;

  static void reset() {
    candidate = null;
    burst = null;
    worn = null;
    full = false;
    pending = 0;
    age = 100;
  }

  static void watch(LivingEntity e) {
    Helpers.combat = cfg.guardTime * 20;
    if (cfg.shift && cfg.pose != 0) Helpers.crouch = 3;
    Scene.watch(e);
    critical = -1;
    candidate = e;
    pending = 9;
    health = e.getHealth() + e.getAbsorptionAmount();
  }

  private static int critical = -1;

  public static void critical(net.minecraft.entity.Entity entity) {
    critical(entity.getId());
  }

  public static void critical(int id) {
    if (candidate != null && candidate.getId() == id) critical = id;
  }

  static void play(MinecraftClient c) {
    play(c, false);
  }

  static void play(MinecraftClient c, boolean crit) {
    int selection = crit ? cfg.crit : cfg.chime;
    float volume = (crit ? cfg.critVol : cfg.volume) * .1f;
    if (selection == 6) {
      HitAudio.play(c, crit, volume);
      return;
    }
    if (c.player != null)
      c.player.playSound(
          switch (selection) {
            case 1 -> SoundEvents.ENTITY_ARROW_HIT_PLAYER;
            case 2 -> SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP;
            case 3 -> SoundEvents.BLOCK_BELL_USE;
            case 4 -> SoundEvents.BLOCK_NOTE_BLOCK_HARP.value();
            case 5 -> SoundEvents.ENTITY_PLAYER_ATTACK_CRIT;
            default -> SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME;
          },
          volume,
          1.3f);
  }

  static int age() {
    return age;
  }

  static LivingEntity focused(MinecraftClient c) {
    if (c.crosshairTarget instanceof EntityHitResult hit
        && hit.getEntity() instanceof LivingEntity e
        && e.isAlive()
        && !e.isInvisibleTo(c.player)
        && c.player.canSee(e)) return e;
    return null;
  }

  static void tick(MinecraftClient c) {
    var p = c.player;
    if (age < 100) age++;
    if (candidate != null) {
      if (--pending <= 0
          || candidate.isRemoved()
          || candidate.isInvisibleTo(p)
          || !p.canSee(candidate)) candidate = null;
      else {
        float change = health - candidate.getHealth() - candidate.getAbsorptionAmount();
        if (change > .01f) {
          loss = change;
          age = 0;
          burst = candidate.getEntityPos().add(0, candidate.getHeight() * .6, 0);
          if (Feature.CHIME.on()) play(c, cfg.critSound && critical == candidate.getId());
          candidate = null;
        }
      }
    }
    var tool = p.getMainHandStack();
    if (Feature.TOOLS.on()
        && tool.isDamageable()
        && (long) (tool.getMaxDamage() - tool.getDamage()) * 100
            <= (long) cfg.toolAlert * tool.getMaxDamage()) {
      if (worn != tool.getItem())
        hud.notice(
            tool.getName().getString()
                + "  •  "
                + (tool.getMaxDamage() - tool.getDamage())
                + " ед. прочности");
      worn = tool.getItem();
    } else worn = null;
    boolean packed = Feature.FULL.on() && p.getInventory().getEmptySlot() < 0;
    if (packed && !full) hud.notice("Инвентарь заполнен");
    full = packed;
    if (Feature.EXPIRY.on())
      for (var e : p.getStatusEffects())
        if (!e.isInfinite() && e.getDuration() == cfg.expireSec * 20)
          hud.notice(
              e.getEffectType().value().getName().getString()
                  + "  •  осталось "
                  + cfg.expireSec
                  + " с");
  }

  static void draw(DrawContext g, MinecraftClient c) {
    int w = g.getScaledWindowWidth(), h = g.getScaledWindowHeight(), x = w / 2, y = h / 2;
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
        && !c.player.getAbilities().creativeMode) {
      int a = GlowMesh.alpha(RED, .19 + .095 * Math.sin(System.nanoTime() / 1.9e8));
      g.fillGradient(0, 0, w, h / 8, a, 0x00ff4455);
      g.fillGradient(0, h - h / 8, w, h, 0x00ff4455, a);
    }
    float t = age + c.getRenderTickCounter().getTickProgress(false);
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
