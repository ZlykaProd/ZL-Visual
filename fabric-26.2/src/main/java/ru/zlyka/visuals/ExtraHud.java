package ru.zlyka.visuals;

import static ru.zlyka.visuals.Ink.*;
import static ru.zlyka.visuals.LayoutScreen.Part.*;
import static ru.zlyka.visuals.ZL.*;

import java.util.*;

final class ExtraHud {
  private net.minecraft.world.entity.item.PrimedTnt tnt;
  private long ticks;
  private double travel;
  private final List<net.minecraft.client.player.AbstractClientPlayer> players = new ArrayList<>(3);
  private final Motion[] pressed = Motion.bank(9);
  private final Map<String, Motion> switches = new HashMap<>();
  private final List<Mode> active = new ArrayList<>();

  private record Mode(String key, String label, boolean enabled) {}

  void reset() {
    tnt = null;
    ticks = 0;
    travel = 0;
    players.clear();
    switches.clear();
    active.clear();
    for (var key : pressed) key.reset();
  }

  void tick(net.minecraft.client.Minecraft c) {
    var p = c.player;
    ticks++;
    double delta = Math.hypot(p.getX() - p.xo, p.getZ() - p.zo);
    if (delta < 8) travel += delta;
    if (ticks % 5 == 1) {
      if (!TNT.tile().hidden)
        tnt =
            c
                .level
                .getEntitiesOfClass(
                    net.minecraft.world.entity.item.PrimedTnt.class,
                    p.getBoundingBox().inflate(cfg.tntRange),
                    e -> p.hasLineOfSight(e) && p.distanceTo(e) <= cfg.tntRange)
                .stream()
                .min(Comparator.comparingDouble(e -> p.distanceToSqr(e)))
                .orElse(null);
      players.clear();
      if (!NEAR.tile().hidden) {
        c.level.players().stream()
            .filter(
                o ->
                    o != p
                        && o.isAlive()
                        && !o.isSpectator()
                        && !o.isInvisibleTo(p)
                        && p.distanceToSqr(o) <= cfg.nearRange * cfg.nearRange
                        && p.hasLineOfSight(o))
            .sorted(Comparator.comparingDouble(o -> p.distanceToSqr(o)))
            .limit(3)
            .forEach(players::add);
      }
    }
    active.clear();
    active.add(new Mode("sprint", "Автоспринт", cfg.sprint));
    active.add(new Mode("shift", "Авто-шифт", cfg.shift));
    active.add(new Mode("eat", "Авто-еда", cfg.eat));
    active.add(new Mode("potion", "Авто-зелье", cfg.potion));
    active.add(new Mode("fish", "Рыбалка", cfg.fish));
    active.add(new Mode("scan", "Сканер", cfg.scan));
    active.add(new Mode("fps", "Авто FPS", cfg.original != null));
    active.add(new Mode("halo", "Нимб", cfg.halo));
    active.add(new Mode("trail", "След", cfg.trail));
    active.add(new Mode("rings", "Круг прыжка", cfg.rings));
    active.add(new Mode("ambient", "Атмосфера", cfg.ambient));
    for (var f : Feature.values())
      if (f.section == 7
          || f == Feature.OUTLINE
          || f == Feature.FOCUS
          || !keys.get(f.key()).isUnbound()) active.add(new Mode(f.key(), f.title, f.on()));
  }

  void key(
      net.minecraft.client.gui.GuiGraphicsExtractor g,
      int i,
      int x,
      int y,
      int w,
      int h,
      boolean down) {
    float t = pressed[i].follow(down ? 1 : 0, down ? 38 : 14);
    box(g, x, y, w, h, GLASS);
    if (t > .01f) {
      int a = cfg.tone(i * .047);
      Face.round(g, x, y, w, h, 5, GlowMesh.alpha(a, t * .78));
      int size = Math.round((w - 8) * t);
      rect(g, x + (w - size) / 2, y + h - 2, size, 1, GlowMesh.alpha(PAPER, t));
    }
  }

  private static String binding(Mode m) {
    var key = keys.get(m.key);
    return key.isUnbound() ? "" : key.getTranslatedKeyMessage().getString();
  }

  void modes(net.minecraft.client.gui.GuiGraphicsExtractor g) {
    float row = 0;
    for (var m : active) {
      float a = switches.computeIfAbsent(m.key, k -> new Motion()).follow(m.enabled ? 1 : 0, 17);
      if (a < .025 || row >= 10.8) continue;
      int y = Math.round(row * 15), color = cfg.tone(row * .061);
      String key = binding(m);
      String line = fit(m.label + (key.isEmpty() ? "" : "   " + key), 94);
      int w = width(line) + 16;
      var mat = g.pose();
      mat.pushMatrix();
      mat.translate(111 - w * a, y);
      mat.scale(a, a);
      box(g, 0, 0, w, 14, GLASS);
      Face.round(g, w - 5, 3, 2, 8, 1, color);
      end(g, line, w - 9, 3, GlowMesh.blend(PAPER, color, .68));
      mat.popMatrix();
      row += a;
    }
  }

