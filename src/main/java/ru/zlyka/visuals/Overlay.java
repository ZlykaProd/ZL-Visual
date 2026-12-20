package ru.zlyka.visuals;

import static ru.zlyka.visuals.Ink.*;
import static ru.zlyka.visuals.LayoutScreen.Part.*;
import static ru.zlyka.visuals.ZL.*;

import java.util.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.thrown.EnderPearlEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.EntityHitResult;

final class Overlay {
  private static final String[] ARROWS = {"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};
  private static final EquipmentSlot[] GEAR = {
    EquipmentSlot.MAINHAND,
    EquipmentSlot.OFFHAND,
    EquipmentSlot.HEAD,
    EquipmentSlot.CHEST,
    EquipmentSlot.LEGS,
    EquipmentSlot.FEET
  };
  private final Map<Identifier, Integer> own = new LinkedHashMap<>();
  private final Map<UUID, Integer> pearls = new HashMap<>();
  private LivingEntity target;
  private int lifetime, attack, lastSwing;
  private final ObservedEffects effects = new ObservedEffects();
  private final List<String> details = new ArrayList<>(4);

  private final float[] speeds = new float[100];
  private int index, notifyTicks;
  private String message = "";
  private static final java.time.format.DateTimeFormatter TIME =
      java.time.format.DateTimeFormatter.ofPattern("HH:mm:ss");

  void notice(String value) {
    message = value;
    notifyTicks = 42;
  }

  void reset() {
    java.util.Arrays.fill(speeds, 0);
    index = notifyTicks = 0;

    Meter.reset();
    target = null;
    own.clear();
    pearls.clear();
    details.clear();
    effects.clear();
    lifetime = attack = lastSwing = 0;
  }

  void cooldown(Identifier group, int ticks) {
    if (ticks > 0) own.put(group, ticks);
    else own.remove(group);
  }

  void pearl(EnderPearlEntity e) {
    if (e.getOwner() instanceof PlayerEntity player
        && player != MinecraftClient.getInstance().player
        && MinecraftClient.getInstance().player != null
        && MinecraftClient.getInstance().player.canSee(player)) pearls.put(player.getUuid(), 20);
  }

  private static <K> void advance(Map<K, Integer> waits) {
    if (!waits.isEmpty()) {
      waits.replaceAll((id, n) -> n - 1);
      waits.values().removeIf(t -> t <= 0);
    }
  }

  void tick(MinecraftClient c) {
    var me = c.player;
    speeds[index] = (float) (20 * Math.hypot(me.getX() - me.lastX, me.getZ() - me.lastZ));
    index = (index + 1) % speeds.length;
    if (notifyTicks > 0) notifyTicks--;
    advance(own);
    advance(pearls);
    effects.tick();
    if (!cfg.hud) {
      target = null;
      return;
    }
    if (c.crosshairTarget instanceof EntityHitResult hit
        && hit.getEntity() instanceof LivingEntity e
        && e.isAlive()
        && !e.isInvisibleTo(c.player)
        && e != c.player) {
      if (e != target) {
        attack = lastSwing = 0;
        target = e;
      }
      lifetime = 64;
    }
    if (target == null) return;
    if (--lifetime <= 0
        || target.isRemoved()
        || !target.isAlive()
        || target.isInvisibleTo(c.player)
        || !c.player.canSee(target)) {
      target = null;
      return;
    }
    if (attack > 0) attack--;
    if (target instanceof PlayerEntity player) {
      if (player.handSwinging && (lastSwing == 0 || player.handSwingTicks < lastSwing))
        attack = Math.clamp(Math.round(player.getAttackCooldownProgressPerTick()), 1, 200);
      lastSwing = player.handSwinging ? Math.max(1, player.handSwingTicks) : 0;
      if (cfg.timers) effects.observe(player);
    }
    details.clear();
    if (!cfg.timers) return;
    String timers = "";
    Integer pearl = pearls.get(target.getUuid());
    if (attack > 0) timers = "Удар ≈" + Logic.tenths(attack) + "с";
    if (pearl != null)
      timers += (timers.isEmpty() ? "" : "   ") + "Перл ≈" + Logic.tenths(pearl) + "с";
    if (!timers.isEmpty()) details.add(timers);
    if (target.isUsingItem()) {
      ItemStack current = target.getActiveItem();
      int left = target.getItemUseTimeLeft();
      if (left > 0 && left < 1200)
        details.add(fit(current.getName().getString(), 95) + "  " + Logic.tenths(left) + "с");
    }
    effects.append(target, details);
  }

  void render(DrawContext g, RenderTickCounter ticks) {
    var c = MinecraftClient.getInstance();
    var p = c.player;
    if (c.world == null || p == null || c.options.hudHidden || c.currentScreen != null) return;
    paint(g);
  }

  private static void title(DrawContext g, int icon, String title, int w, int h) {
    box(g, 0, 0, w, h, GLASS);
    Face.icon(g, icon, 4, 3, 13, cfg.accent());
    text(g, title, 20, 5, cfg.tone(.07));
    rect(g, 5, 17, w - 10, 1, 0x24ffffff);
  }

  void paint(DrawContext g) {
    var c = MinecraftClient.getInstance();
    var p = c.player;
    if (p == null) return;
    for (var part : LayoutScreen.Part.values()) part.shown = false;
    GRAPH.draw(
        g,
        () -> {
          box(g, 0, 0, 110, 33, GLASS);
          text(g, "Скорость", 6, 4, PAPER);
          end(
              g,
              (Math.round(speeds[(index + 99) % 100] * 10) / 10f) + " м/с",
              104,
              4,
              cfg.accent());
          float peak = 8;
          for (float v : speeds) peak = Math.max(v, peak);
          int prev = 0;
          for (int j = 0; j < 100; j++) {
            int ht = Math.round(12 * speeds[(index + j) % 100] / peak);
            int color = cfg.tone(j * .0016);
            rect(g, 5 + j, 29 - ht, 1, ht, (color & 0xffffff) | 0x38000000);
            rect(
                g,
                5 + j,
                28 - Math.max(j == 0 ? ht : prev, ht),
                1,
                1 + (j == 0 ? 0 : Math.abs(ht - prev)),
                color);
            prev = ht;
          }
        });
    CLOCK.draw(
        g,
        () -> {
          box(g, 0, 0, 76, 20, GLASS);
          Face.icon(g, 15, 4, 3, 14, cfg.accent());
          center(g, TIME.format(java.time.LocalTime.now()), 46, 6, PAPER);
        });
    if (notifyTicks > 0) {
      String s = fit(message, g.getScaledWindowWidth() / 2);
      int w = width(s) + 31, x = 7, y = g.getScaledWindowHeight() - 69;
      box(g, x, y, w, 19, GLASS);
      Face.icon(g, 7, x + 4, y + 2, 15, cfg.accent());
      text(g, s, x + 22, y + 6, PAPER);
    }
    if (cfg.meter)
      BRAND.draw(
          g,
          () -> {
            var entry = c.getNetworkHandler().getPlayerListEntry(p.getUuid());
            String ping =
                c.isInSingleplayer() ? "SOLO" : entry == null ? "—" : entry.getLatency() + " ms";
            int a = cfg.accent();
            box(g, 0, 0, 21, 21, GLASS);
            Face.icon(g, 7, 2, 2, 17, a);
            box(g, 24, 0, 216, 21, GLASS);
            text(g, "ZL Visuals", 30, 7, a);
            for (int x : new int[] {82, 131, 186}) rect(g, x, 5, 1, 11, 0x55ffffff);
            center(g, fit("FPS " + c.getCurrentFps(), 44), 107, 7, PAPER);
            center(g, fit(ping.equals("SOLO") ? "Solo" : "Ping " + ping, 50), 159, 7, PAPER);
            center(g, "TPS " + Meter.tps(), 213, 7, cfg.tone(.18));
          });
    if (cfg.hud && target != null && target.isAlive()) TARGET.draw(g, () -> target(g, c, 0, 0));
    ROUTE.draw(
        g,
        () -> {
          int y = 0;
          Mark goal = nav.goal();
          if (goal != null) y = waypoint(g, c, goal, y, goal == nav.event ? WARN : cfg.accent());
          if (cfg.scan) {
            var hits = survey.results();
            if (!hits.isEmpty()) {
              Mark m = hits.getFirst();
              if (!m.equals(goal)) waypoint(g, c, m, y, 0xffb2b7ff);
            } else {
              String s = "Сканер  " + survey.status();
              box(g, 0, y, width(s) + 14, 16, GLASS);
              text(g, s, 7, y + 4, MUTED);
            }
          }
        });
    if (cfg.timers)
      COOLDOWNS.draw(
          g,
          () -> {
            title(g, 15, "Перезарядки", 132, Math.min(3, own.size()) * 16 + 21);
            int y = 20;
            for (var entry : own.entrySet()) {
              if (y >= 68) break;
              String name =
                  Registries.ITEM
                      .getOptionalValue(entry.getKey())
                      .map(i -> i.getName().getString())
                      .orElse(entry.getKey().getPath());

              text(g, fit(name, 79), 6, y + 4, PAPER);
              end(g, Logic.tenths(entry.getValue()) + "с", 126, y + 4, cfg.accent());
              y += 16;
            }
          });
    POSITION.draw(
        g,
        () -> {
          String xyz = p.getBlockX() + ", " + p.getBlockY() + ", " + p.getBlockZ();
          box(g, 0, 0, 177, 20, GLASS);
          Face.icon(g, 5, 3, 3, 14, cfg.accent());
          text(g, fit(xyz, 89), 19, 6, PAPER);
          rect(g, 112, 5, 1, 10, 0x55ffffff);
          end(
              g,
              "BPS  " + Math.round(speeds[(index + 99) % 100] * 10) / 10.,
              170,
              6,
              cfg.tone(.12));
        });
    if (!p.isSpectator())
      BAG.draw(
          g,
          () -> {
            title(g, 10, "Инвентарь", 179, 78);
            for (int i = 0; i < 27; i++) {
              var stack = p.getInventory().getStack(9 + i);
              int x = 5 + i % 9 * 19, y = 20 + i / 9 * 19;
              box(g, x, y, 17, 17, 0x24ffffff);
              if (!stack.isEmpty()) {
                g.drawItem(stack, x, y);
                g.drawStackOverlay(font(), stack, x, y);
              }
            }
          });
    if (!p.isSpectator()) {
      ARMOR.draw(
          g,
          () -> {
            title(g, 2, "Броня", 105, 46);
            g.getMatrices().pushMatrix();
            g.getMatrices().translate(0, 16);
            for (int i = 0; i < 4; i++) {
              var item = p.getEquippedStack(GEAR[2 + i]);
              int x = 4 + i * 24;
              box(g, x, 3, 21, 19, 0xff26262e);
              if (!item.isEmpty()) g.drawItem(item, x + 2, 4);
              else {
                int[][] icons = {
                  {62, 127, 127, 65, 65, 65, 0},
                  {99, 119, 127, 62, 62, 62, 62},
                  {127, 127, 119, 99, 99, 99, 99},
                  {0, 54, 54, 54, 54, 119, 119}
                };
                glyph(g, x + 7, 9, SUB, icons[i]);
              }
              float remain =
                  item.isDamageable()
                      ? 1 - item.getDamage() / (float) item.getMaxDamage()
                      : item.isEmpty() ? 0 : 1;
              bar(g, x, 24, 21, 2, remain, remain < .2 ? RED : cfg.tone(i * .04));
            }
            g.getMatrices().popMatrix();
          });
      if (cfg.food && !p.getAbilities().creativeMode) MEAL.draw(g, () -> food(g, c));
    }
    MODES.draw(
        g,
        () -> {
          String[] types = {
            "sprint", "shift", "eat", "potion", "fish", "scan", "fps", "halo", "trail", "rings",
            "ambient"
          };
          String[] names = {
            "Автоспринт",
            "Авто-шифт",
            "Авто-еда",
            "Авто-зелье",
            "Рыбалка",
            "Сканер",
            "Авто FPS",
            "Нимб",
            "Световой след",
            "Круг прыжка",
            "Атмосфера"
          };
          boolean[] active = {
            cfg.sprint,
            cfg.shift,
            cfg.eat,
            cfg.potion,
            cfg.fish,
            cfg.scan,
            cfg.original != null,
            cfg.halo,
            cfg.trail,
            cfg.rings,
            cfg.ambient
          };
          int row = 0;
          for (int i = 0; i < active.length; i++)
            if (active[i]) {
              var key = keys.get(types[i]);
              String suffix =
                  key.isUnbound() ? "" : "   " + key.getBoundKeyLocalizedText().getString();
              String line = fit(names[i] + suffix, 100);
              int w = width(line) + 11, y = row * 15;
              box(g, 111 - w, y, w, 14, GLASS);
              end(g, line, 106, y + 3, cfg.tone(row++ * .076));
            }
        });
    POTIONS.draw(
        g,
        () -> {
          title(g, 7, "Эффекты", 130, 21 + 15 * Math.min(4, p.getStatusEffects().size()));
          int i = 0;
          for (var e : p.getStatusEffects()) {
            if (i >= 4) break;
            int y = 21 + i++ * 15;
            g.drawGuiTexture(
                net.minecraft.client.gl.RenderPipelines.GUI_TEXTURED,
                net.minecraft.client.gui.hud.InGameHud.getEffectTexture(e.getEffectType()),
                4,
                y,
                12,
                12);
            text(
                g,
                fit(
                    e.getEffectType().value().getName().getString()
                        + (e.getAmplifier() > 0 ? " " + (e.getAmplifier() + 1) : ""),
                    73),
                19,
                y + 2,
                PAPER);
            end(g, Logic.duration(e.isInfinite() ? -1 : e.getDuration()), 125, y + 2, cfg.accent());
          }
        });
    KEYS.draw(
        g,
        () -> {
          var o = c.options;
          var movement =
              new net.minecraft.client.option.KeyBinding[] {
                o.forwardKey, o.leftKey, o.backKey, o.rightKey
              };
          for (int i = 0; i < 4; i++) {
            var key = movement[i];
            int x = i == 0 ? 26 : (i - 1) * 26, y = i == 0 ? 0 : 18;
            boolean down = key.isPressed();
            box(g, x, y, 24, 16, down ? cfg.tone(i * .07) : GLASS);
            center(
                g,
                fit(key.getBoundKeyLocalizedText().getString().toUpperCase(Locale.ROOT), 21),
                x + 12,
                y + 4,
                down ? 0xff0a1723 : PAPER);
          }
          for (int i = 0; i < 2; i++) {
            int x = i * 39;
            box(g, x, 36, 37, 24, GLASS);
            center(g, i == 0 ? "ЛКМ" : "ПКМ", x + 18, 39, PAPER);
            center(g, Meter.clicks(i) + " CPS", x + 18, 49, cfg.tone(i * .11));
          }
          box(g, 0, 62, 76, 15, o.jumpKey.isPressed() ? cfg.accent() : GLASS);
          center(
              g,
              fit(o.jumpKey.getBoundKeyLocalizedText().getString(), 71),
              38,
              65,
              o.jumpKey.isPressed() ? 0xff101928 : PAPER);
          for (int i = 0; i < 2; i++) {
            var key = i == 0 ? o.sprintKey : o.sneakKey;
            box(g, i * 39, 79, 37, 16, key.isPressed() ? cfg.accent() : GLASS);
            center(
                g,
                fit(
                    key.getBoundKeyLocalizedText()
                        .getString()
                        .replace("Left ", "")
                        .replace("Right ", "")
                        .replace("Control", "Ctrl")
                        .replace("Левый ", "")
                        .replace("Правый ", ""),
                    34),
                i * 39 + 18,
                83,
                key.isPressed() ? 0xff101928 : PAPER);
          }
        });
    if (cfg.noFire && p.isOnFire()) {
      int x = g.getScaledWindowWidth() / 2, y = g.getScaledWindowHeight() / 2;
      box(g, x - 25, y + 20, 50, 16, GLASS);
      center(g, "Горение", x, y + 24, WARN);
    }
  }

  int targetHeight() {
    return 58 + Math.min(details.size(), 4) * 11;
  }

  private int target(DrawContext g, MinecraftClient c, int x, int y) {
    int w = 153, lines = Math.min(details.size(), 4), h = 58 + lines * 11;
    box(g, x, y, w, h, GLASS);
    String name = target.getName().getString();
    int a = cfg.accent();
    box(g, x + 6, y + 6, 25, 25, 0xff2e2e38);
    if (target instanceof AbstractClientPlayerEntity player)
      PlayerSkinDrawer.draw(g, player.getSkin(), x + 8, y + 8, 21);
    else
      center(
          g,
          name.isBlank() ? "•" : name.substring(0, name.offsetByCodePoints(0, 1)),
          x + 18,
          y + 15,
          a);
    String range = Logic.tenths(Math.round(c.player.distanceTo(target) * 20)) + " м";
    text(g, fit(name, w - 51 - width(range)), x + 37, y + 6, PAPER);
    end(g, range, x + w - 6, y + 6, MUTED);
    float hp = target.getHealth(),
        max = Math.max(1, target.getMaxHealth()),
        extra = target.getAbsorptionAmount();
    String health =
        (int) Math.ceil(hp)
            + "/"
            + (int) Math.ceil(max)
            + (extra > 0 ? "+" + (int) Math.ceil(extra) : "");
    text(g, health, x + 37, y + 18, hp < max * .3 ? RED : a);
    end(g, "Бр. " + target.getArmor(), x + w - 6, y + 18, MUTED);
    bar(g, x + 37, y + 29, w - 43, 3, hp / max, hp < max * .3f ? RED : a);
    if (extra > 0)
      rect(g, x + 37, y + 32, Math.round((w - 43) * Math.min(1, extra / max)), 1, WARN);
    int i = 0;
    for (var slot : GEAR) {
      int xx = x + 6 + 24 * i++;
      box(g, xx, y + 36, 21, 18, 0xff282830);
      ItemStack item = target.getEquippedStack(slot);
      if (!item.isEmpty()) g.drawItem(item, xx + 2, y + 37);
      else rect(g, xx + 8, y + 45, 5, 1, 0xff51617a);
    }
    for (int j = 0; j < lines; j++)
      text(g, fit(details.get(j), w - 14), x + 7, y + 58 + j * 11, MUTED);
    return y + h + 3;
  }

  private static int waypoint(DrawContext g, MinecraftClient c, Mark m, int y, int accent) {
    var p = c.player;
    var pt = m.point();
    double dx = pt.x() + .5 - p.getX(), dz = pt.z() + .5 - p.getZ();
    int distance = (int) Math.round(Math.sqrt(pt.sq(p.getX(), p.getY(), p.getZ())));
    String dir = Math.hypot(dx, dz) < 1 ? "•" : ARROWS[Logic.bearing(dx, dz, p.getYaw())];
    String range = distance + " м";
    int depth = p.getBlockY() - pt.y();
    String line = pt.xyz() + (depth == 0 ? "" : (depth > 0 ? "   ↓ " : "   ↑ ") + Math.abs(depth));
    int w = 165;
    box(g, 0, y, w, 29, GLASS);
    text(g, dir + "  " + fit(m.label(), w - width(range) - 34), 7, y + 5, accent);
    end(g, range, w - 7, y + 5, PAPER);
    text(g, fit(line, w - 14), 7, y + 17, MUTED);
    return y + 32;
  }

  private static void food(DrawContext g, MinecraftClient c) {
    var p = c.player;
    var hunger = p.getHungerManager();
    var food = p.getMainHandStack().get(DataComponentTypes.FOOD);
    if (food == null) food = p.getOffHandStack().get(DataComponentTypes.FOOD);
    if (food == null) return;
    int value = hunger.getFoodLevel();
    float fill = hunger.getSaturationLevel();
    String meal = "Еда  " + value + " → " + Math.min(20, value + food.nutrition());
    float predicted = Math.min(Math.min(20, value + food.nutrition()), fill + food.saturation());
    String sat =
        "Насыщ.  ≈" + Math.round(fill * 10f) / 10f + " → " + Math.round(predicted * 10f) / 10f;
    int sw = Math.max(width(meal), width(sat)) + 14;
    int x = 0, y = 0;
    box(g, x, y, sw, 32, GLASS);
    text(g, meal, x + 7, y + 5, PAPER);
    text(g, sat, x + 7, y + 17, WARN);
    bar(g, x + 7, y + 27, sw - 14, 2, value / 20f, cfg.accent());
  }

  static void reticle(DrawContext g, int x, int y, MinecraftClient c) {
    int len = cfg.size, gap = cfg.gap + 1;
    int color =
        c != null && c.crosshairTarget instanceof EntityHitResult
            ? RED
            : Config.COLORS[cfg.crossTint];
    if (cfg.cross == 0) return;
    for (int edge = 1; edge >= 0; edge--) {
      int cl = edge == 1 ? 0xcc08101a : color;
      if (cfg.cross == 1 || cfg.cross == 3 || cfg.cross == 4) {
        rect(g, x - gap - len + 1 - edge, y - edge, len + edge * 2, 1 + edge * 2, cl);
        rect(g, x + gap - edge, y - edge, len + edge * 2, 1 + edge * 2, cl);
        if (cfg.cross != 4)
          rect(g, x - edge, y - gap - len + 1 - edge, 1 + edge * 2, len + edge * 2, cl);
        rect(g, x - edge, y + gap - edge, 1 + edge * 2, len + edge * 2, cl);
      }
      if (cfg.cross == 2 || cfg.cross == 3) {
        int r = cfg.cross == 2 ? (len - 2) / 3 : 0;
        rect(g, x - r - edge, y - r - edge, 1 + 2 * (r + edge), 1 + 2 * (r + edge), cl);
      }
    }
    if (c != null && cfg.charge && c.player.getAttackCooldownProgress(0) < 1)
      bar(g, x - 9, y + len + gap + 4, 18, 2, c.player.getAttackCooldownProgress(0), color);
  }
}
