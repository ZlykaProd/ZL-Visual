package ru.zlyka.visuals;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;

final class Config {
  private static final Path FILE =
      FabricLoader.getInstance().getConfigDir().resolve("zlvisuals.json");
  private static final Gson JSON =
      new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
  static final int[] COLORS = {0xff5ae4ca, 0xff9cb7ff, 0xffffad68, 0xfff497c2, 0xfff4f6ff};
  static final String[] TINTS = {"Мята", "Индиго", "Янтарь", "Сакура", "Белый"};
  static final int[] GOALS = {30, 45, 60, 90, 120, 144, 165, 240};
  boolean hud = true, timers = true, food = true, events = true, markers = true, meter = true;
  boolean noFog, noFire, skin = true, ambient, reconnect;
  int cross = 1,
      size = 4,
      gap = 2,
      tint,
      hunger = 14,
      heal = 10,
      radius = 4,
      target = 2,
      retry = 10;
  boolean dungeons = true, forts = true, portals = true, villages = true;
  transient boolean eat, fish, potion, shift, scan;
  boolean sprint,
      trail = true,
      halo = true,
      rings = true,
      wave = true,
      styled = true,
      gauges = true,
      charge = true;
  int crossTint = -1, palette = 0, glow = 7, length = 16, ringSize = 15, waveSpeed = 4;
  int sky, light, strength = 6, stars, density = 2;
  boolean sounds = true;
  int rightX, rightY, rightZ, leftX, leftY, leftZ, swing = 1, power = 6;
  java.util.Map<String, Tile> layout = new java.util.HashMap<>();

  static final class Tile {
    double x = -1, y = -1;
    int scale = 100;
    boolean hidden;
  }

  Tile tile(String key) {
    return layout.computeIfAbsent(key, k -> new Tile());
  }

  void resetCross() {
    cross = 1;
    size = 4;
    gap = 2;
    crossTint = 0;
    charge = true;
  }

  int tone(double offset) {
    if (!wave) return COLORS[tint];
    double phase = (System.nanoTime() % 24000000000L) / 24e9 * waveSpeed + offset;
    return java.awt.Color.HSBtoRGB((float) (phase - Math.floor(phase)), .57f, 1);
  }

  Performance.Original original;
  List<Mark> pins = new ArrayList<>();

  int accent() {
    return tone(0);
  }

  static Config read() {
    if (!Files.isRegularFile(FILE)) return new Config();
    try {
      Config c = JSON.fromJson(Files.readString(FILE), Config.class);
      if (c == null) return new Config();
      c.cross = Math.clamp(c.cross, 0, 4);
      c.size = Math.clamp(c.size, 2, 9);
      c.gap = Math.clamp(c.gap, 0, 6);
      c.tint = Math.clamp(c.tint, 0, COLORS.length - 1);
      if (c.crossTint < 0) c.crossTint = c.tint;
      c.validate();
      c.hunger = Math.clamp(c.hunger, 2, 19);
      c.heal = Math.clamp(c.heal, 2, 19);
      c.radius = Math.clamp(c.radius, 1, 8);
      c.target = Math.clamp(c.target, 0, GOALS.length - 1);
      c.retry = Math.clamp(c.retry, 5, 60);
      if (c.pins == null) c.pins = new ArrayList<>();
      c.pins.removeIf(
          m -> m == null || m.place() == null || m.label() == null || m.point() == null);
      if (c.original != null && !c.original.valid()) c.original = null;
      return c;
    } catch (Exception e) {
      ZL.LOG.warn("Cannot read ZL Visuals configuration", e);
      try {
        Files.copy(
            FILE, FILE.resolveSibling("zlvisuals.broken-" + System.currentTimeMillis() + ".json"));
      } catch (Exception ignored) {
      }
      return new Config();
    }
  }

  void validate() {
    if (layout == null) layout = new java.util.HashMap<>();
    layout.values().removeIf(java.util.Objects::isNull);
    for (var t : layout.values()) {
      t.scale = Math.clamp(t.scale, 60, 150);
      t.x = Math.clamp(t.x, -1, 1);
      t.y = Math.clamp(t.y, -1, 1);
    }
    crossTint = Math.clamp(crossTint, 0, COLORS.length - 1);
    palette = Math.clamp(palette, 0, 4);
    glow = Math.clamp(glow, 1, 10);
    length = Math.clamp(length, 6, 40);
    ringSize = Math.clamp(ringSize, 6, 30);
    sky = Math.clamp(sky, 0, 4);
    light = Math.clamp(light, 0, 4);
    strength = Math.clamp(strength, 1, 10);
    stars = Math.clamp(stars, 0, 10);
    density = Math.clamp(density, 1, 5);
    swing = Math.clamp(swing, 0, 4);
    power = Math.clamp(power, 1, 10);
    waveSpeed = Math.clamp(waveSpeed, 1, 10);
    rightX = Math.clamp(rightX, -10, 10);
    rightY = Math.clamp(rightY, -10, 10);
    rightZ = Math.clamp(rightZ, -10, 10);
    leftX = Math.clamp(leftX, -10, 10);
    leftY = Math.clamp(leftY, -10, 10);
    leftZ = Math.clamp(leftZ, -10, 10);
  }

  boolean save() {
    try {
      Files.createDirectories(FILE.getParent());
      Path tmp = FILE.resolveSibling("zlvisuals.json.tmp");
      Files.writeString(tmp, JSON.toJson(this));
      try {
        Files.move(tmp, FILE, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
      } catch (AtomicMoveNotSupportedException fallback) {
        Files.move(tmp, FILE, StandardCopyOption.REPLACE_EXISTING);
      }
      return true;
    } catch (Exception e) {
      ZL.LOG.error("Cannot save ZL Visuals configuration", e);
      return false;
    }
  }
}

record Mark(String place, String label, Logic.Point point) {}