  void draw(net.minecraft.client.gui.GuiGraphicsExtractor g, net.minecraft.client.Minecraft c) {
    var p = c.player;
    if (!MEDIA.tile().hidden) {
      String track = c.getMusicManager().getCurrentMusicTranslationKey();
      if (track != null || !cfg.cleanHud)
        MEDIA.draw(
            g,
            () -> {
              box(g, 0, 0, 148, 24, GLASS);
              for (int i = 0; i < 5; i++) {
                int size =
                    track == null
                        ? 2
                        : 4 + (int) (9 * (.5 + .5 * Math.sin(i * 1.5 + System.nanoTime() * 1e-8)));
                rect(g, 6 + i * 3, 12 - size / 2, 2, size, cfg.tone(i * .07));
              }
              text(
                  g,
                  track == null
                      ? "Тишина"
                      : fit(
                          net.minecraft.network.chat.Component.translatable(track).getString(),
                          119),
                  24,
                  8,
                  PAPER);
            });
    }
    if (tnt != null && !tnt.isRemoved() && p.hasLineOfSight(tnt))
      TNT.draw(
          g,
          () -> {
            box(g, 0, 0, 108, 23, GLASS);
            text(g, "TNT", 6, 6, RED);
            end(
                g,
                Logic.tenths(Meter.duration(tnt.getFuse()))
                    + " с · "
                    + Math.round(p.distanceTo(tnt))
                    + " м",
                102,
                6,
                PAPER);
            bar(g, 6, 18, 96, 2, tnt.getFuse() / 80f, RED);
          });
    COMPASS.draw(
        g,
        () -> {
          box(g, 0, 0, 176, 23, GLASS);
          double yaw = p.getYRot() + 180.;
          int middle = (int) Math.round(yaw / 15.);
          String[] dirs = {"С", "СВ", "В", "ЮВ", "Ю", "ЮЗ", "З", "СЗ"};
          for (int i = middle - 6; i <= middle + 6; i++) {
            int x = 88 + (int) Math.round((i * 15. - yaw) * .84);
            if (x < 8 || x > 168) continue;
            if (i % 3 == 0)
              center(
                  g,
                  dirs[Math.floorMod(i / 3, 8)],
                  x,
                  4,
                  Math.abs(x - 88) < 14 ? cfg.accent() : PAPER);
            else rect(g, x, 7, 1, 5, 0x88afbdd4);
          }
          Face.round(g, 73, 14, 30, 8, 4, 0x80101521);
          var angle = Logic.heading(p.getYRot()) + "°";
          Face.print(g, angle, 88 - Face.measure(angle, 8, true) / 2, 13, 8, true, cfg.accent());
          rect(g, 86, 1, 5, 2, cfg.accent());
        });
    SESSION.draw(
        g,
        () -> {
          box(g, 0, 0, 144, 38, GLASS);
          Face.icon(g, 15, 4, 3, 14, cfg.accent());
          text(g, "Сессия", 21, 6, PAPER);
          end(g, Logic.elapsed(ticks / 20), 137, 6, cfg.accent());
          text(g, "Путь", 7, 21, MUTED);
          end(g, Math.round(travel) + " м", 137, 21, PAPER);
          spectrum(g, 7, 33, (int) (130 * (ticks % 1200) / 1200), 1, .21);
        });
    if (!Views.stream() && (!players.isEmpty() || !cfg.cleanHud))
      NEAR.draw(
          g,
          () -> {
            Overlay.title(g, 14, "Рядом", 130, 21 + 15 * players.size());
            int i = 0;
            for (var other : players) {
              if (!other.isAlive()
                  || other.isRemoved()
                  || other.isInvisibleTo(p)
                  || !p.hasLineOfSight(other)) continue;
              int y = 21 + i++ * 15;
              net.minecraft.client.gui.components.PlayerFaceExtractor.extractRenderState(
                  g, other.getSkin(), 5, y, 11);
              text(g, fit(other.getName().getString(), 74), 20, y + 2, PAPER);
              int dir =
                  Logic.bearing(other.getX() - p.getX(), other.getZ() - p.getZ(), p.getYRot());
              end(
                  g,
                  "↑↗→↘↓↙←↖".charAt(dir) + " " + Math.round(p.distanceTo(other)) + " м",
                  124,
                  y + 2,
                  cfg.accent());
            }
          });
    var stack = p.getMainHandItem();
    if (!stack.isEmpty())
      HELD.draw(
          g,
          () -> {
            box(g, 0, 0, 144, 29, GLASS);
            g.item(stack, 4, 6);
            text(g, fit(stack.getHoverName().getString(), 115), 23, 4, PAPER);
            if (stack.isDamageableItem()) {
              int left = stack.getMaxDamage() - stack.getDamageValue();
              bar(g, 24, 19, 58, 3, left / (float) stack.getMaxDamage(), cfg.accent());
              end(g, fit(left + "/" + stack.getMaxDamage(), 52), 138, 16, MUTED);
            } else text(g, "В руке   × " + stack.getCount(), 23, 16, cfg.accent());
          });
    var dim = c.level.dimension();
    if (!Views.stream()
        && (dim == net.minecraft.world.level.Level.OVERWORLD
            || dim == net.minecraft.world.level.Level.NETHER))
      PORTAL.draw(
          g,
          () -> {
            boolean nether = dim == net.minecraft.world.level.Level.NETHER;
            box(g, 0, 0, 134, 20, GLASS);
            text(g, nether ? "Мир" : "Ад", 6, 6, cfg.accent());
            end(
                g,
                fit(
                    Logic.portalCoord(p.getBlockX(), nether)
                        + "  /  "
                        + Logic.portalCoord(p.getBlockZ(), nether),
                    98),
                128,
                6,
                PAPER);
          });
    if (!BINDS.tile().hidden) {
      var list = active.stream().filter(m -> m.enabled && !binding(m).isEmpty()).limit(4).toList();
      if (!list.isEmpty() || !cfg.cleanHud)
        BINDS.draw(
            g,
            () -> {
              Overlay.title(g, 10, "Бинды", 125, 21 + 14 * list.size());
              int i = 0;
              for (var mode : list) {
                int y = 22 + 14 * i++;
                text(g, fit(mode.label, 80), 6, y, PAPER);
                end(g, fit(binding(mode), 31), 118, y, cfg.accent());
              }
            });
    }
  }
}
