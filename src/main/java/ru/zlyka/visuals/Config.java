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
  Performance.Original original;
  List<Mark> pins = new ArrayList<>();

  int accent() {
    return COLORS[tint];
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
