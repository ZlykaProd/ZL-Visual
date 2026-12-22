package ru.zlyka.visuals;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;

final class Config {
  int fadeTime = 12;
  int timerSeconds = 30;
  String draft = "/help";
  int clipSeconds = 60;
  int orbitDistance = 4, hitColor = 0, bodyMotion = 5;
  int outlineAlpha = 95,
      outlineColor = 0,
      swapA = 1,
      swapB = 2,
      fastSlot = 3,
      lockSlot = 1,
      saveLimit = 4,
      zoomFactor = 3,
      aspect = 100,
      worldTime = 0,
      weather = 0,
      season = 0,
      hatTheme = 0,
      hatSize = 7,
      hitTheme = 0,
      hitboxTheme = 0,
      regionSize = 0,
      swingR = 0,
      swingL = 0,
      repeatDelay = 4,
      hudRadius = 7,
      model = 0,
      barMode = 0,
      scoreScale = 85,
      zoomSpeed = 5,
      pose = 0,
      armSway = 4,
      hitboxRange = 18,
      guardTime = 15,
      dummyDelay = 2,
      cloudHue = 0,
      sparkLife = 14,
      tntRange = 24;
  boolean playersOnly,
      showTargetPing = true,
      targetDurability = true,
      showEffects = true,
      outlineThrough,
      showTargetName = true;
  private static final Path FILE =
      FabricLoader.getInstance().getConfigDir().resolve("zlvisuals.json");
  static final Gson JSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
  static final int[] COLORS = {0xff5ae4ca, 0xff9cb7ff, 0xffffad68, 0xfff497c2, 0xfff4f6ff};
  static final String[] TINTS = {"Мята", "Индиго", "Янтарь", "Сакура", "Белый"};
  static final int[] GOALS = {30, 45, 60, 90, 120, 144, 165, 240};
  java.util.Set<String> favorites = new java.util.LinkedHashSet<>();
  java.util.Map<String, Boolean> modules = new java.util.HashMap<>();
  int skinDepth = 10, eventMinutes = 5, fireY = 20, sprintFood = 7, menuSpeed = 5;
  boolean onlyOverworld,
      showSaturation = true,
      showOwnCooldown = true,
      showEnemyTimers = true,
      showBps = true,
      showCps = true;
  int outlineMode = 0, outlineSize = 5, outlineSpeed = 4, outlineFill = 18, outlineGlow = 7;
  int wingsSize = 10, wingsTheme, orbitTheme, stepTheme, sparkTheme, focusTheme;
  int orbitCount = 3, orbitSpeed = 5, orbitSize = 9, stepLife = 30, sparkCount = 14, sparkSize = 8;
  int markerSize = 4, hitTime = 9, damageTime = 18, chime = 0, volume = 4, spread = 3, lowHp = 6;
  int rightScale = 100,
      leftScale = 100,
      motionSpeed = 6,
      noticeTime = 42,
      toolAlert = 10,
      expireSec = 10;
  int hudStyle = 0, nearRange = 32, focusSize = 9, clockMode = 0;
  boolean showPing = true,
      showTps = true,
      mobPortrait = true,
      showLoadout = true,
      hideZero = false,
      hotbarNumbers = false;
  boolean keepIcons, cleanHud = true, damageTrail = true, armorWarning = true;
  int warnPercent = 15, targetTicks = 64;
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
  int quality = 0,
      menuScale = 80,
      red = 108,
      green = 82,
      blue = 205,
      starRotation = 0,
      crit = 1,
      critVol = 6,
      auraStyle = 1,
      auraRadius = 11,
      auraSpeed = 4,
      auraTheme = 0;
  boolean critSound = true, customSky;
  int sky, light, strength = 6, stars, density = 2;
  boolean sounds = true;
  int flapSpeed = 5, haloSpeed = 5, textureSpeed = 5;
  int haloPattern = 2,
      ringsPattern = 1,
      trailPattern = 1,
      focusPattern = 3,
      wingsPattern = 1,
      stepsPattern = 0,
      jumpPattern = 3,
      sparksPattern = 1,
      orbitPattern = 2,
      killPattern = 1,
      outlinePattern = 5;
  boolean steadyGrip = true;
  int swingTempo = 5, swingLift = 5;
  int rightX, rightY, rightZ, leftX, leftY, leftZ, swing = 1, power = 6;
  java.util.Map<String, Tile> layout = new java.util.HashMap<>();

