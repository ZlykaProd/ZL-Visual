package ru.zlyka.visuals;

import static ru.zlyka.visuals.Ink.*;
import static ru.zlyka.visuals.ZL.*;

import java.util.*;
import net.fabricmc.fabric.api.client.screen.v1.*;
import ru.zlyka.visuals.LayoutScreen.Part;

/** One gesture belongs to the chat instance, including an optional group of attached tiles. */
final class ChatLayout {
  private final net.minecraft.client.gui.screens.Screen screen;
  private final Map<Part, int[]> origin = new EnumMap<>(Part.class);
  private double startX, startY;
  private Part attached;
  private boolean separate;

  ChatLayout(net.minecraft.client.gui.screens.Screen s) {
    screen = s;
  }

  static void register() {
    ScreenEvents.AFTER_INIT.register(
        (c, s, w, h) -> {
          if (!(s instanceof net.minecraft.client.gui.screens.ChatScreen)) return;
          var d = new ChatLayout(s);
          ScreenMouseEvents.allowMouseClick(s).register((a, click) -> !d.start(click));
          ScreenMouseEvents.allowMouseDrag(s).register((a, click, x, y) -> !d.drag(click));
          ScreenMouseEvents.allowMouseRelease(s).register((a, click) -> !d.release());
          ScreenMouseEvents.allowMouseScroll(s)
              .register(
                  (a, x, y, dx, dy) -> {
                    var p = d.hit(x, y);
                    if (p == null || !c.hasControlDown()) return true;
                    p.tile().scale = Math.clamp(p.tile().scale + (dy > 0 ? 5 : -5), 60, 150);
                    cfg.save();
                    return false;
                  });
          ScreenEvents.afterExtract(s).register((a, g, x, y, dt) -> d.draw(g, x, y));
          ScreenEvents.remove(s).register(a -> d.release());
        });
  }

  Part hit(double x, double y) {
    int w = screen.width, h = screen.height;
    if (y >= h - 16) return null;
    Part result = null;
    for (var p : Part.values())
      if (p.enabled()
          && x >= p.px(w, h)
          && x < p.px(w, h) + p.wide(w, h)
          && y >= p.py(w, h)
          && y < p.py(w, h) + p.high(w, h)) result = p;
    return result;
  }

  boolean start(net.minecraft.client.input.MouseButtonEvent click) {
    var p = hit(click.x(), click.y());
    if (p == null || click.button() != 0) return false;
    separate = (click.modifiers() & 1) != 0;
    if (separate) p.tile().group = "";
    startX = click.x();
    startY = click.y();
    attached = null;
    origin.clear();
    int w = screen.width, h = screen.height;
    for (var q : Part.values())
      if (p == q || (!p.tile().group.isEmpty() && p.tile().group.equals(q.tile().group)))
        origin.put(q, new int[] {q.px(w, h), q.py(w, h)});
    return true;
  }

  boolean drag(net.minecraft.client.input.MouseButtonEvent click) {
    if (origin.isEmpty()) return false;
    int w = screen.width,
        h = screen.height,
        dx = (int) Math.round(click.x() - startX),
        dy = (int) Math.round(click.y() - startY);
    int best = Integer.MAX_VALUE, sx = 0, sy = 0;
    attached = null;
    if (cfg.snap && !separate && (dx != 0 || dy != 0))
      for (var entry : origin.entrySet()) {
        Part p = entry.getKey();
        int x = entry.getValue()[0] + dx,
            y = entry.getValue()[1] + dy,
            r = x + p.wide(w, h),
            b = y + p.high(w, h);
        for (Part q : Part.values()) {
          if (!q.enabled() || origin.containsKey(q)) continue;
          int X = q.px(w, h), Y = q.py(w, h), R = X + q.wide(w, h), B = Y + q.high(w, h);
          int ax = near(X - x, R - r), ay = near(Y - y, B - b);
          int ex = near(X - r - 2, R - x + 2), ey = near(Y - b - 2, B - y + 2);
          // Prefer the aligned neighbour when two edges have the same distance.
          int horizontal = Math.abs(ex) * 1024 + Math.min(1023, Math.abs(ay));
          int vertical = Math.abs(ey) * 1024 + Math.min(1023, Math.abs(ax));
          if (Math.min(b, B) - Math.max(y, Y) > 4
              && Math.abs(ex) <= cfg.magnetic
              && horizontal < best) {
            sx = ex;
            sy = Math.abs(ay) <= cfg.magnetic ? ay : 0;
            best = horizontal;
            attached = q;
          }
          if (Math.min(r, R) - Math.max(x, X) > 4
              && Math.abs(ey) <= cfg.magnetic
              && vertical < best) {
            sy = ey;
            sx = Math.abs(ax) <= cfg.magnetic ? ax : 0;
            best = vertical;
            attached = q;
          }
        }
      }
    int ax = dx + sx, ay = dy + sy;
    for (var e : origin.entrySet()) {
      int[] at = e.getValue();
      Part p = e.getKey();
      ax = Math.clamp(ax, -at[0], Math.max(-at[0], w - p.wide(w, h) - at[0]));
      ay = Math.clamp(ay, -at[1], Math.max(-at[1], h - p.high(w, h) - at[1]));
    }
    if (ax != dx + sx || ay != dy + sy) attached = null;
    for (var e : origin.entrySet()) {
      var p = e.getKey();
      p.tile().x = (e.getValue()[0] + ax) / (double) Math.max(1, w - p.wide(w, h));
      p.tile().y = (e.getValue()[1] + ay) / (double) Math.max(1, h - p.high(w, h));
    }
    return true;
  }

  private static int near(int a, int b) {
    return Math.abs(a) < Math.abs(b) ? a : b;
  }

  boolean release() {
    if (origin.isEmpty()) return false;
    if (attached != null) {
      if (attached.tile().group.isEmpty()) attached.tile().group = UUID.randomUUID().toString();
      for (var p : origin.keySet()) p.tile().group = attached.tile().group;
    }
    origin.clear();
    attached = null;
    cfg.save();
    return true;
  }

  private void draw(net.minecraft.client.gui.GuiGraphicsExtractor g, int mx, int my) {
    int w = screen.width, h = screen.height;
    var hover = hit(mx, my);
    hud.paint(g);
    for (var p : Part.values()) {
      if (!p.enabled()) continue;
      int x = p.px(w, h), y = p.py(w, h), pw = p.wide(w, h), ph = p.high(w, h);
      boolean hot = hover == p || origin.containsKey(p) || p == attached;
      g.outline(x, y, pw, ph, hot ? cfg.accent() : 0x609898ad);
      if (hot || !p.shown || p == Part.ROUTE || p == Part.MEAL) {
        String s = fit(p.title + (p.tile().group.isEmpty() ? "" : "  ◆"), pw - 5);
        box(g, x, y, Math.min(pw, width(s) + 6), 12, 0xee101017);
        text(g, s, x + 3, y + 2, cfg.accent());
      }
    }
    if (hover != null || !origin.isEmpty()) {
      String hint = fit("ЛКМ · перенос     Shift · отделить     Ctrl + колесо · размер", w - 16);
      box(g, (w - width(hint)) / 2 - 5, h - 33, width(hint) + 10, 15, GLASS);
      center(g, hint, w / 2, h - 30, PAPER);
    }
  }
}
