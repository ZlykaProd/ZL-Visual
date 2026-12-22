package ru.zlyka.visuals;

import static ru.zlyka.visuals.Ink.*;
import static ru.zlyka.visuals.LayoutScreen.Part.*;
import static ru.zlyka.visuals.ZL.*;

import java.util.*;

final class Overlay {
  private static final String[] ARROWS = {"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};
  private static final net.minecraft.world.entity.EquipmentSlot[] GEAR = {
    net.minecraft.world.entity.EquipmentSlot.MAINHAND,
    net.minecraft.world.entity.EquipmentSlot.OFFHAND,
    net.minecraft.world.entity.EquipmentSlot.HEAD,
    net.minecraft.world.entity.EquipmentSlot.CHEST,
    net.minecraft.world.entity.EquipmentSlot.LEGS,
    net.minecraft.world.entity.EquipmentSlot.FEET
  };
  private final Map<net.minecraft.resources.Identifier, Integer> own = new LinkedHashMap<>();
  private final Map<UUID, Integer> pearls = new HashMap<>();
  private net.minecraft.world.entity.LivingEntity target;
  private final ExtraHud extraHud = new ExtraHud();
  private final Motion targetBar = new Motion();
  private static final Motion spread = new Motion();
  private final Map<net.minecraft.resources.Identifier, Integer> initial = new HashMap<>();
  private final Map<String, Integer> durations = new HashMap<>();
  private float delayedHp, observedHp;
  private int damageHold;
  private final int[] supplies = new int[4];
  private static final net.minecraft.world.item.Item[] ITEMS = {
    net.minecraft.world.item.Items.TOTEM_OF_UNDYING,
    net.minecraft.world.item.Items.ENDER_PEARL,
    net.minecraft.world.item.Items.GOLDEN_APPLE,
    net.minecraft.world.item.Items.ENCHANTED_GOLDEN_APPLE
  };
  private net.minecraft.world.item.ItemStack[] icons;
  private boolean warned;
  private int weakest = 100;

  private void inventory(net.minecraft.world.entity.player.Player player) {
    weakest = 100;
    for (int i = 2; i < GEAR.length; i++) {
      var item = player.getItemBySlot(GEAR[i]);
      if (item.isDamageableItem())
        weakest =
            Math.min(
                weakest, 100 * (item.getMaxDamage() - item.getDamageValue()) / item.getMaxDamage());
    }
    boolean low = cfg.armorWarning && weakest <= cfg.warnPercent && !ARMOR.tile().hidden;
    if (low && !warned) notice("Броня изношена   •   " + weakest + " %");
    warned = low;
    if (SUPPLIES.tile().hidden) return;
    for (int i = 0; i < ITEMS.length; i++) supplies[i] = player.getInventory().countItem(ITEMS[i]);
  }

  private int lifetime, attack, lastSwing;
  private final ObservedEffects effects = new ObservedEffects();
  private final List<String> details = new ArrayList<>(4);

  private final float[] speeds = new float[100];
  private final int[] fps = new int[60];
  private int frame;
  private int index, notifyTicks;
  private String message = "";
  private static final java.time.format.DateTimeFormatter TIME =
      java.time.format.DateTimeFormatter.ofPattern("HH:mm:ss");

  void notice(String value) {
    message = value;
    notifyTicks = cfg.noticeTime;
  }

  void reset() {
    icons = null;
    extraHud.reset();
    targetBar.reset();
    spread.reset();
    Visuals.reset();
    initial.clear();
    durations.clear();
    Feedback.reset();
    Effects.reset();
    java.util.Arrays.fill(speeds, 0);
    index = notifyTicks = frame = 0;
    Arrays.fill(fps, 0);

    warned = false;
    Arrays.fill(supplies, 0);
    Meter.reset();
    target = null;
    own.clear();
    pearls.clear();
    details.clear();
    effects.clear();
    lifetime = attack = lastSwing = 0;
  }

  void cooldown(net.minecraft.resources.Identifier group, int ticks) {
    if (ticks > 0) {
      own.put(group, ticks);
      initial.put(group, ticks);
    } else own.remove(group);
  }

  void pearl(net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl e) {
    Views.track(e);
    if (e.getOwner() instanceof net.minecraft.world.entity.player.Player player
        && player != net.minecraft.client.Minecraft.getInstance().player
        && net.minecraft.client.Minecraft.getInstance().player != null
        && net.minecraft.client.Minecraft.getInstance().player.hasLineOfSight(player))
      pearls.put(player.getUUID(), 20);
  }

  private static <K> void advance(Map<K, Integer> waits) {
    if (!waits.isEmpty()) {
      waits.replaceAll((id, n) -> n - 1);
      waits.values().removeIf(t -> t <= 0);
    }
  }

  void tick(net.minecraft.client.Minecraft c) {
    var me = c.player;
    speeds[index] = (float) (20 * Math.hypot(me.getX() - me.xo, me.getZ() - me.zo));
    index = (index + 1) % speeds.length;
    if (notifyTicks > 0) notifyTicks--;
    extraHud.tick(c);
    if (!FRAMES.tile().hidden && me.tickCount % 2 == 0) {
      fps[frame] = c.getFps();
      frame = (frame + 1) % fps.length;
    }
    inventory(me);
    initial.keySet().retainAll(own.keySet());
    if (me.getActiveEffects().isEmpty()) durations.clear();
    else {
      durations
          .keySet()
          .removeIf(
              k -> me.getActiveEffects().stream().noneMatch(e -> e.getDescriptionId().equals(k)));
      for (var e : me.getActiveEffects())
        durations.merge(e.getDescriptionId(), e.getDuration(), Math::max);
    }
    advance(own);
    advance(pearls);
    effects.tick();
    if (!cfg.hud || TARGET.tile().hidden) {
      target = null;
      return;
    }
    if (c.hitResult instanceof net.minecraft.world.phys.EntityHitResult hit
        && hit.getEntity() instanceof net.minecraft.world.entity.LivingEntity e
        && e.isAlive()
        && !e.isInvisibleTo(c.player)
        && e != c.player) {
      if (e != target) {
        attack = lastSwing = 0;
        targetBar.reset();
        target = e;
        delayedHp = observedHp = e.getHealth();
        damageHold = 0;
      }
      lifetime = cfg.targetTicks;
    }
    if (target == null) return;
    if (--lifetime <= 0
        || target.isRemoved()
        || !target.isAlive()
        || target.isInvisibleTo(c.player)
        || c.player.distanceToSqr(target) > 24 * 24
        || !c.player.hasLineOfSight(target)) {
      target = null;
      return;
    }
    float now = target.getHealth();
    if (now < observedHp) damageHold = 7;
    observedHp = now;
    if (damageHold > 0) damageHold--;
    else delayedHp = Math.max(now, delayedHp - Math.max(.25f, target.getMaxHealth() * .025f));
    delayedHp = Math.max(now, delayedHp);
    if (attack > 0) attack--;
    if (target instanceof net.minecraft.world.entity.player.Player player) {
      if (player.swinging && (lastSwing == 0 || player.swingTime < lastSwing))
        attack = Math.clamp(Math.round(player.getCurrentItemAttackStrengthDelay()), 1, 200);
      lastSwing = player.swinging ? Math.max(1, player.swingTime) : 0;
      if (cfg.timers && cfg.showEnemyTimers) effects.observe(player);
    }
    details.clear();
    if (!cfg.timers || !cfg.showEnemyTimers) return;
    String timers = "";
    Integer pearl = pearls.get(target.getUUID());
    if (attack > 0) timers = "Удар ≈" + Logic.tenths(attack) + "с";
    if (pearl != null)
      timers += (timers.isEmpty() ? "" : "   ") + "Перл ≈" + Logic.tenths(pearl) + "с";
    if (!timers.isEmpty()) details.add(timers);
    if (target.isUsingItem()) {
      net.minecraft.world.item.ItemStack current = target.getUseItem();
      int left = target.getUseItemRemainingTicks();
      if (left > 0 && left < 1200)
        details.add(
            (current.is(net.minecraft.world.item.Items.GOLDEN_APPLE)
                        || current.is(net.minecraft.world.item.Items.ENCHANTED_GOLDEN_APPLE)
                    ? "! "
                    : "")
                + fit(current.getHoverName().getString(), 95)
                + "  "
                + Logic.tenths(left)
                + "с");
    }
    if (cfg.showEffects) effects.append(target, details);
  }

  void render(
      net.minecraft.client.gui.GuiGraphicsExtractor g, net.minecraft.client.DeltaTracker ticks) {
    var c = net.minecraft.client.Minecraft.getInstance();
    var p = c.player;
    if (c.level == null || p == null || c.gui.hud.isHidden() || c.gui.screen() != null) return;
    paint(g);
  }

  static void title(
      net.minecraft.client.gui.GuiGraphicsExtractor g, int icon, String title, int w, int h) {
    box(g, 0, 0, w, h, GLASS);
    Face.icon(g, icon, 4, 3, 13, cfg.accent());
    text(g, title, 21, 5, PAPER);
    rect(g, 6, 17, w - 12, 1, 0x22ffffff);
    spectrum(g, 6, 17, 17, 1, .04);
  }

  void paint(net.minecraft.client.gui.GuiGraphicsExtractor g) {
    if (icons == null)
      icons =
          Arrays.stream(ITEMS)
              .map(net.minecraft.world.item.ItemStack::new)
              .toArray(net.minecraft.world.item.ItemStack[]::new);
    var c = net.minecraft.client.Minecraft.getInstance();
    var p = c.player;
    if (p == null) return;
    for (var part : LayoutScreen.Part.values()) part.frame();
    if (c.gui.screen() == null) Feedback.draw(g, c);
    extraHud.draw(g, c);
    FRAMES.draw(
        g,
        () -> {
          box(g, 0, 0, 128, 40, GLASS);
          text(g, "FPS", 6, 4, MUTED);
          end(g, Integer.toString(c.getFps()), 122, 4, PAPER);
          int peak = 30;
          for (int n : fps) peak = Math.max(peak, n);
          for (int i = 0; i < fps.length; i++) {
            int h = Math.round(fps[(frame + i) % fps.length] * 18f / peak);
            rect(g, 4 + 2 * i, 35 - h, 2, h + 1, cfg.tone(i / 60.));
          }
        });
    LIGHTS.draw(
        g,
        () -> {
          box(g, 0, 0, 130, 23, GLASS);
          var at = p.blockPosition();
          int sky = c.level.getBrightness(net.minecraft.world.level.LightLayer.SKY, at);
          int block = c.level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, at);
          text(g, "Небо  " + sky, 7, 6, PAPER);
          end(g, "Блоки  " + block, 123, 6, block == 0 ? WARN : cfg.accent());
        });
    boolean editHud = c.gui.screen() != null;
    var hitPoint = c.hitResult;
    boolean aimed =
        hitPoint != null && hitPoint.getType() != net.minecraft.world.phys.HitResult.Type.MISS;
    if (editHud || aimed)
      INSPECT.draw(
          g,
          () -> {
            box(g, 0, 0, 148, 34, GLASS);
            String name = "Дальномер", pos = "Наведите на блок или цель";
            if (aimed) {
              if (hitPoint instanceof net.minecraft.world.phys.BlockHitResult b) {
                var at = b.getBlockPos();
                name = c.level.getBlockState(at).getBlock().getName().getString();
                pos =
                    Views.stream()
                        ? "Координаты скрыты"
                        : at.getX() + "  " + at.getY() + "  " + at.getZ();
              } else {
                name = "Сущность";
                pos = "До точки попадания";
              }
              end(
                  g,
                  Math.round(p.getEyePosition().distanceTo(hitPoint.getLocation()) * 100) / 100f
                      + " м",
                  142,
                  5,
                  cfg.accent());
            }
            text(g, fit(name, 86), 6, 5, PAPER);
            text(g, fit(pos, 136), 6, 18, MUTED);
          });
    if (editHud || p.isUsingItem() && p.getUseItem().is(net.minecraft.world.item.Items.BOW))
      BOW.draw(
          g,
          () -> {
            float power = net.minecraft.world.item.BowItem.getPowerForTime(p.getTicksUsingItem());
            box(g, 0, 0, 100, 25, GLASS);
            text(g, "Лук", 6, 3, PAPER);
            end(g, Math.round(power * 100) + "%", 94, 3, cfg.accent());
            rect(g, 6, 17, 88, 3, 0x40ffffff);
            rect(g, 6, 17, Math.round(88 * power), 3, cfg.accent());
          });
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
          String local = TIME.format(java.time.LocalTime.now());
          int minutes =
              (int) (Math.floorMod(c.level.getOverworldClockTime() + 6000, 24000) * 1440 / 24000);
          center(
              g,
              cfg.clockMode == 0
                  ? local
                  : cfg.clockMode == 1
                      ? local.substring(0, 5)
                      : String.format(Locale.ROOT, "%02d:%02d", minutes / 60, minutes % 60),
              46,
              6,
              PAPER);
        });
    if (notifyTicks > 0 && Feature.NOTICES.on() && c.gui.screen() == null) {
      String s = fit(message, g.guiWidth() / 2);
      int w = width(s) + 37, y = g.guiHeight() - 68;
      float left =
          Math.clamp(
              (notifyTicks - c.getDeltaTracker().getGameTimeDeltaPartialTick(false))
                  / cfg.noticeTime,
              0f,
              1f);
      double progress = Feature.MOTION.on() ? Math.min(1, Math.min(left, 1 - left) * 5) : 1;
      int x = 7 - (int) ((w + 10) * Math.pow(1 - progress, 3));
      box(g, x, y, w, 23, GLASS);
      Face.icon(g, 7, x + 5, y + 3, 16, cfg.accent());
      text(g, s, x + 26, y + 6, PAPER);
      spectrum(g, x + 8, y + 19, Math.round((w - 16) * left), 1, .05);
    }
    BRAND.draw(
        g,
        () -> {
          var entry = c.getConnection().getPlayerInfo(p.getUUID());
          String ping =
              c.isLocalServer() ? "SOLO" : entry == null ? "—" : entry.getLatency() + " ms";
          int a = cfg.accent();
          box(g, 0, 0, 84, 21, GLASS);
          Lobby.mark(g, 6, 1, 19);
          rect(g, 32, 5, 1, 11, 0x33ffffff);
          Face.print(g, "Visuals", 38, 4, 11, true, PAPER);
          int w = (cfg.meter ? 49 : 0) + (cfg.showPing ? 51 : 0) + (cfg.showTps ? 51 : 0);
          if (w == 0) return;
          box(g, 88, 0, w, 21, GLASS);
          int x = 88;
          if (cfg.meter) {
            center(g, fit(c.getFps() + " FPS", 44), 112, 7, PAPER);
            x += 49;
          }
          if (cfg.showPing) {
            if (x > 88) rect(g, x, 6, 1, 9, 0x44ffffff);
            for (int j = 0; j < 3; j++)
              rect(
                  g,
                  x + 5 + j * 3,
                  12 - j * 2,
                  2,
                  3 + j * 2,
                  entry != null && entry.getLatency() > 140 ? RED : cfg.tone(.15));
            center(g, fit(ping, 34), x + 32, 7, PAPER);
            x += 51;
          }
          if (cfg.showTps) {
            if (x > 88) rect(g, x, 6, 1, 9, 0x44ffffff);
            center(g, fit(Meter.tps() + " TPS", 44), x + 25, 7, cfg.tone(.23));
          }
        });
    if (cfg.hud && target != null && target.isAlive()) TARGET.draw(g, () -> target(g, c));
    if (!Views.stream())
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
    if (cfg.timers && cfg.showOwnCooldown && (!cfg.cleanHud || !own.isEmpty()))
      COOLDOWNS.draw(
          g,
          () -> {
            title(g, 15, "Перезарядки", 132, Math.min(3, own.size()) * 16 + 21);
            int y = 20;
            for (var entry : own.entrySet()) {
              if (y >= 68) break;
              String name =
                  net.minecraft.core.registries.BuiltInRegistries.ITEM
                      .getOptional(entry.getKey())
                      .map(i -> i.getDefaultInstance().getHoverName().getString())
                      .orElse(entry.getKey().getPath());

              text(g, fit(name, 79), 6, y + 4, PAPER);
              end(
                  g,
                  Logic.tenths(Meter.duration(entry.getValue())) + "с",
                  126,
                  y + 4,
                  cfg.accent());
              int max = Math.max(entry.getValue(), initial.getOrDefault(entry.getKey(), 1));
              spectrum(g, 6, y + 14, Math.round(120 * entry.getValue() / (float) max), 1, y * .005);
              y += 16;
            }
          });
    if (!Views.stream())
      POSITION.draw(
          g,
          () -> {
            String xyz = p.getBlockX() + ", " + p.getBlockY() + ", " + p.getBlockZ();
            box(g, 0, 0, cfg.showBps ? 177 : 115, 20, GLASS);
            Face.icon(g, 5, 3, 3, 14, cfg.accent());
            text(g, fit(xyz, 89), 19, 6, PAPER);
            if (!cfg.showBps) return;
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
              var stack = p.getInventory().getItem(9 + i);
              int x = 5 + i % 9 * 19, y = 20 + i / 9 * 19;
              box(g, x, y, 17, 17, 0x24ffffff);
              if (!stack.isEmpty()) {
                g.item(stack, x, y);
                g.itemDecorations(font(), stack, x, y);
              }
            }
          });
    if (!p.isSpectator()) {
      SUPPLIES.draw(
          g,
          () -> {
            int count = 0;
            for (int n : supplies) if (!cfg.hideZero || n > 0) count++;
            if (count == 0) return;
            box(g, 0, 0, count * 36 + 4, 24, GLASS);
            int slot = 0;
            for (int i = 0; i < 4; i++) {
              if (cfg.hideZero && supplies[i] == 0) continue;
              int x = 3 + slot++ * 36;
              if (slot > 1) rect(g, x - 1, 5, 1, 14, 0x35ffffff);
              g.item(icons[i], x, 4);
              center(
                  g,
                  fit("" + supplies[i], 18),
                  x + 25,
                  8,
                  supplies[i] == 0 ? SUB : cfg.tone(.08 * i));
            }
          });
      ARMOR.draw(
          g,
          () -> {
            title(g, 2, "Броня", 105, 46);
            if (weakest < 100) end(g, weakest + " %", 99, 5, warned ? RED : PAPER);
            g.pose().pushMatrix();
            g.pose().translate(0, 16);
            for (int i = 0; i < 4; i++) {
              var item = p.getItemBySlot(GEAR[2 + i]);
              int x = 4 + i * 24;
              box(g, x, 3, 21, 19, 0xff26262e);
              if (!item.isEmpty()) g.item(item, x + 2, 4);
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
                  item.isDamageableItem()
                      ? 1 - item.getDamageValue() / (float) item.getMaxDamage()
                      : item.isEmpty() ? 0 : 1;
              bar(
                  g,
                  x,
                  24,
                  21,
                  2,
                  remain,
                  remain * 100 <= cfg.warnPercent ? RED : cfg.tone(i * .04));
            }
            g.pose().popMatrix();
          });
      if (cfg.food && !p.getAbilities().instabuild) MEAL.draw(g, () -> food(g, c));
    }
    MODES.draw(g, () -> extraHud.modes(g));
    if (!cfg.cleanHud || !p.getActiveEffects().isEmpty())
      POTIONS.draw(
          g,
          () -> {
            title(g, 7, "Эффекты", 130, 21 + 15 * Math.min(4, p.getActiveEffects().size()));
            int i = 0;
            for (var e : p.getActiveEffects()) {
              if (i >= 4) break;
              int y = 21 + i++ * 15;
              int total = durations.getOrDefault(e.getDescriptionId(), 1);
              if (!e.isInfiniteDuration() && total > 0) {
                int len = Math.round(105 * e.getDuration() / (float) total);
                rect(g, 19, y + 13, 105, 1, 0x30ffffff);
                if (e.getDuration() < 100) rect(g, 19, y + 13, len, 1, RED);
                else spectrum(g, 19, y + 13, len, 1, i * .07);
              }
              g.blitSprite(
                  net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED,
                  net.minecraft.client.gui.Hud.getMobEffectSprite(e.getEffect()),
                  4,
                  y,
                  12,
                  12);
              text(
                  g,
                  fit(
                      e.getEffect().value().getDisplayName().getString()
                          + (e.getAmplifier() > 0 ? " " + (e.getAmplifier() + 1) : ""),
                      73),
                  19,
                  y + 2,
                  PAPER);
              end(
                  g,
                  Logic.duration(e.isInfiniteDuration() ? -1 : e.getDuration()),
                  125,
                  y + 2,
                  cfg.accent());
            }
          });
    KEYS.draw(
        g,
        () -> {
          var o = c.options;
          var movement =
              new net.minecraft.client.KeyMapping[] {o.keyUp, o.keyLeft, o.keyDown, o.keyRight};
          for (int i = 0; i < 4; i++) {
            var key = movement[i];
            int x = i == 0 ? 26 : (i - 1) * 26, y = i == 0 ? 0 : 18;
            boolean down = key.isDown();
            extraHud.key(g, i, x, y, 24, 16, down);
            center(
                g,
                fit(key.getTranslatedKeyMessage().getString().toUpperCase(Locale.ROOT), 21),
                x + 12,
                y + 4,
                down ? 0xff0a1723 : PAPER);
          }
          for (int i = 0; i < 2; i++) {
            int x = i * 39;
            extraHud.key(g, 4 + i, x, 36, 37, 24, (i == 0 ? o.keyAttack : o.keyUse).isDown());
            center(g, i == 0 ? "ЛКМ" : "ПКМ", x + 18, cfg.showCps ? 39 : 44, PAPER);
            if (cfg.showCps) center(g, Meter.clicks(i) + " CPS", x + 18, 49, cfg.tone(i * .11));
          }
          extraHud.key(g, 6, 0, 62, 76, 15, o.keyJump.isDown());
          center(
              g,
              fit(o.keyJump.getTranslatedKeyMessage().getString(), 71),
              38,
              65,
              o.keyJump.isDown() ? 0xff101928 : PAPER);
          for (int i = 0; i < 2; i++) {
            var key = i == 0 ? o.keySprint : o.keyShift;
            extraHud.key(g, 7 + i, i * 39, 79, 37, 16, key.isDown());
            center(
                g,
                fit(
                    key.getTranslatedKeyMessage()
                        .getString()
                        .replace("Left ", "")
                        .replace("Right ", "")
                        .replace("Control", "Ctrl")
                        .replace("Левый ", "")
                        .replace("Правый ", ""),
                    34),
                i * 39 + 18,
                83,
                key.isDown() ? 0xff101928 : PAPER);
          }
        });
    if (Feature.SHIELD.on()
        && (p.getOffhandItem().is(net.minecraft.world.item.Items.SHIELD)
            || p.getMainHandItem().is(net.minecraft.world.item.Items.SHIELD))) {
      var shield =
          p.getOffhandItem().is(net.minecraft.world.item.Items.SHIELD)
              ? p.getOffhandItem()
              : p.getMainHandItem();
      float wait = p.getCooldowns().getCooldownPercent(shield, 0);
      int x = g.guiWidth() / 2 + 15, y = g.guiHeight() / 2;
      Face.icon(g, 2, x, y - 6, 13, wait > 0 ? RED : cfg.accent());
      bar(g, x, y + 8, 14, 2, 1 - wait, wait > 0 ? RED : cfg.accent());
    }
    if (cfg.noFire && p.isOnFire()) {
      int x = g.guiWidth() / 2, y = g.guiHeight() / 2;
      box(g, x - 25, y + cfg.fireY, 50, 16, GLASS);
      center(g, "Горение", x, y + cfg.fireY + 4, WARN);
    }
  }

  int targetHeight() {
    return (gearVisible() ? 70 : 47) + Math.min(details.size(), 4) * 11;
  }

  private boolean gearVisible() {
    if (!cfg.showLoadout) return false;
    if (!cfg.cleanHud || target == null) return true;
    for (var slot : GEAR) if (!target.getItemBySlot(slot).isEmpty()) return true;
    return false;
  }

  private void piece(net.minecraft.client.gui.GuiGraphicsExtractor g, int index, int x, int y) {
    var t = cfg.pieces[index];
    var m = g.pose();
    m.pushMatrix();
    m.translate(x + t.x, y + t.y);
    // Mob portrait submissions bypass the GUI rotation matrix.
    if (index != 0
        || target instanceof net.minecraft.client.player.AbstractClientPlayer
        || !cfg.mobPortrait) m.rotate((float) Math.toRadians(t.angle));
    m.scale(t.scale * .01f);
    m.translate(-x, -y);
  }

  private void target(
      net.minecraft.client.gui.GuiGraphicsExtractor g, net.minecraft.client.Minecraft c) {
    int w = 170, h = targetHeight(), lines = Math.min(details.size(), 4);
    int a = cfg.accent();
    var mat = g.pose();
    mat.pushMatrix();
    if (Feature.MOTION.on() && c.gui.screen() == null) {
      float t = Math.min(1, lifetime / 6f);
      mat.translate(0, Math.round((1 - t) * (1 - t) * 10));
    }
    box(g, 0, 0, w, h, GLASS);
    String name = Views.stream() || !cfg.showTargetName ? "Цель" : target.getName().getString();
    float hurt =
        Feature.MOTION.on()
            ? Math.clamp(
                (target.hurtTime - c.getDeltaTracker().getGameTimeDeltaPartialTick(false)) / 10f,
                0f,
                1f)
            : 0;
    int border = GlowMesh.blend(a, RED, hurt);
    int inset = Math.round(hurt * 2);
    piece(g, 0, 23, 23);
    Face.round(
        g, 5 + inset, 5 + inset, 36 - 2 * inset, 36 - 2 * inset, 8, GlowMesh.alpha(border, .38));
    if (target instanceof net.minecraft.client.player.AbstractClientPlayer player)
      net.minecraft.client.gui.components.PlayerFaceExtractor.extractRenderState(
          g, player.getSkin(), 8 + inset, 8 + inset, 30 - 2 * inset);
    else if (cfg.mobPortrait) {
      int size =
          Math.clamp(
              Math.round(29 / Math.max(.5f, Math.max(target.getBbHeight(), target.getBbWidth()))),
              2,
              46);
      float look = Feature.MOTION.on() ? 9 * (float) Math.sin(System.nanoTime() / 1.3e9) : 0;
      // Special entity submissions use window coordinates and ignore the GUI pose.
      var tl = mat.transformPosition(6, 6, new org.joml.Vector2f());
      var br = mat.transformPosition(40, 40, new org.joml.Vector2f());
      int left = Math.round(tl.x), top = Math.round(tl.y);
      int side = Math.max(2, Math.round(br.x - tl.x));
      net.minecraft.client.gui.screens.inventory.InventoryScreen
          .extractEntityInInventoryFollowsMouse(
              g,
              left,
              top,
              left + side,
              top + side,
              Math.max(1, Math.round(size * side / 34f)),
              0,
              left + side * .5f + look,
              top + side * .5f - 4,
              target);
    } else {
      String initial = name.isBlank() ? "•" : name.substring(0, name.offsetByCodePoints(0, 1));
      Face.print(g, initial, 23 - Face.measure(initial, 20, true) * .5f, 10, 20, true, border);
    }
    mat.popMatrix();
    piece(g, 1, 105, 10);
    String range = Logic.tenths(Math.round(c.player.distanceTo(target) * 20)) + " м";
    if (cfg.showTargetPing && target instanceof net.minecraft.client.player.AbstractClientPlayer) {
      var info = c.getConnection().getPlayerInfo(target.getUUID());
      if (info != null) range = info.getLatency() + " ms · " + range;
    }
    Face.print(g, Face.clip(name, 112 - width(range), 11, true), 47, 4, 11, true, PAPER);
    end(g, range, w - 7, 7, MUTED);
    mat.popMatrix();
    piece(g, 2, 105, 25);
    float hp = target.getHealth(),
        max = Math.max(1, target.getMaxHealth()),
        extra = target.getAbsorptionAmount();
    String health =
        (int) Math.ceil(hp)
            + " / "
            + (int) Math.ceil(max)
            + (extra > 0 ? " +" + (int) Math.ceil(extra) : "")
            + " HP";
    text(g, fit(health, 79), 47, 21, hp < max * .3 ? RED : a);
    Face.icon(g, 2, 134, 19, 12, MUTED);
    end(g, "" + target.getArmorValue(), 163, 21, PAPER);
    mat.popMatrix();
    piece(g, 3, 105, 36);
    int span = 116;
    float shown = targetBar.follow(Math.clamp(hp / max, 0f, 1f), 18);
    Face.round(g, 47, 33, span, 5, 2, 0x55a5b1ce);
    if (cfg.damageTrail)
      Face.round(
          g, 47, 33, Math.round(span * Math.clamp(delayedHp / max, 0f, 1f)), 5, 2, 0xbbe89da7);
    int fill = Math.round(span * shown);
    if (cfg.barMode == 1) rect(g, 47, 33, fill, 5, GlowMesh.blend(RED, 0xff54f294, shown));
    else if (cfg.barMode == 2 || hp < max * .3f) rect(g, 47, 33, fill, 5, RED);
    else spectrum(g, 47, 33, fill, 5, 0);
    if (fill > 1) rect(g, 46 + fill, 33, 1, 5, 0xabffffff);
    if (extra > 0) rect(g, 47, 39, Math.round(span * Math.min(1, extra / max)), 1, WARN);
    mat.popMatrix();
    piece(g, 4, 85, 55);
    if (gearVisible()) {
      int i = 0;
      for (var slot : GEAR) {
        int xx = 6 + 27 * i++;
        box(g, xx, 46, 23, 19, 0x20ffffff);
        net.minecraft.world.item.ItemStack item = target.getItemBySlot(slot);
        if (!item.isEmpty()) {
          g.item(item, xx + 3, 47);
          if (cfg.targetDurability && item.isDamageableItem())
            bar(
                g,
                xx + 2,
                63,
                19,
                2,
                1 - item.getDamageValue() / (float) item.getMaxDamage(),
                cfg.accent());
        } else rect(g, xx + 9, 55, 5, 1, 0x657184a0);
      }
    }
    mat.popMatrix();
    piece(g, 5, 85, h - lines * 5);
    for (int j = 0; j < lines; j++)
      text(
          g,
          fit(details.get(j), w - 14),
          7,
          h - (lines - j) * 11,
          details.get(j).startsWith("!") ? WARN : MUTED);
    mat.popMatrix();
    mat.popMatrix();
  }

  private static int waypoint(
      net.minecraft.client.gui.GuiGraphicsExtractor g,
      net.minecraft.client.Minecraft c,
      Mark m,
      int y,
      int accent) {
    var p = c.player;
    var pt = m.point();
    double dx = pt.x() + .5 - p.getX(), dz = pt.z() + .5 - p.getZ();
    int distance = (int) Math.round(Math.sqrt(pt.sq(p.getX(), p.getY(), p.getZ())));
    String dir = Math.hypot(dx, dz) < 1 ? "•" : ARROWS[Logic.bearing(dx, dz, p.getYRot())];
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

  private static void food(
      net.minecraft.client.gui.GuiGraphicsExtractor g, net.minecraft.client.Minecraft c) {
    var p = c.player;
    var hunger = p.getFoodData();
    var food = p.getMainHandItem().get(net.minecraft.core.component.DataComponents.FOOD);
    if (food == null)
      food = p.getOffhandItem().get(net.minecraft.core.component.DataComponents.FOOD);
    if (food == null) return;
    int value = hunger.getFoodLevel();
    float fill = hunger.getSaturationLevel();
    String meal = "Еда  " + value + " → " + Math.min(20, value + food.nutrition());
    float predicted = Math.min(Math.min(20, value + food.nutrition()), fill + food.saturation());
    String sat =
        "Насыщ.  ≈" + Math.round(fill * 10f) / 10f + " → " + Math.round(predicted * 10f) / 10f;
    if (!cfg.showSaturation) {
      box(g, 0, 0, width(meal) + 14, 18, GLASS);
      text(g, meal, 7, 5, PAPER);
      return;
    }
    int sw = Math.max(width(meal), width(sat)) + 14;
    int x = 0, y = 0;
    box(g, x, y, sw, 32, GLASS);
    text(g, meal, x + 7, y + 5, PAPER);
    text(g, sat, x + 7, y + 17, WARN);
    bar(g, x + 7, y + 27, sw - 14, 2, value / 20f, cfg.accent());
  }

  static void reticle(
      net.minecraft.client.gui.GuiGraphicsExtractor g,
      int x,
      int y,
      net.minecraft.client.Minecraft c) {
    int len = cfg.size, gap = cfg.gap + 1;
    if (c != null && Feature.DYNAMIC.on()) {
      var p = c.player;
      double speed = Math.hypot(p.getX() - p.xo, p.getZ() - p.zo);
      gap +=
          Math.round(
              spread.follow(
                  (float) (cfg.spread * Math.min(1, speed * 2 + 1 - p.getAttackStrengthScale(0))),
                  16));
    }
    int color =
        c != null && c.hitResult instanceof net.minecraft.world.phys.EntityHitResult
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
    if (c != null && cfg.charge && c.player.getAttackStrengthScale(0) < 1)
      bar(g, x - 9, y + len + gap + 4, 18, 2, c.player.getAttackStrengthScale(0), color);
  }
}