  static final String[] PARTS = {
    "Портрет", "Имя и пинг", "Здоровье", "Полоса HP", "Снаряжение", "Эффекты"
  };

  static final class Transform {
    int x, y, angle, scale = 100;
  }

  Transform[] pieces =
      java.util.stream.IntStream.range(0, PARTS.length)
          .mapToObj(i -> new Transform())
          .toArray(Transform[]::new);

  static final class Tile {
    double x = -1, y = -1;
    int scale = 100;
    boolean hidden;
    String group = "";
    int opacity = 80;
  }

  Tile tile(String key) {
    return layout.computeIfAbsent(
        key,
        k -> {
          var t = new Tile();
          t.hidden =
              switch (k) {
                case "INSPECT",
                    "LIGHTS",
                    "FRAMES",
                    "BOW",
                    "MEDIA",
                    "NEAR",
                    "SESSION",
                    "PORTAL",
                    "HELD",
                    "BINDS",
                    "COMPASS" ->
                    true;
                default -> false;
              };
          return t;
        });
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
    return paint(theme, phase);
  }

  Performance.Original original;
  List<Mark> pins = new ArrayList<>();

  int accent() {
    return tone(0);
  }

  static Config read() {
    if (!Files.isRegularFile(FILE)) return new Config();
    try {
      return parse(Files.readString(FILE));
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

  static Config parse(String raw) {
    Config c = JSON.fromJson(raw, Config.class);
    if (c == null) throw new IllegalArgumentException();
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
    c.pins.removeIf(m -> m == null || m.place() == null || m.label() == null || m.point() == null);
    if (c.original != null && !c.original.valid()) c.original = null;
    return c;
  }

  static final String[] THEMES = Themes.NAMES;
  int theme,
      trailTheme,
      haloTheme,
      ringTheme,
      haloSize = 33,
      haloHeight = 22,
      trailWidth = 6,
      ringTime = 24,
      rodPause = 12,
      shiftCharge = 90;
  boolean snap = true, animations = true;
  int magnetic = 6, trailGlow = 10, haloGlow = 10, ringGlow = 10;

  int paint(int style, double phase) {
    return Themes.paint(style, phase, COLORS[tint]);
  }

  void validate() {
    flapSpeed = Math.clamp(flapSpeed, 0, 10);
    textureSpeed = Math.clamp(textureSpeed, 0, 10);
    haloSpeed = Math.clamp(haloSpeed, 0, 10);
    haloPattern = Math.clamp(haloPattern, 0, 4);
    ringsPattern = Math.clamp(ringsPattern, 0, 4);
    trailPattern = Math.clamp(trailPattern, 0, 4);
    focusPattern = Math.clamp(focusPattern, 0, 4);
    wingsPattern = Math.clamp(wingsPattern, 0, 4);
    stepsPattern = Math.clamp(stepsPattern, 0, 4);
    jumpPattern = Math.clamp(jumpPattern, 0, 4);
    sparksPattern = Math.clamp(sparksPattern, 0, 4);
    orbitPattern = Math.clamp(orbitPattern, 0, 4);
    killPattern = Math.clamp(killPattern, 0, 4);
    outlinePattern = Math.clamp(outlinePattern, 0, 5);
    if (pieces == null || pieces.length != PARTS.length) pieces = new Transform[PARTS.length];
    for (int i = 0; i < pieces.length; i++) {
      if (pieces[i] == null) pieces[i] = new Transform();
      var t = pieces[i];
      t.angle = Math.clamp(t.angle, -45, 45);
      t.scale = Math.clamp(t.scale, 50, 150);
      t.x = Math.clamp(t.x, -60, 60);
      t.y = Math.clamp(t.y, -30, 30);
    }
    outlineAlpha = Math.clamp(outlineAlpha, 5, 100);
    outlineColor = Math.clamp(outlineColor, 0, 5);
    swapA = Math.clamp(swapA, 1, 9);
    swapB = Math.clamp(swapB, 1, 9);
    fastSlot = Math.clamp(fastSlot, 1, 9);
    lockSlot = Math.clamp(lockSlot, 1, 9);
    fadeTime = Math.clamp(fadeTime, 1, 20);
    timerSeconds = Math.clamp(timerSeconds, 5, 600);
    if (!Logic.isDraft(draft)) draft = "/help";
    clipSeconds = Math.clamp(clipSeconds, 10, 180);
    orbitDistance = Math.clamp(orbitDistance, 1, 7);
    hitColor = Math.clamp(hitColor, 0, 7);
    bodyMotion = Math.clamp(bodyMotion, 1, 10);
    saveLimit = Math.clamp(saveLimit, 1, 60);
    zoomFactor = Math.clamp(zoomFactor, 2, 12);
    aspect = Math.clamp(aspect, 65, 155);
    worldTime = Math.clamp(worldTime, 0, 4);
    weather = Math.clamp(weather, 0, 3);
    season = Math.clamp(season, 0, 3);
    hatTheme = Math.clamp(hatTheme, 0, THEMES.length);
    hatSize = Math.clamp(hatSize, 4, 12);
    hitTheme = Math.clamp(hitTheme, 0, THEMES.length);
    hitboxTheme = Math.clamp(hitboxTheme, 0, THEMES.length);
    regionSize = Math.clamp(regionSize, 0, 32);
    swingR = Math.clamp(swingR, -90, 90);
    swingL = Math.clamp(swingL, -90, 90);
    repeatDelay = Math.clamp(repeatDelay, 2, 20);
    hudRadius = Math.clamp(hudRadius, 0, 10);
    model = Math.clamp(model, 0, 1);
    barMode = Math.clamp(barMode, 0, 2);
    scoreScale = Math.clamp(scoreScale, 60, 120);
    zoomSpeed = Math.clamp(zoomSpeed, 1, 10);
    pose = Math.clamp(pose, 0, 2);
    armSway = Math.clamp(armSway, 1, 10);
    hitboxRange = Math.clamp(hitboxRange, 3, 48);
    guardTime = Math.clamp(guardTime, 3, 60);
    dummyDelay = Math.clamp(dummyDelay, 1, 10);
    cloudHue = Math.clamp(cloudHue, 0, 5);
    sparkLife = Math.clamp(sparkLife, 8, 36);
    tntRange = Math.clamp(tntRange, 5, 64);

    if (modules == null) modules = new java.util.HashMap<>();
    for (String id : List.of("RECALL", "DUMMY", "FREE", "CLICK", "EXP", "ZOOM")) modules.remove(id);
    modules.values().removeIf(java.util.Objects::isNull);
    skinDepth = Math.clamp(skinDepth, 1, 18);
    eventMinutes = Math.clamp(eventMinutes, 1, 30);
    fireY = Math.clamp(fireY, 12, 65);
    sprintFood = Math.clamp(sprintFood, 7, 20);
    menuSpeed = Math.clamp(menuSpeed, 1, 10);
    outlineMode = Math.clamp(outlineMode, 0, 4);
    outlineSize = Math.clamp(outlineSize, 1, 10);
    outlineGlow = Math.clamp(outlineGlow, 1, 10);
    orbitSpeed = Math.clamp(orbitSpeed, 1, 10);
    sparkSize = Math.clamp(sparkSize, 1, 10);
    volume = Math.clamp(volume, 1, 10);
    motionSpeed = Math.clamp(motionSpeed, 1, 10);
    outlineSpeed = Math.clamp(outlineSpeed, 0, 10);
    outlineFill = Math.clamp(outlineFill, 0, 60);
    wingsSize = Math.clamp(wingsSize, 5, 18);
    orbitSize = Math.clamp(orbitSize, 5, 18);
    focusSize = Math.clamp(focusSize, 5, 18);
    wingsTheme = Math.clamp(wingsTheme, 0, THEMES.length);
    orbitTheme = Math.clamp(orbitTheme, 0, THEMES.length);
    stepTheme = Math.clamp(stepTheme, 0, THEMES.length);
    sparkTheme = Math.clamp(sparkTheme, 0, THEMES.length);
    focusTheme = Math.clamp(focusTheme, 0, THEMES.length);
    orbitCount = Math.clamp(orbitCount, 1, 6);
    stepLife = Math.clamp(stepLife, 8, 80);
    sparkCount = Math.clamp(sparkCount, 4, 32);
    markerSize = Math.clamp(markerSize, 2, 9);
    hitTime = Math.clamp(hitTime, 4, 20);
    damageTime = Math.clamp(damageTime, 8, 40);
    chime = Math.clamp(chime, 0, 6);
    crit = Math.clamp(crit, 0, 6);
    critVol = Math.clamp(critVol, 1, 10);
    quality = Math.clamp(quality, 0, 2);
    menuScale = Math.clamp(menuScale, 60, 100);
    red = Math.clamp(red, 0, 255);
    green = Math.clamp(green, 0, 255);
    blue = Math.clamp(blue, 0, 255);
    starRotation = Math.clamp(starRotation, 0, 360);
    auraStyle = Math.clamp(auraStyle, 0, 3);
    auraRadius = Math.clamp(auraRadius, 6, 22);
    auraSpeed = Math.clamp(auraSpeed, 0, 10);
    auraTheme = Math.clamp(auraTheme, 0, THEMES.length);
    hudStyle = Math.clamp(hudStyle, 0, 2);
    clockMode = Math.clamp(clockMode, 0, 2);
    spread = Math.clamp(spread, 1, 8);
    lowHp = Math.clamp(lowHp, 2, 16);
    rightScale = Math.clamp(rightScale, 50, 150);
    leftScale = Math.clamp(leftScale, 50, 150);
    noticeTime = Math.clamp(noticeTime, 16, 100);
    toolAlert = Math.clamp(toolAlert, 1, 50);
    expireSec = Math.clamp(expireSec, 3, 30);
    nearRange = Math.clamp(nearRange, 8, 64);

    if (favorites == null) favorites = new java.util.LinkedHashSet<>();
    favorites.removeIf(x -> x == null || x.length() > 80);
    if (favorites.remove("Форма")) favorites.add("Прицел");
    if (favorites.remove("Тема эффектов")) favorites.add("Тема");
    if (favorites.remove("Навигация")) favorites.add("Показывать метку");
    if (favorites.remove("Переливание")) favorites.add("Тема");
    if (favorites.remove("Стыковка")) favorites.add("Редактор HUD");
    if (favorites.remove("Звуки атмосферы")) favorites.add("Атмосфера");
    warnPercent = Math.clamp(warnPercent, 5, 50);
    targetTicks = Math.clamp(targetTicks, 10, 160);
    trailGlow = Math.clamp(trailGlow, 1, 10);
    haloGlow = Math.clamp(haloGlow, 1, 10);
    ringGlow = Math.clamp(ringGlow, 1, 10);
    theme = Math.clamp(theme, 0, THEMES.length - 1);
    trailTheme = Math.clamp(trailTheme, 0, THEMES.length);
    ringTheme = Math.clamp(ringTheme, 0, THEMES.length);
    haloTheme = Math.clamp(haloTheme, 0, THEMES.length);
    haloSize = Math.clamp(haloSize, 18, 65);
    haloHeight = Math.clamp(haloHeight, 12, 65);
    trailWidth = Math.clamp(trailWidth, 2, 14);
    ringTime = Math.clamp(ringTime, 10, 60);
    rodPause = Math.clamp(rodPause, 5, 40);
    shiftCharge = Math.clamp(shiftCharge, 50, 100);
    magnetic = Math.clamp(magnetic, 2, 14);

    if (layout == null) layout = new java.util.HashMap<>();
    layout.values().removeIf(java.util.Objects::isNull);
    for (var t : layout.values()) {
      if (t.group == null) t.group = "";
      t.opacity = Math.clamp(t.opacity, 25, 100);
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
    swing = Math.clamp(swing, 0, HandPose.STYLES.length - 1);
    swingLift = Math.clamp(swingLift, 0, 10);
    swingTempo = Math.clamp(swingTempo, 1, 10);
    power = Math.clamp(power, 1, 10);
    waveSpeed = Math.clamp(waveSpeed, 1, 10);
    rightX = Math.clamp(rightX, -40, 40);
    rightY = Math.clamp(rightY, -30, 30);
    rightZ = Math.clamp(rightZ, -80, 18);
    leftX = Math.clamp(leftX, -40, 40);
    leftY = Math.clamp(leftY, -30, 30);
    leftZ = Math.clamp(leftZ, -80, 18);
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
