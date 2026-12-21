package ru.zlyka.visuals;

import static ru.zlyka.visuals.LayoutScreen.Part.*;

import java.util.*;

final class HudPresets {
  enum Style {
    ARENA,
    FILM,
    FULL
  }

  private static Config owner;
  private static Map<String, Config.Tile> backup;
  private static boolean target, timers, meter, compact, food;

  static void apply(Config c, Style style) {
    var visible =
        switch (style) {
          case ARENA ->
              EnumSet.of(BRAND, TARGET, POSITION, ARMOR, POTIONS, COOLDOWNS, KEYS, SUPPLIES);
          case FILM -> EnumSet.of(CLOCK, POSITION);
          case FULL -> EnumSet.allOf(LayoutScreen.Part.class);
        };
    owner = c;
    backup = c.layout;
    target = c.hud;
    timers = c.timers;
    meter = c.meter;
    compact = c.cleanHud;
    food = c.food;
    c.layout = new HashMap<>();
    for (var part : LayoutScreen.Part.values()) {
      var tile = c.tile(part.name());
      tile.hidden = !visible.contains(part);
      if (style == Style.FILM) {
        tile.opacity = 55;
        tile.scale = 90;
      }
    }
    c.hud = c.timers = c.meter = style != Style.FILM;
    c.cleanHud = style != Style.FULL;
    if (style == Style.FULL) c.food = true;
  }

  static boolean undo(Config c) {
    if (c != owner || backup == null) return false;
    c.layout = backup;
    c.hud = target;
    c.timers = timers;
    c.meter = meter;
    c.cleanHud = compact;
    c.food = food;
    owner = null;
    backup = null;
    return true;
  }
}
