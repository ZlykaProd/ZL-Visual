package ru.zlyka.visuals;

import static org.lwjgl.glfw.GLFW.*;
import static ru.zlyka.visuals.Ink.*;
import static ru.zlyka.visuals.ZL.*;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

final class Panel extends net.minecraft.client.gui.screens.Screen {
  private static final String[] TABS = Catalog.TITLES;
  private static final int[] NAV = Catalog.NAV;
  private static final int[] ICONS = {0, 10, 4, 1, 2, 2, 5, 7, 8, 9, 3, 6, 14};
  private static final java.util.Map<Integer, Integer> selections = new java.util.HashMap<>();
  private static final java.util.ArrayDeque<String> recent = new java.util.ArrayDeque<>();
  private static int navigation = 5;
  private final java.util.Map<String, String> searchOptions = new java.util.HashMap<>();
  private final List<String> chips = new ArrayList<>();
  private final List<Integer> chipWidths = new ArrayList<>();
  private int source, group;

  private int positionId() {
    return tab + group * 32;
  }

  int currentGroup() {
    return group;
  }

  String rowTitle(int i) {
    return rows.get(i).name;
  }

  String rowPath(int i) {
    return rows.get(i).place.label();
  }

  private boolean searching() {
    return !query.isBlank();
  }

  private void touch(Row r) {
    if (r.key.isEmpty() || tab == 13 && group == 3 && !searching()) return;
    recent.remove(r.key);
    recent.addFirst(r.key);
    if (recent.size() > 16) recent.removeLast();
  }

  private static int navY(int slot) {
    return slot >= 11 ? 505 + (slot - 11) * 42 : Logic.navY(slot);
  }

  private static final Logic.MenuMemory memory = new Logic.MenuMemory();
  private static String lastProfile = "";

  private void remember() {
    memory.leave(positionId(), offset, page, expanded, !query.isEmpty() || typing);
    selections.put(tab, group);
    if (Catalog.parent(tab) == 5) navigation = tab;
    if (tab == 12) lastProfile = selected;
  }

  private void restore() {
    var pos = memory.position(positionId());
    offset = pos.offset();
    page = pos.page();
    expanded = pos.expanded();
    if (tab == 12) {
      selected = lastProfile;
      refreshProfiles();
    }
  }

  @Override
  public void removed() {
    finishDrag();
    Visuals.cancelPreview();
    remember();
    super.removed();
  }

  int currentTab() {
    return tab;
  }

  int currentOffset() {
    return offset;
  }

  String currentModule() {
    return expanded;
  }

  private void beginSearch() {
    remember();
    fold();
    typing = true;
  }

  private void clearSearch() {
    typing = false;
    query = "";
    focus = -1;
    fold();
    restore();
    update();
  }

  private void preset(HudPresets.Style style) {
    HudPresets.apply(cfg, style);
    flash("Раскладка применена   •   Для отмены нажмите «Вернуть»");
  }

  private void star(net.minecraft.client.gui.GuiGraphicsExtractor g, int x, int y, boolean active) {
    int color = active ? ACCENT : SUB;
    for (int j = 0; j < 7; j++) {
      int span = 1 + Math.min(j, 6 - j) * 2;
      rect(g, x + 7 - span, y + 2 * j, 2 * span, 2, color);
      if (!active && span >= 3) rect(g, x + 9 - span, y + 2 * j, 2 * span - 4, 2, SHADE);
    }
  }

  static final String[] SHAPES = {"Обычный", "Крест", "Точка", "Крест •", "Т-форма"};
  private int ACCENT;
  private static final int DARK = 0xfc0d1017, SHADE = 0xff191d27;
  private static final int W = 964,
      H = 604,
      SIDE = 204,
      TOP = 116,
      STEP = 107,
      COL = 359,
      LEFT = 232;
  private float zoom, l, t;
  private int tab, focus = -1, page, offset;
  private boolean typing;
  private String query = "";

  private record Row(
      String name,
      String value,
      String hint,
      Boolean toggle,
      IntConsumer action,
      String key,
      String id,
      Catalog.Path place) {}

  private void addRow(String name, String value, String hint, Boolean toggle, IntConsumer action) {
    String key = source == 12 || source == 14 || dynamic ? "" : keyFor(name);
    String id =
        key.isEmpty()
            ? switch (name) {
              case "Назначить клавиши" -> "@keys";
              case "Сохранить и выйти" -> "@close";
              default -> "";
            }
            : key;
    var place = Catalog.locate(id, source);
    if (searching() || tab == 13 || place.section() == tab)
      rows.add(new Row(name, value, hint, toggle, action, key, id, place));
  }

  private boolean dynamic;

  private final List<Row> rows = new ArrayList<>();

  private String notification = "";
  private long until;

  private final List<String> profiles = new ArrayList<>();
  private String selected = "", confirm = "", draft = "", expanded = "", binding = "";
  private boolean naming;
  private int targetPart;
  private int expandedIndex = -1;
  private long opened = System.nanoTime(), changed = opened;
  private final java.util.Map<String, Float> toggles = new java.util.HashMap<>();
  private final java.util.Map<String, Float> highlights = new java.util.HashMap<>();
  private long lastFrame;
  private double elapsed;
  private float indicator = -1;

  private float smooth(float value, float target) {
    return cfg.animations ? Logic.approach(value, target, elapsed, 12 + cfg.menuSpeed * 2) : target;
  }

  private record Option(String name, String value, IntConsumer change, Slider range) {}

  private final List<Option> controls = new ArrayList<>();

  private void refreshProfiles() {
    try {
      profiles.clear();
      profiles.addAll(Profiles.names());
      if (!profiles.contains(selected)) selected = profiles.isEmpty() ? "" : profiles.getFirst();
    } catch (Exception ex) {
      flash("Не удалось открыть папку конфигов");
    }
  }

  private void profile(String op) {
    try {
      if (op.equals("new")) {
        Profiles.store(draft, false);
        selected = Profiles.clean(draft);
        naming = false;
        refreshProfiles();
        flash("Создано  ·  " + selected);
      } else if (!selected.isEmpty()) {
        if (!op.equals("load") && (!confirm.equals(op + selected) || System.nanoTime() >= until)) {
          confirm = op + selected;
          flash("Нажмите ещё раз для подтверждения");
          return;
        }
        if (op.equals("load")) {
          Profiles.load(selected, minecraft);
          flash("Загружено  ·  " + selected);
        }
        if (op.equals("write")) {
          Profiles.store(selected, true);
          flash("Обновлено  ·  " + selected);
        }
        if (op.equals("delete")) {
          Profiles.delete(selected);
          refreshProfiles();
          flash("Конфиг удалён");
        }
      }
    } catch (java.nio.file.FileAlreadyExistsException ex) {
      flash("Это имя уже занято");
    } catch (Exception ex) {
      flash("Проверьте имя и содержимое файла конфигурации");
    }
    confirm = "";
  }

  private void profileRows() {
    link(
        "Создать конфиг",
        "Введите название в верхней строке и нажмите Enter",
        () -> {
          naming = true;
          typing = false;
          draft = "";
          confirm = "";
        });
    if (!selected.isEmpty()) {
      link("Загрузить", "Применить  ·  " + selected, () -> profile("load"));
      link("Обновить", "Сохранить текущие настройки в " + selected, () -> profile("write"));
      link("Удалить", "Удалить конфиг " + selected, () -> profile("delete"));
    }
    for (String n : profiles)
      link(
          (n.equals(selected) ? "◆  " : "") + n,
          "Выбрать профиль",
          () -> {
            selected = n;
            confirm = "";
            offset = 0;
          });
  }

  private void theme(int d) {
    cfg.wave = true;
    cfg.theme = cycle(cfg.theme, d, 0, Config.THEMES.length - 1);
  }

  private String themeName() {
    return cfg.wave ? Config.THEMES[cfg.theme] : Config.TINTS[cfg.tint];
  }

  private String keyFor(String name) {
    var feature = Feature.BY_TITLE.get(name);
    if (feature != null) return feature.key();
    for (var p : LayoutScreen.Part.values())
      if (name.equals(p.title + " HUD")) return "tile" + p.name();
    return switch (name) {
      case "Авто-еда" -> "eat";
      case "Авто-рыбалка" -> "fish";
      case "Авто-зелье" -> "potion";
      case "Авто-шифт" -> "shift";
      case "Автоспринт" -> "sprint";
      case "Переподключение" -> "reconnect";
      case "Редактор HUD" -> "editor";
      case "Нимб в F5" -> "halo";
      case "След в F5" -> "trail";
      case "Круг прыжка" -> "rings";
      case "Панель цели" -> "hud";
      case "Таймеры" -> "timers";
      case "Подсказки еды" -> "food";
      case "Навигация", "Показывать метку" -> "markers";
      case "Координаты ивентов" -> "events";
      case "Счётчик FPS" -> "meter";
      case "Убрать туман" -> "noFog";
      case "Скрыть огонь" -> "noFire";
      case "Атмосфера" -> "ambient";
      case "Звуки атмосферы" -> "sounds";
      case "Новый хотбар" -> "styled";
      case "Шкалы состояния" -> "gauges";
      case "Автоподбор FPS" -> "fps";
      case "Сканер чанков" -> "scan";
      case "Прицел", "Форма" -> "cross";
      case "Заряд атаки" -> "charge";
      case "Слои скина" -> "skin";
      case "Небо" -> "sky";
      case "Свет мира" -> "light";
      case "Удар" -> "swing";
      case "Переливание" -> "wave";
      case "Тема", "Тема эффектов" -> "theme";
      case "Стыковка" -> "snap";
      case "Анимации меню" -> "animations";
      case "Объёмное оружие" -> "weapon";
      case "Данжи и спавнеры" -> "dungeons";
      case "Крепости Энда" -> "forts";
      case "Деревни" -> "villages";
      case "Руины порталов" -> "portals";
      case "Метка под прицелом" -> "pin";
      case "Остановить помощников" -> "stop";
      default -> "";
    };
  }

  private void assign(com.mojang.blaze3d.platform.InputConstants.Key input) {
    var key = keys.get(binding);
    if (input != com.mojang.blaze3d.platform.InputConstants.UNKNOWN)
      for (var other : minecraft.options.keyMappings)
        if (other != key && other.saveString().equals(input.getName())) {
          flash("Клавиша занята. Выберите другую или нажмите Esc");
          return;
        }
    key.setKey(input);
    net.minecraft.client.KeyMapping.resetMapping();
    minecraft.options.save();
    binding = "";
    flash("Бинд сохранён");
  }

  private void option(String n, String value, IntConsumer f) {
    controls.add(new Option(n, value, f, null));
  }

  private void flag(String name, boolean value, Runnable action) {
    option(name, value ? "Вкл" : "Выкл", d -> action.run());
  }

  private void number(String name, int value, int low, int high, IntConsumer change) {
    number(name, "" + value, value, low, high, change);
  }

  private void number(String name, String text, int value, int low, int high, IntConsumer change) {
    controls.add(
        new Option(
            name,
            text,
            d -> change.accept(Math.clamp(value + d, low, high)),
            new Slider(value, low, high, change)));
  }

  private void colors(String label, int value, IntConsumer set) {
    option(
        label,
        value == 0 ? "Как HUD" : Config.THEMES[value - 1],
        d -> set.accept(cycle(value, d, 0, Config.THEMES.length)));
  }

  private void reachPreset(int z, IntConsumer change) {
    int[] depths = {0, 12, 28, 48, 80};
    String[] labels = {"Стандарт", "Чуть дальше", "Средне", "Далеко", "Максимум"};
    int at = java.util.Arrays.binarySearch(depths, -z);
    option(
        "Дистанция",
        at < 0 ? "Своя" : labels[at],
        d -> {
          int next =
              at >= 0
                  ? Math.floorMod(at + d, depths.length)
                  : Math.floorMod(-at - 1 + (d < 0 ? -1 : 0), depths.length);
          change.accept(-depths[next]);
        });
  }

  private int patternFamily = -1, patternIndex;
  private IntConsumer choosePattern;

  private boolean showThemes() {
    return expandedIndex >= 0
        && rows.get(expandedIndex).key.equals("theme")
        && binding.isEmpty()
        && System.nanoTime() >= until;
  }

  private void drawThemes(net.minecraft.client.gui.GuiGraphicsExtractor g, double x, double y) {
    int hot = Themes.tile(x - LEFT, y - 550);
    int preview = hot >= 0 ? hot : cfg.theme;
    for (int i = 0; i < Config.THEMES.length; i++) {
      int sx = LEFT + i % 12 * 46, sy = 550 + i / 12 * 24;
      boolean selected = cfg.wave && i == cfg.theme;
      Face.round(g, sx, sy, 42, 20, 6, selected ? PAPER : i == hot ? 0xff9caedd : 0xff262c42);
      Face.round(g, sx + 1, sy + 1, 40, 18, 5, 0xff14182a);
      for (int j = 0; j < 9; j++) rect(g, sx + 3 + j * 4, sy + 4, 4, 12, cfg.paint(i, j / 9.));
    }
    int px = LEFT + 565;
    label(g, hot >= 0 ? "Пример" : "Выбрано", px, 550, 13, true, SUB);
    label(
        g,
        hot >= 0 ? Config.THEMES[preview] : themeName(),
        px,
        567,
        17,
        true,
        hot >= 0 ? cfg.paint(preview, .15) : cfg.accent());
  }

  private boolean paletteVisible() {
    return expandedIndex >= 0
        && patternFamily >= 0
        && choosePattern != null
        && binding.isEmpty()
        && System.nanoTime() >= until;
  }

  private int swatch(double x, double y) {
    if (!paletteVisible() || !hit(x, y, LEFT, 549, 704, 46)) return -1;
    int width = 704 / Patterns.NAMES[patternFamily].length;
    int i = (int) ((x - LEFT) / width);
    return i < Patterns.NAMES[patternFamily].length && x - LEFT - i * width < width - 5 ? i : -1;
  }

  private void drawPalette(net.minecraft.client.gui.GuiGraphicsExtractor g, double x, double y) {
    String[] choices = Patterns.NAMES[patternFamily];
    int width = 704 / choices.length, hover = swatch(x, y);
    for (int i = 0; i < choices.length; i++) {
      int start = LEFT + i * width;
      int accent = cfg.tone(i * .08);
      boolean selected = i == patternIndex;
      if (selected) Face.round(g, start - 1, 548, width - 3, 48, 12, accent);
      Face.round(g, start, 549, width - 5, 46, 11, i == hover ? 0xff343b54 : 0xff1a2031);
      int pick = patternFamily == 3 ? Patterns.surface(i, cfg.outlineMode) : i;
      if (pick > 0) Patterns.preview(g, patternFamily * 4 + pick - 1, start + 4, 552, 40, accent);
      int indent = pick > 0 ? 47 : 10;
      label(
          g,
          Face.clip(choices[i], width - indent - 9, 14, true),
          start + indent,
          563,
          14,
          true,
          selected ? accent : PAPER);
    }
  }

  private void texture(int family, int index, IntConsumer change) {
    patternFamily = family;
    patternIndex = index;
    choosePattern = change;
    var names = Patterns.NAMES[family];
    option("Текстура", names[index], d -> change.accept(cycle(index, d, 0, names.length - 1)));
  }

  private void configure(String k) {
    patternFamily = -1;
    controls.clear();
    var key = keys.get(k);
    if (key == null) return;
    option(
        "Бинд",
        binding.equals(k)
            ? "Нажмите клавишу"
            : key.isUnbound() ? "Назначить" : key.getTranslatedKeyMessage().getString(),
        d -> binding = k);
    if (k.startsWith("tile")) {
      var t = cfg.tile(k.substring(4));
      number("Размер", t.scale + " %", t.scale, 60, 150, v -> t.scale = v);
      number("Непрозрачность", t.opacity + " %", t.opacity, 25, 100, v -> t.opacity = v);
      option("Группа", t.group.isEmpty() ? "Нет" : "Отсоединить", d -> t.group = "");
    }
    switch (k) {
      case "skin" -> number("Объём слоёв", cfg.skinDepth, 1, 18, v -> cfg.skinDepth = v);
      case "events" ->
          number(
              "Время метки",
              cfg.eventMinutes + " мин",
              cfg.eventMinutes,
              1,
              30,
              v -> cfg.eventMinutes = v);
      case "noFire" ->
          number("Отступ текста", cfg.fireY + " px", cfg.fireY, 12, 65, v -> cfg.fireY = v);
      case "noFog" ->
          flag(
              "Только обычный мир",
              cfg.onlyOverworld,
              () -> cfg.onlyOverworld = !cfg.onlyOverworld);
      case "food", "tileMEAL" ->
          flag("Насыщение", cfg.showSaturation, () -> cfg.showSaturation = !cfg.showSaturation);
      case "sprint" ->
          number(
              "Мин. сытость",
              cfg.sprintFood + " / 20",
              cfg.sprintFood,
              7,
              20,
              v -> cfg.sprintFood = v);
      case "animations" -> {
        number("Скорость меню", cfg.menuSpeed, 1, 10, v -> cfg.menuSpeed = v);
        option(
            "Размер меню",
            cfg.menuScale + " %",
            d -> cfg.menuScale = cycle(cfg.menuScale / 5, d, 12, 20) * 5);
        option(
            "Текстуры",
            new String[] {"Авто", "1K", "4K"}[cfg.quality],
            d -> cfg.quality = cycle(cfg.quality, d, 0, 2));
      }
      case "timers" -> {
        flag("Свои откаты", cfg.showOwnCooldown, () -> cfg.showOwnCooldown = !cfg.showOwnCooldown);
        flag("Таймеры цели", cfg.showEnemyTimers, () -> cfg.showEnemyTimers = !cfg.showEnemyTimers);
      }
      case "tileKEYS" -> flag("Показать CPS", cfg.showCps, () -> cfg.showCps = !cfg.showCps);
      case "tilePOSITION" -> flag("Скорость BPS", cfg.showBps, () -> cfg.showBps = !cfg.showBps);
      case "tilePOTIONS" ->
          option(
              "Иконки игры",
              cfg.keepIcons ? "Всегда" : "Авто",
              d -> cfg.keepIcons = !cfg.keepIcons);
      case "tileARMOR" -> {
        flag("Предупреждать", cfg.armorWarning, () -> cfg.armorWarning = !cfg.armorWarning);
        number(
            "Прочность", cfg.warnPercent + " %", cfg.warnPercent, 5, 50, v -> cfg.warnPercent = v);
      }
      case "tileTARGET", "hud" -> {
        number(
            "Удержание",
            cfg.targetTicks / 20f + " с",
            cfg.targetTicks,
            10,
            160,
            v -> cfg.targetTicks = v);
        if (k.equals("hud"))
          flag("След урона", cfg.damageTrail, () -> cfg.damageTrail = !cfg.damageTrail);
        else option("Данные цели", "Открыть →", d -> jumpTo("hud"));
        if (k.equals("tileTARGET")) {
          int i = targetPart;
          var part = cfg.pieces[i];
          option(
              "Элемент",
              Config.PARTS[i],
              d -> targetPart = cycle(i, d, 0, Config.PARTS.length - 1));
          number("Сдвиг X", part.x, -60, 60, v -> part.x = v);
          number("Сдвиг Y", part.y, -30, 30, v -> part.y = v);
          number("Масштаб части", part.scale + " %", part.scale, 50, 150, v -> part.scale = v);
          number("Поворот", part.angle + "°", part.angle, -45, 45, v -> part.angle = v);
          option("Сброс части", "По умолчанию", d -> cfg.pieces[i] = new Config.Transform());
        }
        if (k.equals("hud")) {
          flag("Снаряжение", cfg.showLoadout, () -> cfg.showLoadout = !cfg.showLoadout);
          flag("Модель моба", cfg.mobPortrait, () -> cfg.mobPortrait = !cfg.mobPortrait);
          flag("Пинг цели", cfg.showTargetPing, () -> cfg.showTargetPing = !cfg.showTargetPing);
          flag(
              "Прочность брони",
              cfg.targetDurability,
              () -> cfg.targetDurability = !cfg.targetDurability);
          flag("Эффекты цели", cfg.showEffects, () -> cfg.showEffects = !cfg.showEffects);
          flag(
              "Показывать имя", cfg.showTargetName, () -> cfg.showTargetName = !cfg.showTargetName);
          option(
              "Шкала HP",
              new String[] {"Тема", "По здоровью", "Красная"}[cfg.barMode],
              d -> cfg.barMode = cycle(cfg.barMode, d, 0, 2));
          option("Редактор частей", "Открыть →", d -> jumpTo("tileTARGET"));
        }
      }
      case "tileBRAND" -> {
        flag("Пинг", cfg.showPing, () -> cfg.showPing = !cfg.showPing);
        flag("TPS", cfg.showTps, () -> cfg.showTps = !cfg.showTps);
      }
      case "tileNEAR" ->
          number("Дальность", cfg.nearRange + " м", cfg.nearRange, 8, 64, v -> cfg.nearRange = v);
      case "tileCLOCK" ->
          option(
              "Формат",
              new String[] {"ЧЧ:ММ:СС", "ЧЧ:ММ", "Игровое время"}[cfg.clockMode],
              d -> cfg.clockMode = cycle(cfg.clockMode, d, 0, 2));
      case "tileSUPPLIES" -> flag("Скрыть нули", cfg.hideZero, () -> cfg.hideZero = !cfg.hideZero);
      case "halo" -> {
        number("Яркость нимба", cfg.haloGlow, 1, 10, v -> cfg.haloGlow = v);
        colors("Тема нимба", cfg.haloTheme, v -> cfg.haloTheme = v);
        number("Радиус", cfg.haloSize + " см", cfg.haloSize, 18, 65, v -> cfg.haloSize = v);
        number("Высота", cfg.haloHeight + " см", cfg.haloHeight, 12, 65, v -> cfg.haloHeight = v);
      }
      case "trail" -> {
        number("Яркость следа", cfg.trailGlow, 1, 10, v -> cfg.trailGlow = v);
        colors("Тема следа", cfg.trailTheme, v -> cfg.trailTheme = v);
        number("Толщина", cfg.trailWidth, 2, 14, v -> cfg.trailWidth = v);
        number("Длина следа", cfg.length + " т.", cfg.length, 6, 40, v -> cfg.length = v);
      }
      case "rings" -> {
        number("Яркость круга", cfg.ringGlow, 1, 10, v -> cfg.ringGlow = v);
        colors("Тема круга", cfg.ringTheme, v -> cfg.ringTheme = v);
        number("Время", cfg.ringTime / 20f + " с", cfg.ringTime, 10, 60, v -> cfg.ringTime = v);
        number(
            "Радиус круга", cfg.ringSize / 10f + " м", cfg.ringSize, 6, 30, v -> cfg.ringSize = v);
      }
      case "shift" -> {
        option(
            "Когда приседать",
            new String[] {"В прыжке", "При ударе", "Оба режима"}[cfg.pose],
            d -> cfg.pose = cycle(cfg.pose, d, 0, 2));
        number(
            "Заряд удара",
            cfg.shiftCharge + " %",
            cfg.shiftCharge,
            50,
            100,
            v -> cfg.shiftCharge = v);
      }
      case "fish" ->
          number("Пауза заброса", cfg.rodPause + " т.", cfg.rodPause, 5, 40, v -> cfg.rodPause = v);
      case "editor" -> {
        flag("Стыковка", cfg.snap, () -> cfg.snap = !cfg.snap);
        number("Расстояние", cfg.magnetic + " px", cfg.magnetic, 2, 14, v -> cfg.magnetic = v);
        flag("Скрывать пустые", cfg.cleanHud, () -> cfg.cleanHud = !cfg.cleanHud);
        option("Раскладки", "Открыть", d -> tab(14));
      }
      case "theme" -> {
        option("Палитра", themeName(), this::theme);
        flag("Переливание", cfg.wave, () -> cfg.wave = !cfg.wave);
        number("Скорость цвета", cfg.waveSpeed, 1, 10, v -> cfg.waveSpeed = v);
        option(
            "Статичный цвет",
            Config.TINTS[cfg.tint],
            d -> {
              cfg.wave = false;
              cfg.tint = cycle(cfg.tint, d, 0, 4);
            });
        number("Сила свечения", cfg.glow, 1, 10, v -> cfg.glow = v);
      }
      case "eat" ->
          number("Порог голода", cfg.hunger + " / 20", cfg.hunger, 2, 19, v -> cfg.hunger = v);
      case "potion" ->
          number("Порог здоровья", cfg.heal + " HP", cfg.heal, 2, 19, v -> cfg.heal = v);
      case "reconnect" ->
          number("Задержка", cfg.retry + " с", cfg.retry, 5, 60, v -> cfg.retry = v);
      case "scan" -> {
        number(
            "Радиус",
            cfg.radius + " ч.",
            cfg.radius,
            1,
            8,
            v -> {
              if (cfg.radius != v) {
                cfg.radius = v;
                survey.clear();
              }
            });
        option("Фильтры", "Открыть", d -> tab(11));
        option(
            "Проверить заново",
            survey.status(),
            d -> {
              if (cfg.scan) survey.clear();
              else toggleScan();
            });
      }
      case "swing" -> {
        option(
            "Стиль",
            Visuals.SWINGS[cfg.swing],
            d -> cfg.swing = cycle(cfg.swing, d, 0, HandPose.STYLES.length - 1));
        number("Амплитуда", cfg.power, 1, 10, v -> cfg.power = v);
        number("Темп взмаха", cfg.swingTempo, 1, 10, v -> cfg.swingTempo = v);
        number("Подъём", cfg.swingLift, 0, 10, v -> cfg.swingLift = v);
        flag("Без просадки", cfg.steadyGrip, () -> cfg.steadyGrip = !cfg.steadyGrip);
        option(
            "Пример удара",
            "Показать",
            d -> {
              if (minecraft.player == null
                  || !minecraft.options.getCameraType().isFirstPerson()
                  || cfg.swing == 0) flash("Включите вид от первого лица и выберите стиль ZL");
              else Visuals.preview();
            });
      }
      case "fps" -> {
        option(
            "Цель FPS",
            "" + Config.GOALS[cfg.target],
            d -> cfg.target = cycle(cfg.target, d, 0, Config.GOALS.length - 1));
        var manager = minecraft.getResourcePackRepository();
        String pack = "zlvisuals:lite";
        option(
            "Текстуры Lite 8x",
            manager.getSelectedIds().contains(pack) ? "Вкл" : "Выкл",
            d -> {
              if (manager.getSelectedIds().contains(pack)
                  ? manager.removePack(pack)
                  : manager.addPack(pack)) minecraft.options.updateResourcePacks(manager);
            });
        option(
            "Эффекты и HUD",
            new String[] {"Авто", "1K", "4K"}[cfg.quality],
            d -> cfg.quality = cycle(cfg.quality, d, 0, 2));
      }
      case "ambient" -> {
        option(
            "Время суток",
            new String[] {"Сервер", "Рассвет", "Полдень", "Закат", "Ночь"}[cfg.worldTime],
            d -> cfg.worldTime = cycle(cfg.worldTime, d, 0, 4));
        option(
            "Погода",
            new String[] {"Сервер", "Ясно", "Дождь", "Снег"}[cfg.weather],
            d -> cfg.weather = cycle(cfg.weather, d, 0, 3));
        number("Частицы", cfg.density, 1, 5, v -> cfg.density = v);
        flag("Звуки атмосферы", cfg.sounds, () -> cfg.sounds = !cfg.sounds);
      }
      case "sky", "light" -> {
        if (k.equals("sky")) {
          option(
              "Облака",
              cfg.cloudHue == 0 ? "Обычные" : Config.TINTS[cfg.cloudHue - 1],
              d -> cfg.cloudHue = cycle(cfg.cloudHue, d, 0, 5));
          option(
              "Палитра неба",
              cfg.customSky ? "Свой" : Visuals.SKIES[cfg.sky],
              d -> {
                cfg.customSky = false;
                cfg.sky = cycle(cfg.sky, d, 0, 4);
              });
          flag("Свой цвет", cfg.customSky, () -> cfg.customSky = !cfg.customSky);
          number(
              "Красный",
              cfg.red,
              0,
              255,
              v -> {
                cfg.red = v;
                cfg.customSky = true;
              });
          number(
              "Зелёный",
              cfg.green,
              0,
              255,
              v -> {
                cfg.green = v;
                cfg.customSky = true;
              });
          number(
              "Синий",
              cfg.blue,
              0,
              255,
              v -> {
                cfg.blue = v;
                cfg.customSky = true;
              });
          number("Угол звёзд", cfg.starRotation, 0, 360, v -> cfg.starRotation = v);
          number(
              "Звёзды",
              cfg.stars == 0 ? "Авто" : cfg.stars * 10 + " %",
              cfg.stars,
              0,
              10,
              v -> cfg.stars = v);
        } else
          option(
              "Освещение", Visuals.LIGHTS[cfg.light], d -> cfg.light = cycle(cfg.light, d, 0, 4));
        number("Насыщенность", cfg.strength, 1, 10, v -> cfg.strength = v);
        option(
            "Сбросить",
            "По умолчанию",
            d -> {
              if (k.equals("sky")) {
                cfg.customSky = false;
                cfg.cloudHue = cfg.sky = cfg.stars = cfg.starRotation = 0;
                cfg.red = 108;
                cfg.green = 82;
                cfg.blue = 205;
              } else cfg.light = 0;
            });
      }
      case "cross" -> {
        option("Форма", SHAPES[cfg.cross], d -> cfg.cross = cycle(cfg.cross, d, 0, 4));
        number("Размер", cfg.size, 2, 9, v -> cfg.size = v);
        number("Зазор", cfg.gap, 0, 6, v -> cfg.gap = v);
        option(
            "Цвет",
            Config.TINTS[cfg.crossTint],
            d -> cfg.crossTint = cycle(cfg.crossTint, d, 0, 4));
        option(
            "Сбросить прицел",
            "По умолчанию",
            d -> {
              cfg.resetCross();
              flash("Прицел сброшен");
            });
      }
      case "styled" ->
          flag("Номера слотов", cfg.hotbarNumbers, () -> cfg.hotbarNumbers = !cfg.hotbarNumbers);
      case "zl_CHUNKS" ->
          number(
              "Появление", cfg.fadeTime * 100 + " мс", cfg.fadeTime, 1, 20, v -> cfg.fadeTime = v);
      case "zl_TIMER" -> number("Секунды", cfg.timerSeconds, 5, 600, v -> cfg.timerSeconds = v);
      case "zl_COMMAND" -> {
        option(
            "Вставить команду",
            Views.stream() ? "Скрыто" : cfg.draft,
            d -> {
              String clip = minecraft.keyboardHandler.getClipboard().strip();
              if (Logic.isDraft(clip)) {
                cfg.draft = clip;
                flash("Черновик сохранён");
              } else flash("Скопируйте команду от / до 256 символов");
            });
        option("Очистить", "/help", d -> cfg.draft = "/help");
      }
      case "zl_RECALL" ->
          number(
              "Длина клипа",
              cfg.clipSeconds + " с",
              cfg.clipSeconds,
              10,
              180,
              v -> cfg.clipSeconds = v);
      case "zl_FREE" ->
          number(
              "Расстояние",
              cfg.orbitDistance + " м",
              cfg.orbitDistance,
              1,
              7,
              v -> cfg.orbitDistance = v);
      case "zl_FLASH" -> colors("Цвет попадания", cfg.hitColor, v -> cfg.hitColor = v);
      case "zl_BODY" -> number("Амплитуда", cfg.bodyMotion, 1, 10, v -> cfg.bodyMotion = v);
      case "zl_ZOOM" -> {
        number("Плавность", cfg.zoomSpeed, 1, 10, v -> cfg.zoomSpeed = v);
        number("Приближение", cfg.zoomFactor + "×", cfg.zoomFactor, 2, 12, v -> cfg.zoomFactor = v);
      }
      case "zl_ASPECT" ->
          number("Ширина", cfg.aspect + " %", cfg.aspect, 65, 155, v -> cfg.aspect = v);
      case "zl_HAT" -> {
        colors("Тема шляпы", cfg.hatTheme, v -> cfg.hatTheme = v);
        number("Радиус", cfg.hatSize, 4, 12, v -> cfg.hatSize = v);
      }
      case "zl_HITBOX" -> {
        colors("Тема хитбокса", cfg.hitboxTheme, v -> cfg.hitboxTheme = v);
        flag("Только игроки", cfg.playersOnly, () -> cfg.playersOnly = !cfg.playersOnly);
        number("Дальность", cfg.hitboxRange, 3, 48, v -> cfg.hitboxRange = v);
      }
      case "zl_REGION" ->
          number(
              "Радиус",
              cfg.regionSize == 0 ? "Чанк" : cfg.regionSize + " м",
              cfg.regionSize,
              0,
              32,
              v -> cfg.regionSize = v);
      case "zl_DUMMY" ->
          number(
              "Возрождение", cfg.dummyDelay + " с", cfg.dummyDelay, 1, 10, v -> cfg.dummyDelay = v);
      case "zl_GUARD" ->
          number("Время боя", cfg.guardTime + " с", cfg.guardTime, 3, 60, v -> cfg.guardTime = v);
      case "zl_BUBBLES", "zl_KILL", "zl_DEATH", "zl_JUMP", "zl_PLACE" ->
          colors("Тема вспышек", cfg.hitTheme, v -> cfg.hitTheme = v);
      case "zl_HANDS" -> number("Покачивание", cfg.armSway, 1, 10, v -> cfg.armSway = v);
      case "zl_FAST" -> number("Выбрать слот", cfg.fastSlot, 1, 9, v -> cfg.fastSlot = v);
      case "zl_SLOTS" -> {
        number("Первый слот", cfg.swapA, 1, 9, v -> cfg.swapA = v);
        number("Второй слот", cfg.swapB, 1, 9, v -> cfg.swapB = v);
      }
      case "zl_SAVE" -> number("Запас", cfg.saveLimit, 1, 60, v -> cfg.saveLimit = v);
      case "zl_LOCK" -> number("Слот", cfg.lockSlot, 1, 9, v -> cfg.lockSlot = v);
      case "zl_CLICK" ->
          number(
              "Интервал",
              cfg.repeatDelay + " т.",
              cfg.repeatDelay,
              2,
              20,
              v -> cfg.repeatDelay = v);
      case "zl_MODEL" ->
          option("Вид", cfg.model == 0 ? "Мини" : "Вверх ногами", d -> cfg.model = 1 - cfg.model);
      case "zl_SEASON" ->
          option(
              "Сезон",
              new String[] {"Весна", "Лето", "Осень", "Зима"}[cfg.season],
              d -> cfg.season = cycle(cfg.season, d, 0, 3));
      case "zl_SCORE" ->
          number(
              "Масштаб", cfg.scoreScale + " %", cfg.scoreScale, 60, 120, v -> cfg.scoreScale = v);
      case "tileTNT" -> number("Дальность", cfg.tntRange, 5, 64, v -> cfg.tntRange = v);
      case "zl_OUTLINE" -> {
        option(
            "Эффект",
            BlockGlow.STYLES[cfg.outlineMode],
            d -> cfg.outlineMode = cycle(cfg.outlineMode, d, 0, BlockGlow.STYLES.length - 1));
        number("Толщина", cfg.outlineSize, 1, 10, v -> cfg.outlineSize = v);
        number("Скорость", cfg.outlineSpeed, 0, 10, v -> cfg.outlineSpeed = v);
        number("Заливка", cfg.outlineFill + " %", cfg.outlineFill, 0, 60, v -> cfg.outlineFill = v);
        number("Сияние", cfg.outlineGlow, 1, 10, v -> cfg.outlineGlow = v);
        number(
            "Непрозрачность",
            cfg.outlineAlpha + " %",
            cfg.outlineAlpha,
            5,
            100,
            v -> cfg.outlineAlpha = v);
        flag("Дальние рёбра", cfg.outlineThrough, () -> cfg.outlineThrough = !cfg.outlineThrough);
        option(
            "Цвет темы",
            cfg.outlineColor == 0 ? "Как HUD" : Config.TINTS[cfg.outlineColor - 1],
            d -> cfg.outlineColor = cycle(cfg.outlineColor, d, 0, 5));
      }
      case "zl_AURA" -> {
        option(
            "Форма",
            new String[] {"Лотос", "Реактор", "Руны", "Луна"}[cfg.auraStyle],
            d -> cfg.auraStyle = cycle(cfg.auraStyle, d, 0, 3));
        colors("Тема ауры", cfg.auraTheme, v -> cfg.auraTheme = v);
        number("Радиус", cfg.auraRadius, 6, 22, v -> cfg.auraRadius = v);
        number("Скорость", cfg.auraSpeed, 0, 10, v -> cfg.auraSpeed = v);
      }
      case "zl_ORBIT" -> {
        colors("Тема орбит", cfg.orbitTheme, v -> cfg.orbitTheme = v);
        number("Количество", cfg.orbitCount, 1, 6, v -> cfg.orbitCount = v);
        number("Радиус", cfg.orbitSize / 10f + " м", cfg.orbitSize, 5, 18, v -> cfg.orbitSize = v);
        number("Скорость", cfg.orbitSpeed, 1, 10, v -> cfg.orbitSpeed = v);
      }
      case "zl_WINGS" -> {
        colors("Тема крыльев", cfg.wingsTheme, v -> cfg.wingsTheme = v);
        number("Размах", cfg.wingsSize, 5, 18, v -> cfg.wingsSize = v);
      }
      case "zl_STEPS" -> {
        colors("Тема следов", cfg.stepTheme, v -> cfg.stepTheme = v);
        number("Время", cfg.stepLife / 20f + " с", cfg.stepLife, 8, 80, v -> cfg.stepLife = v);
      }
      case "zl_SPARKS" -> {
        number("Длительность", cfg.sparkLife + " т.", cfg.sparkLife, 8, 36, v -> cfg.sparkLife = v);
        colors("Тема искр", cfg.sparkTheme, v -> cfg.sparkTheme = v);
        number("Количество", cfg.sparkCount, 4, 32, v -> cfg.sparkCount = v);
        number("Размер", cfg.sparkSize, 1, 10, v -> cfg.sparkSize = v);
      }
      case "zl_FOCUS" -> {
        colors("Тема кольца", cfg.focusTheme, v -> cfg.focusTheme = v);
        number("Радиус", cfg.focusSize, 5, 18, v -> cfg.focusSize = v);
      }
      case "zl_MARKER" -> {
        number("Размер", cfg.markerSize, 2, 9, v -> cfg.markerSize = v);
        number("Время", cfg.hitTime + " т.", cfg.hitTime, 4, 20, v -> cfg.hitTime = v);
      }
      case "zl_DAMAGE" ->
          number("Время", cfg.damageTime + " т.", cfg.damageTime, 8, 40, v -> cfg.damageTime = v);
      case "zl_CHIME" -> {
        option("Сигнал", Feedback.SOUNDS[cfg.chime], d -> cfg.chime = cycle(cfg.chime, d, 0, 6));
        number("Громкость", cfg.volume, 1, 10, v -> cfg.volume = v);
        option("Прослушать", "Играть", d -> Feedback.play(minecraft));
        flag("Отдельный крит", cfg.critSound, () -> cfg.critSound = !cfg.critSound);
        option("Звук крита", Feedback.SOUNDS[cfg.crit], d -> cfg.crit = cycle(cfg.crit, d, 0, 6));
        number("Громкость крита", cfg.critVol, 1, 10, v -> cfg.critVol = v);
        option("Пример крита", "Играть", d -> Feedback.play(minecraft, true));
        option("Свой звук", "Папка WAV", d -> HitAudio.folder());
        option("Импорт WAV", HitAudio.slot ? "Крит" : "Удар", d -> HitAudio.slot = !HitAudio.slot);
      }
      case "zl_DYNAMIC" -> number("Расширение", cfg.spread, 1, 8, v -> cfg.spread = v);
      case "zl_HEALTH" -> number("Порог", cfg.lowHp + " HP", cfg.lowHp, 2, 16, v -> cfg.lowHp = v);
      case "zl_HAND_R" -> {
        number("Вправо · X", cfg.rightX, -40, 40, v -> cfg.rightX = v);
        number("Вверх · Y", cfg.rightY, -30, 30, v -> cfg.rightY = v);
        number("Дальше · Z", -cfg.rightZ, -18, 80, v -> cfg.rightZ = -v);
        number("Размер", cfg.rightScale + " %", cfg.rightScale, 50, 150, v -> cfg.rightScale = v);
        number("Вращение", cfg.swingR + "°", cfg.swingR, -90, 90, x -> cfg.swingR = x);
        option(
            "Сбросить",
            "По умолчанию",
            d -> {
              cfg.rightX = cfg.rightY = cfg.rightZ = 0;
              cfg.rightScale = 100;
              cfg.swingR = 0;
            });
        reachPreset(cfg.rightZ, z -> cfg.rightZ = z);
      }
      case "zl_HAND_L" -> {
        number("Вправо · X", cfg.leftX, -40, 40, v -> cfg.leftX = v);
        number("Вверх · Y", cfg.leftY, -30, 30, v -> cfg.leftY = v);
        number("Дальше · Z", -cfg.leftZ, -18, 80, v -> cfg.leftZ = -v);
        number("Размер", cfg.leftScale + " %", cfg.leftScale, 50, 150, v -> cfg.leftScale = v);
        number("Вращение", cfg.swingL + "°", cfg.swingL, -90, 90, x -> cfg.swingL = x);
        option(
            "Сбросить",
            "По умолчанию",
            d -> {
              cfg.leftX = cfg.leftY = cfg.leftZ = 0;
              cfg.leftScale = 100;
              cfg.swingL = 0;
            });
        reachPreset(cfg.leftZ, z -> cfg.leftZ = z);
      }
      case "zl_MOTION" -> {
        number("Скругление", cfg.hudRadius, 0, 10, v -> cfg.hudRadius = v);
        number("Скорость", cfg.motionSpeed, 1, 10, v -> cfg.motionSpeed = v);
        option(
            "Стиль панелей",
            new String[] {"Призма", "Графит", "Воздух"}[cfg.hudStyle],
            d -> cfg.hudStyle = cycle(cfg.hudStyle, d, 0, 2));
      }
      case "zl_NOTICES" ->
          number(
              "Время",
              cfg.noticeTime / 20f + " с",
              cfg.noticeTime,
              16,
              100,
              v -> cfg.noticeTime = v);
      case "zl_TOOLS" ->
          number("Прочность", cfg.toolAlert + " %", cfg.toolAlert, 1, 50, v -> cfg.toolAlert = v);
      case "zl_EXPIRY" ->
          number("За сколько", cfg.expireSec + " с", cfg.expireSec, 3, 30, v -> cfg.expireSec = v);
    }
    switch (k) {
      case "halo" -> texture(0, cfg.haloPattern, v -> cfg.haloPattern = v);
      case "rings" -> texture(0, cfg.ringsPattern, v -> cfg.ringsPattern = v);
      case "trail" -> texture(1, cfg.trailPattern, v -> cfg.trailPattern = v);
      case "zl_FOCUS" -> texture(0, cfg.focusPattern, v -> cfg.focusPattern = v);
      case "zl_WINGS" -> texture(2, cfg.wingsPattern, v -> cfg.wingsPattern = v);
      case "zl_STEPS" -> texture(1, cfg.stepsPattern, v -> cfg.stepsPattern = v);
      case "zl_JUMP" -> texture(1, cfg.jumpPattern, v -> cfg.jumpPattern = v);
      case "zl_SPARKS" -> texture(1, cfg.sparksPattern, v -> cfg.sparksPattern = v);
      case "zl_ORBIT" -> texture(1, cfg.orbitPattern, v -> cfg.orbitPattern = v);
      case "zl_KILL" -> texture(1, cfg.killPattern, v -> cfg.killPattern = v);
      case "zl_OUTLINE" -> texture(3, cfg.outlinePattern, v -> cfg.outlinePattern = v);
    }
    if (k.equals("zl_WINGS"))
      number("Скорость взмаха", cfg.flapSpeed, 0, 10, v -> cfg.flapSpeed = v);
    if (k.equals("halo")) number("Вращение узора", cfg.haloSpeed, 0, 10, v -> cfg.haloSpeed = v);
    if (k.equals("rings"))
      number("Вращение узора", cfg.textureSpeed, 0, 10, v -> cfg.textureSpeed = v);
  }

  private void settings() {
    controls.clear();
    expandedIndex = -1;
    if (expanded.isEmpty() || (tab == 12 && !searching())) return;
    for (int i = 0; i < rows.size(); i++)
      if (rows.get(i).name.equals(expanded)) {
        String key = rows.get(i).key;
        if (!key.isEmpty()) {
          expandedIndex = i;
          configure(key);
        }
        return;
      }
  }

  private int optionRows() {
    return expandedIndex < 0 ? 0 : controls.size() > 6 ? 2 : 1;
  }

  private int optionOffset(int j) {
    return j / 6 * STEP + j % 6 / 2 * 30;
  }

  private int visual(int i) {
    return i / 2 + (expandedIndex >= 0 && i / 2 > expandedIndex / 2 ? optionRows() : 0);
  }

  private int optionY() {
    return TOP + STEP * (expandedIndex / 2 + 1 - offset);
  }

  private void fold() {
    expanded = "";
    expandedIndex = -1;
    binding = "";
    controls.clear();
  }

  int moduleCount() {
    return rows.size();
  }

  int optionCount() {
    return controls.size();
  }

  private void open(int i) {
    var s = rows.get(i).name;
    boolean close = expanded.equals(s);
    fold();
    changed = System.nanoTime();
    if (!close) {
      touch(rows.get(i));
      expanded = s;
      settings();
      offset = Math.max(offset, i / 2 - 3 + optionRows());
    }
    update();
  }

  private int optionAt(double x, double y) {
    if (expandedIndex < 0 || y < TOP || y >= TOP + STEP * 4) return -1;
    for (int j = 0; j < controls.size(); j++)
      if (hit(x, y, LEFT + 10 + j % 2 * 350, optionY() + 6 + optionOffset(j), 335, 28)) return j;
    return -1;
  }

  private record Slider(int value, int low, int high, IntConsumer set) {
    float fraction() {
      return (value - low) / (float) (high - low);
    }
  }

  private Slider dragging;
  private int trackStart, slideIndex;

  private void slide(double x) {
    double t = Math.clamp((x - trackStart) / 96., 0, 1);
    dragging.set.accept(dragging.low + (int) Math.round(t * (dragging.high - dragging.low)));
  }

  private void finishDrag() {
    if (dragging != null && !cfg.save()) flash("Ошибка записи настроек");
    dragging = null;
  }

  @Override
  public boolean mouseDragged(
      net.minecraft.client.input.MouseButtonEvent click, double dx, double dy) {
    if (dragging == null) return super.mouseDragged(click, dx, dy);
    slide((click.x() - l) / zoom);
    return true;
  }

  @Override
  public boolean mouseReleased(net.minecraft.client.input.MouseButtonEvent click) {
    if (dragging == null) return super.mouseReleased(click);
    finishDrag();
    return true;
  }

  private void drawOptions(net.minecraft.client.gui.GuiGraphicsExtractor g, double x, double y) {
    int top = optionY();
    if (expandedIndex < 0 || top + (optionRows() - 1) * STEP < TOP || top >= TOP + 4 * STEP) return;
    int hot = optionAt(x, y);
    float ease =
        cfg.animations
            ? Math.min(
                1f, (System.nanoTime() - changed) * (.5f + cfg.menuSpeed * .10f) / 150000000f)
            : 1;
    var matrix = g.pose();
    matrix.pushMatrix();
    matrix.translate(0, top);
    matrix.scale(1f, .75f + .25f * ease);
    matrix.translate(0, -top);
    for (int row = 0; row < optionRows(); row++) {
      int y0 = top + row * STEP;
      if (y0 >= TOP && y0 < TOP + 4 * STEP) Face.round(g, LEFT, y0, 704, 99, 13, 0xff141929);
    }
    int pad = controls.size() <= 2 ? 47 : controls.size() <= 4 ? 67 : 97;
    if (pad < 97) {
      Face.icon(g, 6, LEFT + 16, top + pad + 5, 18, ACCENT);
      String hint =
          controls.size() == 1
              ? "Нажмите «Бинд», затем клавишу или боковую кнопку мыши"
              : "Точная настройка   •   ЛКМ увеличить, ПКМ уменьшить";
      label(g, Face.clip(hint, 635, 14, false), LEFT + 43, top + pad + 6, 14, false, MUTED);
    }
    if (optionRows() == 2 && top + STEP >= TOP && top + STEP < TOP + 4 * STEP) {
      String hint =
          switch (rows.get(expandedIndex).key) {
            case "zl_HAND_R", "zl_HAND_L" ->
                "Тяните «Дальше · Z» вправо. При перетаскивании видна рука в игре.";
            case "swing" ->
                "Пример покажет два взмаха без атаки. Темп меняет только движение руки.";
            default -> "";
          };
      if (!hint.isEmpty()) {
        Face.icon(g, 6, LEFT + 20, top + STEP + 53, 19, ACCENT);
        label(g, hint, LEFT + 49, top + STEP + 53, 15, false, MUTED);
      }
    }
    if (rows.get(expandedIndex).key.equals("zl_CHIME")
        && top + STEP >= TOP
        && top + STEP < TOP + 4 * STEP)
      label(
          g,
          "Выберите «Импорт WAV» и перетащите файл сюда. PCM 16 бит, до 3 секунд.",
          LEFT + 19,
          top + STEP + 72,
          14,
          false,
          MUTED);
    int pos = LEFT + expandedIndex % 2 * COL + 20;
    if (top > TOP) Face.round(g, pos, top - 16, 3, 20, 1, ACCENT);
    for (int j = 0; j < controls.size(); j++) {
      var control = controls.get(j);
      int xx = LEFT + 10 + j % 2 * 350, yy = top + 6 + optionOffset(j);
      if (yy < TOP || yy >= TOP + 4 * STEP) continue;
      Face.round(g, xx, yy, 335, 28, 8, j == hot ? 0xff343641 : 0xff21283b);
      label(
          g,
          Face.clip(control.name, control.range == null ? 162 : 135, 15, true),
          xx + 9,
          yy + 5,
          15,
          true,
          PAPER);
      if (control.name.equals("Текстура")) {
        if (patternFamily >= 0) {
          int family = patternFamily;
          int pick = java.util.Arrays.asList(Patterns.NAMES[family]).indexOf(control.value);

          if (family == 3) pick = Patterns.surface(pick, cfg.outlineMode);
          if (pick > 0)
            Patterns.preview(g, family * 4 + pick - 1, xx + 148, yy + 1, 26, cfg.tone(.07 * j));
        }
      }
      var range = control.range;
      if (range != null) {
        int n = Math.round(range.fraction() * 96);
        Face.round(g, xx + 151, yy + 12, 96, 4, 2, 0xff484f65);
        rect(g, xx + 151, yy + 12, n, 4, cfg.tone(.07 * j));
        Face.round(g, xx + 146 + n, yy + 9, 10, 10, 5, PAPER);
      }
      String value = Face.clip(control.value, range == null ? 155 : 70, 15, true);
      label(
          g,
          value,
          xx + 325 - Math.round(Face.measure(value, 15, true)),
          yy + 5,
          15,
          true,
          cfg.tone(.07 * j));
    }
    matrix.popMatrix();
  }

  @Override
  public void onFilesDrop(java.util.List<java.nio.file.Path> paths) {
    if (expandedIndex < 0 || !rows.get(expandedIndex).key.equals("zl_CHIME") || paths.size() != 1) {
      flash("Откройте настройки звука попадания и перенесите один WAV");
      return;
    }
    flash(HitAudio.install(paths.getFirst()));
  }

  Panel() {
    super(net.minecraft.network.chat.Component.literal("ZL Visuals"));
    tab = memory.last() % 32;
    group = selections.getOrDefault(tab, 0);
    restore();
  }

  @Override
  public boolean isPauseScreen() {
    return false;
  }

  @Override
  public void extractBackground(
      net.minecraft.client.gui.GuiGraphicsExtractor g, int x, int y, float dt) {
    if (Visuals.previewing() || handDrag()) return;
    g.fillGradient(0, 0, width, height, 0x81080f19, 0xad080e18);
  }

  void tab(int next) {
    if (next == 16) choose(7, 2);
    else choose(next, selections.getOrDefault(next, 0));
  }

  private void choose(int next, int filter) {
    finishDrag();
    remember();
    typing = naming = false;
    query = confirm = "";
    fold();
    tab = next;
    group = filter;
    if (Catalog.parent(next) == 5) navigation = next;
    opened = System.nanoTime();
    focus = -1;
    until = 0;
    restore();
    update();
  }

  private void jumpTo(String key) {
    var path = Catalog.locate(key, tab);
    choose(path.section(), path.group());
    for (int i = 0; i < rows.size(); i++)
      if (rows.get(i).key.equals(key)) {
        fold();
        open(i);
        focus = i;
        offset = Math.clamp(i / 2, 0, maxScroll());
        return;
      }
  }

  private void locate(Row r) {
    if (r.key.equals(Feature.CLOSET.key())) {
      tab(16);
      return;
    }
    choose(r.place.section(), r.place.group());
    for (int i = 0; i < rows.size(); i++) {
      var item = rows.get(i);
      if (!item.id.equals(r.id) || !item.name.equals(r.name)) continue;
      fold();
      if (!item.key.isEmpty()) open(i);
      focus = i;
      offset = Math.clamp(i / 2, 0, maxScroll());
      return;
    }
  }

  private void flash(String s) {
    notification = s;
    until = System.nanoTime() + 2100000000L;
  }

  private void toggle(String name, boolean value, String hint, Runnable f) {
    addRow(name, "", hint, value, d -> f.run());
  }

  private void row(String name, String value, String hint, IntConsumer act) {
    addRow(name, value, hint, null, act);
  }

  private void link(String name, String hint, Runnable act) {
    row(name, "→", hint, d -> act.run());
  }

  private int cycle(int v, int d, int lo, int hi) {
    return lo + Math.floorMod(v - lo + d, hi - lo + 1);
  }

  static float fit(int width, int height) {
    float full = Math.min(width * .92f / W, height * .91f / H);
    return full * Math.max(Math.min(1f, 292f / (full * W)), cfg.menuScale * .01f);
  }

  private void update() {

    zoom = fit(width, height);
    l = (width - W * zoom) / 2;
    t = (height - H * zoom) / 2;
    rows.clear();

    source = tab;
    if (tab == 12 && !searching()) profileRows();
    else {
      int oldPage = page;
      // Preserve source-specific actions while routing each control to its canonical category.
      for (int origin : new int[] {0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 14, 15}) {
        if (!searching() && tab != 13 && !usesOrigin(origin)) continue;
        source = origin;
        page = origin == tab ? oldPage : 0;
        populate(origin);
        if (origin == tab && !searching()) oldPage = page;
      }
      page = oldPage;
      if (searching()) {
        var q = Catalog.clean(query);
        var ranks = new java.util.IdentityHashMap<Row, Integer>();
        var seen = new java.util.HashSet<String>();
        rows.removeIf(
            r -> {
              if (!seen.add(r.name)) return true;
              int rank = Catalog.rank(q, r.id, r.name, optionsOf(r));
              ranks.put(r, rank);
              return rank > 4;
            });
        rows.sort(java.util.Comparator.comparingInt(ranks::get));
      } else if (tab == 13) {
        rows.removeIf(r -> r.key.isEmpty() || !personal(r, group));
        if (group == 3) {
          var recents = List.copyOf(recent);
          rows.sort(java.util.Comparator.comparingInt(r -> recents.indexOf(r.key)));
        }
      } else if (tab != 12) {
        rows.sort(java.util.Comparator.comparingInt(r -> r.place.order()));
      }
    }
    buildRail();
    if (!searching() && group != 0 && tab != 13) rows.removeIf(r -> r.place.group() != group);
    settings();
    if (focus >= rows.size()) focus = -1;
    offset = Math.clamp(offset, 0, maxScroll());
  }

  private boolean usesOrigin(int origin) {
    if (origin == tab) return true;
    return switch (tab) {
      case 1 -> origin == 7;
      case 2 -> origin == 6;
      case 3 -> origin == 1;
      case 7, 8 -> origin == 3;
      case 9 -> origin == 3 || origin == 7;
      default -> false;
    };
  }

  private boolean personal(Row r, int mode) {
    return switch (mode) {
      case 1 -> Boolean.TRUE.equals(r.toggle) || (r.key.equals("fps") && cfg.original != null);
      case 2 -> keys.containsKey(r.key) && !keys.get(r.key).isUnbound();
      case 3 -> recent.contains(r.key);
      default -> cfg.favorites.contains(r.name);
    };
  }

  private String optionsOf(Row r) {
    if (r.key.isEmpty()) return "";
    return searchOptions.computeIfAbsent(
        r.key,
        key -> {
          configure(key);
          StringBuilder b = new StringBuilder();
          for (var o : controls) if (!o.name.equals("Бинд")) b.append(o.name).append(' ');
          if (patternFamily >= 0)
            b.append(" текстуры ").append(String.join(" ", Patterns.NAMES[patternFamily]));
          if (key.equals("swing")) b.append(String.join(" ", HandPose.STYLES));
          if (key.equals("zl_OUTLINE")) b.append(String.join(" ", BlockGlow.STYLES));
          return Catalog.clean(b.toString());
        });
  }

  private int chipSelected() {
    if (Catalog.parent(tab) == 5)
      for (int i = 0; i < Catalog.PLACE_PAGES.length; i++)
        if (tab == Catalog.PLACE_PAGES[i]) return i;
    return group;
  }

  private void buildRail() {
    chips.clear();
    chipWidths.clear();
    if (searching()) return;
    if (tab == 13) chips.addAll(List.of(Catalog.PERSONAL));
    else if (Catalog.parent(tab) == 5) chips.addAll(List.of(Catalog.PLACES));
    else {
      var labels = Catalog.groups(tab);
      for (int i = 0; i < labels.size(); i++) {
        String title = labels.get(i);
        if (i == 0) title += "  " + rows.size();
        chips.add(title);
      }
    }
    for (var text : chips) chipWidths.add(Math.round(Face.measure(text, 15, true)) + 28);
  }

  private int chipAt(double x, double y) {
    int start = LEFT;
    for (int i = 0; i < chips.size(); i++) {
      int w = chipWidths.get(i);
      if (hit(x, y, start, 68, w, 33)) return i;
      start += w + 6;
    }
    return -1;
  }

  private void filter(int n) {
    if (n < 0 || n >= chips.size()) return;
    if (Catalog.parent(tab) == 5) tab(Catalog.PLACE_PAGES[n]);
    else choose(tab, n);
  }

  private void drawRail(net.minecraft.client.gui.GuiGraphicsExtractor g, double x, double y) {
    if (chips.isEmpty()) {
      String info =
          searching()
              ? "Нажмите на путь под названием, чтобы перейти в раздел"
              : tab == 12
                  ? "Выберите профиль или создайте новый в строке сверху"
                  : "Выберите готовую раскладку или откройте редактор HUD";
      label(g, info, LEFT, 76, 15, false, MUTED);
      return;
    }
    int start = LEFT, hot = chipAt(x, y);
    for (int i = 0; i < chips.size(); i++) {
      boolean active = i == chipSelected();
      int w = chipWidths.get(i);
      Face.round(g, start, 68, w, 33, 11, active ? ACCENT : hot == i ? 0xff313950 : 0xff1d2334);
      label(
          g, chips.get(i), start + 14, 75, 15, true, active ? DARK : hot == i ? PAPER : 0xffc5cde0);
      start += w + 6;
    }
  }

  private int maxScroll() {
    return Math.max(0, (rows.size() + 1) / 2 - 4 + optionRows());
  }

  private void populate(int tab) {
    switch (tab) {
      case 14 -> {
        link(
            "Арена",
            "Цель, броня, запасы, эффекты и нажатия клавиш",
            () -> preset(HudPresets.Style.ARENA));
        link(
            "Съёмка",
            "Только координаты и часы с лёгким фоном",
            () -> preset(HudPresets.Style.FILM));
        link("Полная", "22 виджета в исходных позициях", () -> preset(HudPresets.Style.FULL));
        link(
            "Вернуть",
            "Отменить последнее применение раскладки",
            () ->
                flash(
                    HudPresets.undo(cfg)
                        ? "Предыдущая раскладка восстановлена"
                        : "Нет сохранённой раскладки"));
        link(
            "Редактор HUD",
            "Изменить положение виджетов",
            () -> minecraft.gui.setScreen(new LayoutScreen(this)));

        link("Конфиги", "Сохранить текущую раскладку в профиле", () -> tab(12));
        link("Виджеты", "Настроить видимость и размер блоков", () -> tab(10));
      }
      case 0 -> {
        link(
            "Редактор HUD",
            "Перенос, масштаб и стыковка",
            () -> minecraft.gui.setScreen(new LayoutScreen(this)));
        row("Тема", themeName(), "Цвет меню, HUD и эффектов", this::theme);
        toggle(
            "Новый хотбар",
            cfg.styled,
            "Плавное выделение и номера слотов",
            () -> cfg.styled = !cfg.styled);
        toggle(
            "Шкалы состояния",
            cfg.gauges,
            "Здоровье и голод в цифрах",
            () -> cfg.gauges = !cfg.gauges);
        toggle(
            "Анимации меню",
            cfg.animations,
            "Размер, скорость и качество 4K",
            () -> cfg.animations = !cfg.animations);
        toggle(
            "Счётчик FPS",
            cfg.meter,
            "Частота кадров в строке статуса",
            () -> cfg.meter = !cfg.meter);
      }
      case 1 -> {
        row(
            "Прицел",
            SHAPES[cfg.cross],
            "Форма, зазор, цвет и сброс",
            d -> cfg.cross = cycle(cfg.cross, d, 0, 4));
        toggle(
            "Заряд атаки", cfg.charge, "Полоска готовности удара", () -> cfg.charge = !cfg.charge);
        toggle(
            "Панель цели",
            LayoutScreen.Part.TARGET.enabled(),
            "Здоровье, броня и расстояние",
            LayoutScreen.Part.TARGET::toggle);
        toggle(
            "Таймеры", cfg.timers, "Откаты и наблюдаемые эффекты", () -> cfg.timers = !cfg.timers);
      }
      case 2 -> {
        toggle("Авто-еда", cfg.eat, "Еда из хотбара с возвратом слота", () -> cfg.eat = !cfg.eat);
        toggle("Авто-зелье", cfg.potion, "Лечение и регенерация", () -> cfg.potion = !cfg.potion);
        toggle("Авто-рыбалка", cfg.fish, "С удочкой в руке у воды", () -> cfg.fish = !cfg.fish);
        toggle(
            "Авто-шифт",
            cfg.shift,
            "При падении на цель • "
                + minecraft.options.keyShift.getTranslatedKeyMessage().getString(),
            () -> cfg.shift = !cfg.shift);
        toggle("Автоспринт", cfg.sprint, "При движении вперёд", () -> cfg.sprint = !cfg.sprint);
        toggle(
            "Переподключение",
            cfg.reconnect,
            "Повторный вход при обрыве связи",
            () -> cfg.reconnect = !cfg.reconnect);
        toggle(
            "Подсказки еды",
            LayoutScreen.Part.MEAL.enabled(),
            "Насыщение от еды в руке",
            LayoutScreen.Part.MEAL::toggle);
      }
      case 3 -> {
        boolean on = minecraft.getResourcePackRepository().getSelectedIds().contains(PACK);
        toggle(
            "Объёмное оружие",
            on,
            "Мечи, копья и булава. Перезагрузит ресурсы",
            () -> {
              var manager = minecraft.getResourcePackRepository();
              if (on ? manager.removePack(PACK) : manager.addPack(PACK))
                minecraft.options.updateResourcePacks(manager);
              else flash("Набор оружия не найден");
            });
        toggle(
            "Слои скина",
            cfg.skin,
            "Добавляет объём одежде и головным уборам",
            () -> cfg.skin = !cfg.skin);
        toggle(
            "Убрать туман",
            cfg.noFog,
            "Сохраняет туман жидкостей, тьму и слепоту",
            () -> cfg.noFog = !cfg.noFog);
        toggle(
            "Скрыть огонь",
            cfg.noFire,
            "При горении останется предупреждение",
            () -> cfg.noFire = !cfg.noFire);
      }
      case 4 -> {
        toggle(
            "Сканер чанков",
            cfg.scan,
            "Только загруженные чанки. Учитывайте правила",
            ZL::toggleScan);
        if (!survey.results().isEmpty()) matches(survey.results(), false, 3);
      }
      case 5 -> {
        link(
            "Новая метка",
            "Введите название и координаты",
            () -> minecraft.gui.setScreen(new PinEditor(this)));
        if (nav.event != null)
          row(
              "Ивент",
              nav.event.point().xyz(),
              "Сохранить координаты текущего события",
              d -> {
                if (nav.event != null) nav.pin(nav.event);
              });
        else
          link(
              "Метка под прицелом",
              "Сохранить блок в прицеле или свою позицию",
              () -> {
                nav.manual(minecraft);
                flash("Метка сохранена");
              });
        toggle(
            "Показывать метку",
            cfg.markers,
            "Видимость навигации на экране",
            () -> cfg.markers = !cfg.markers);
        toggle(
            "Координаты ивентов",
            cfg.events,
            "Временные метки из чата",
            () -> {
              cfg.events = !cfg.events;
              nav.event = null;
            });
        matches(nav.pins(), true, 4);
      }
      case 6 -> {
        row(
            "Автоподбор FPS",
            perf.status(),
            "Цель FPS и лёгкие текстуры 8x",
            d -> perf.toggle(minecraft));
        link(
            "Назначить клавиши",
            "Найдите раздел ZL Visuals в управлении",
            () ->
                minecraft.gui.setScreen(
                    new net.minecraft.client.gui.screens.options.controls.KeyBindsScreen(
                        this, minecraft.options)));
        link(
            "Остановить помощников",
            "Выключает еду, рыбалку, зелья, шифт, автоспринт и поиск",
            () -> {
              stop(minecraft);
              flash("Помощники остановлены");
            });
        link("Сохранить и выйти", "Настройки сохраняются при каждом изменении", this::onClose);
      }
      case 7 -> {
        toggle(
            "След в F5",
            cfg.trail,
            "Три затухающие ленты за персонажем",
            () -> cfg.trail = !cfg.trail);
        toggle(
            "Круг прыжка", cfg.rings, "Двойная волна в точке отрыва", () -> cfg.rings = !cfg.rings);
        toggle("Нимб в F5", cfg.halo, "Светящийся обод над головой", () -> cfg.halo = !cfg.halo);
      }
      case 8 -> {
        row(
            "Удар",
            Visuals.SWINGS[cfg.swing],
            "12 взмахов и пример без атаки",
            d -> cfg.swing = cycle(cfg.swing, d, 0, HandPose.STYLES.length - 1));
      }
      case 9 -> {
        row(
            "Небо",
            cfg.customSky ? "Свой" : Visuals.SKIES[cfg.sky],
            "Палитра неба и яркость звёзд",
            d -> {
              cfg.customSky = false;
              cfg.sky = cycle(cfg.sky, d, 0, 4);
            });
        row(
            "Свет мира",
            Visuals.LIGHTS[cfg.light],
            "Оттенок дневного освещения",
            d -> cfg.light = cycle(cfg.light, d, 0, 4));
        toggle(
            "Атмосфера",
            cfg.ambient,
            "Лепестки, светлячки и звук",
            () -> cfg.ambient = !cfg.ambient);
      }
      case 10 -> {
        String[] hints = {
          "Логотип, FPS и задержка",
          "Экипировка и здоровье цели",
          "Расстояние и направление",
          "Оставшееся время предметов",
          "Позиция, скорость и направление",
          "Состояние четырёх частей брони",
          "Список включённых функций",
          "Активные эффекты и время",
          "Голод и насыщение от еды",
          "Нажатия клавиш движения",
          "График скорости за 5 секунд",
          "Местное время компьютера",
          "Содержимое 27 ячеек рюкзака",
          "Тотемы, жемчуг и яблоки",
          "Курс и стороны света",
          "Время в мире и пройденный путь",
          "Видимые игроки рядом",
          "Прочность предмета в руке",
          "Координаты в другом измерении",
          "Активные модули с биндом",
          "Ближайший видимый динамит",
          "Фоновая музыка Minecraft",
          "Блок, координаты и дистанция до прицела",
          "Уровни света неба и блоков под ногами",
          "Частота кадров за последние 6 секунд",
          "Сила выстрела при натяжении лука"
        };
        for (var p : LayoutScreen.Part.values()) {

          toggle(p.title + " HUD", p.enabled(), hints[p.ordinal()], p::toggle);
        }
      }
      case 11 -> {
        toggle(
            "Данжи и спавнеры",
            cfg.dungeons,
            "Показывает координаты самого блока",
            () -> {
              cfg.dungeons = !cfg.dungeons;
              survey.clear();
            });
        toggle(
            "Крепости Энда",
            cfg.forts,
            "Рамки портала, кирпичи, решётки, книги",
            () -> {
              cfg.forts = !cfg.forts;
              survey.clear();
            });
        toggle(
            "Деревни",
            cfg.villages,
            "Колокола, кровати и тропинки",
            () -> {
              cfg.villages = !cfg.villages;
              survey.clear();
            });
        toggle(
            "Руины порталов",
            cfg.portals,
            "Обсидиан, незерак, магма и золото",
            () -> {
              cfg.portals = !cfg.portals;
              survey.clear();
            });
        link("Вернуться к сканеру", "Настройки применяются сразу", () -> tab(4));
      }
    }
    for (var feature : Feature.values()) {
      if (feature.section != tab) continue;
      if (feature == Feature.CLOSET && !searching()) continue;
      if (feature == Feature.CLOSET) link(feature.title, feature.hint, () -> tab(16));
      else if (feature.action())
        link(
            feature.title,
            feature.hint,
            () -> {
              if (feature == Feature.SOUND
                  || feature == Feature.CLIP
                  || feature == Feature.MUSIC
                  || feature == Feature.TIMER) feature.toggle();
              else flash("Назначьте клавишу и нажмите её в игре");
            });
      else toggle(feature.title, feature.on(), feature.hint, feature::toggle);
    }
  }

  private void matches(List<Mark> data, boolean pinned, int count) {
    if (data.isEmpty()) return;
    dynamic = true;
    int pages = (data.size() + count - 1) / count;
    page = Math.min(page, pages - 1);
    for (int i = page * count; i < Math.min(data.size(), page * count + count); i++) {
      Mark m = data.get(i);
      String pos = m.point().xyz();
      int vertical = minecraft.player == null ? 0 : minecraft.player.getBlockY() - m.point().y();
      String elevation =
          vertical == 0 ? "" : (vertical > 0 ? "   ↓ " : "   ↑ ") + Math.abs(vertical);
      row(
          (nav.isActive(m) ? "◆ " : "") + m.label(),
          pos,
          pos + elevation + (pinned ? "   •   ПКМ удалить" : "   •   ЛКМ сохранить"),
          d -> {
            if (pinned && d < 0) {
              nav.delete(m);
              flash("Метка удалена");
            } else {
              nav.pin(m);
              flash("Выбрано   " + pos);
            }
          });
    }
    if (pages > 1)
      row(
          "Страница",
          (page + 1) + " / " + pages,
          "Листайте колёсиком мыши",
          d -> page = cycle(page, d, 0, pages - 1));
    dynamic = false;
  }

  private static boolean hit(double x, double y, int x0, int y0, int w, int h) {
    return x >= x0 && x < x0 + w && y >= y0 && y < y0 + h;
  }

  private int rowAt(double x, double y) {
    if (!hit(x, y, LEFT, TOP, COL * 2, STEP * 4)) return -1;
    int col = (int) (x - LEFT) / COL, row = (int) (y - TOP) / STEP;
    int slot = row + offset;
    if (expandedIndex >= 0 && slot > expandedIndex / 2) {
      if (slot <= expandedIndex / 2 + optionRows()) return -1;
      slot -= optionRows();
    }
    int i = slot * 2 + col;
    return i < rows.size() && hit(x, y, LEFT + col * COL, TOP + row * STEP, COL - 14, STEP - 8)
        ? i
        : -1;
  }

  private int tabAt(double x, double y) {
    for (int j = 0; j < NAV.length; j++) if (hit(x, y, 14, navY(j), 176, 31)) return NAV[j];
    return -1;
  }

  private boolean closeAt(double x, double y) {
    return hit(x, y, 908, 16, 36, 36);
  }

  private void click() {
    if (minecraft.player != null)
      minecraft.player.playSound(
          net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK.value(), .30f, 1.12f);
  }

  private void activate(int i, int dir) {
    if (i < 0 || i >= rows.size()) return;
    click();
    Row r = rows.get(i);
    touch(r);
    var feature = Feature.BY_KEY.get(r.key);
    if (feature == Feature.FAST
        || feature == Feature.SLOTS
        || feature == Feature.SWAP
        || feature == Feature.COMMAND) {
      if (!expanded.equals(r.name)) open(i);
      flash("Назначьте клавишу и нажмите её в игре");
      return;
    }
    r.action().accept(dir);
    if (!cfg.save()) flash("Ошибка записи настроек");
    update();
  }

  @Override
  public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent click, boolean dbl) {
    if (Visuals.previewing()) {
      Visuals.cancelPreview();
      return true;
    }
    finishDrag();
    update();
    double x = (click.x() - l) / zoom, y = (click.y() - t) / zoom;
    if (!binding.isEmpty()) {
      if (click.button() > 1)
        assign(com.mojang.blaze3d.platform.InputConstants.Type.MOUSE.getOrCreate(click.button()));
      else binding = "";
      return true;
    }
    if (hit(x, y, 477, 16, 112, 38)) {
      choose(13, 0);
      return true;
    }
    if (hit(x, y, 429, 16, 40, 38)) {
      choose(13, 3);
      return true;
    }
    if (hit(x, y, 381, 16, 40, 38)) {
      choose(13, 1);
      return true;
    }
    if (showThemes() && click.button() == 0) {
      int tile = Themes.tile(x - LEFT, y - 550);
      if (tile >= 0) {
        cfg.theme = tile;
        cfg.wave = true;
        click();
        cfg.save();
        update();
        return true;
      }
    }
    int pick = swatch(x, y);
    if (pick >= 0 && click.button() == 0) {
      choosePattern.accept(pick);
      click();
      cfg.save();
      update();
      return true;
    }
    int chip = chipAt(x, y);
    if (chip >= 0) {
      click();
      filter(chip);
      return true;
    }
    if (tab == 12 && !typing && !searching() && hit(x, y, 602, 16, 286, 38)) {
      naming = true;
      return true;
    }
    naming = false;
    int oi = optionAt(x, y);
    if (oi >= 0) {
      until = 0;
      var opt = controls.get(oi);
      trackStart = LEFT + 10 + oi % 2 * 350 + 151;
      if (click.button() == 0
          && x >= trackStart - 6
          && x <= trackStart + 102
          && (dragging = opt.range) != null) {
        slideIndex = oi;
        slide(x);
        return true;
      }
      opt.change.accept(click.button() == 1 ? -1 : 1);
      cfg.save();
      update();
      return true;
    }
    if (hit(x, y, 602, 16, 286, 38)) {
      beginSearch();
      if (x >= 851 || click.button() == 1) {
        clearSearch();
      }
      return true;
    }
    if (typing && query.isEmpty()) clearSearch();
    else typing = false;
    if (closeAt(x, y)) {
      onClose();
      return true;
    }
    int next = tabAt(x, y);
    if (next >= 0) {
      click();
      tab(next == 5 ? navigation : next);
      return true;
    }
    int row = rowAt(x, y);
    if (row >= 0 && click.button() <= 1) {
      focus = -1;
      Row item = rows.get(row);
      double at = y - TOP - STEP * (visual(row) - offset);
      if (!item.key.isEmpty() && click.button() == 1) {
        open(row);
        click();
        return true;
      }
      if ((searching() || tab == 13) && at >= 38 && at < 65) {
        click();
        locate(item);
        return true;
      }
      if (!item.key.isEmpty() && y >= TOP + STEP * (visual(row) - offset) + 65) {
        String name = rows.get(row).name;
        if (x - LEFT - row % 2 * COL >= COL - 53) {
          if (!cfg.favorites.add(name)) cfg.favorites.remove(name);
          if (expanded.equals(name) && tab == 13 && group == 0 && !searching()) fold();
          if (!cfg.save()) flash("Ошибка записи избранного");
          update();
          return true;
        }
        open(row);
        click();
        return true;
      }
      activate(row, click.button() == 1 ? -1 : 1);
      return true;
    }
    return super.mouseClicked(click, dbl);
  }

  @Override
  public boolean mouseScrolled(double x, double y, double dx, double dy) {
    update();
    if (dragging != null) return true;
    if (maxScroll() > 0) {
      offset = Math.clamp(offset + (dy < 0 ? 1 : -1), 0, maxScroll());
      focus = -1;
      return true;
    }
    if (query.isBlank() && (tab == 4 || tab == 5)) {
      int count = tab == 4 ? 3 : 4, n = tab == 4 ? survey.results().size() : nav.pins().size();
      page = Math.clamp(page + (dy < 0 ? 1 : -1), 0, Math.max(0, (n - 1) / count));
      return true;
    }
    return super.mouseScrolled(x, y, dx, dy);
  }

  @Override
  public boolean charTyped(net.minecraft.client.input.CharacterEvent c) {
    if (naming) {
      if (c.isAllowedChatCharacter()
          && draft.length() < 28
          && c.codepointAsString().matches("[\\p{L}\\p{N}_ -]")) draft += c.codepointAsString();
      return true;
    }
    if (!typing) return super.charTyped(c);
    if (c.isAllowedChatCharacter() && query.length() < 30) {
      query += c.codepointAsString();
      offset = 0;
      focus = -1;
      update();
    }
    return true;
  }

  @Override
  public boolean keyPressed(net.minecraft.client.input.KeyEvent key) {
    if (Visuals.previewing()) {
      Visuals.cancelPreview();
      return true;
    }
    if (!binding.isEmpty()) {
      if (key.key() == GLFW_KEY_ESCAPE) binding = "";
      else
        assign(
            key.key() == GLFW_KEY_DELETE || key.key() == GLFW_KEY_BACKSPACE
                ? com.mojang.blaze3d.platform.InputConstants.UNKNOWN
                : com.mojang.blaze3d.platform.InputConstants.getKey(key));
      return true;
    }
    if (key.key() == GLFW_KEY_F && (key.modifiers() & GLFW_MOD_CONTROL) != 0) {
      naming = false;
      beginSearch();
      return true;
    }
    if (naming) {
      if (key.key() == GLFW_KEY_ESCAPE) naming = false;
      if (key.key() == GLFW_KEY_ENTER) profile("new");
      if (key.key() == GLFW_KEY_BACKSPACE && !draft.isEmpty())
        draft = draft.substring(0, draft.length() - 1);
      return true;
    }

    if (key.key() == GLFW_KEY_V && typing && (key.modifiers() & GLFW_MOD_CONTROL) != 0) {
      query = minecraft.keyboardHandler.getClipboard().strip().lines().findFirst().orElse("");
      if (query.length() > 48) query = query.substring(0, 48);
      offset = 0;
      focus = -1;
      update();
      return true;
    }
    if (key.key() == GLFW_KEY_ESCAPE && (naming || typing || !query.isEmpty())) {
      clearSearch();
      return true;
    }
    if (typing) {
      if (key.key() == GLFW_KEY_BACKSPACE) {
        if (!query.isEmpty())
          query = query.substring(0, query.offsetByCodePoints(query.length(), -1));
        focus = -1;
        offset = 0;
        return true;
      }
      if (key.key() == GLFW_KEY_ENTER || key.key() == GLFW_KEY_DOWN) {
        typing = false;
        focus = rows.isEmpty() ? -1 : 0;
        return true;
      }
      if (key.key() != GLFW_KEY_TAB) return true;
    }
    if (keys.get("menu").matches(key)) {
      onClose();
      return true;
    }
    update();
    switch (key.key()) {
      case GLFW_KEY_ESCAPE -> {
        if (tab == 11) tab(4);
        else onClose();
      }
      case GLFW_KEY_TAB -> {
        int dir = (key.modifiers() & GLFW_MOD_SHIFT) != 0 ? -1 : 1;
        if (!chips.isEmpty() && (key.modifiers() & GLFW_MOD_CONTROL) != 0)
          filter(Math.floorMod(chipSelected() + dir, chips.size()));
        else {
          int next = Logic.adjacent(NAV, Catalog.parent(tab), dir);
          tab(next == 5 ? navigation : next);
        }
      }
      case GLFW_KEY_RIGHT -> {
        if (focus >= 0 && !rows.get(focus).key.isEmpty()) open(focus);
        else activate(focus, 1);
      }
      case GLFW_KEY_UP -> focus = focus <= 0 ? rows.size() - 1 : focus - 1;
      case GLFW_KEY_DOWN -> focus = rows.isEmpty() ? -1 : (focus + 1) % rows.size();
      case GLFW_KEY_LEFT -> activate(focus, -1);
      case GLFW_KEY_ENTER, GLFW_KEY_SPACE -> activate(focus, 1);
      default -> {
        return super.keyPressed(key);
      }
    }

    if (focus >= 0) offset = Math.clamp(offset, Math.max(0, visual(focus) - 3), visual(focus));
    return true;
  }

  private void label(
      net.minecraft.client.gui.GuiGraphicsExtractor g,
      String s,
      int x,
      int y,
      int size,
      boolean bold,
      int color) {
    Face.print(g, s, x, y, size, bold, color);
  }

  private void card(
      net.minecraft.client.gui.GuiGraphicsExtractor g, int i, int x, int y, boolean hot) {
    var item = rows.get(i);
    int ACCENT = cfg.tone((i % 2) * .24 + i / 2 * .08);
    int w = COL - 14, right = x + w - 18;
    if (i == expandedIndex)
      Face.round(g, x - 1, y - 1, w + 2, 101, 16, GlowMesh.alpha(ACCENT, .65));
    float highlight = smooth(highlights.getOrDefault(item.name, 0f), hot ? 1f : 0f);
    highlights.put(item.name, highlight);
    boolean live = Boolean.TRUE.equals(item.toggle);
    if (i != expandedIndex)
      Face.round(g, x - 1, y - 1, w + 2, 101, 16, live ? GlowMesh.alpha(ACCENT, .32) : 0xff282e3a);
    Face.round(g, x, y, w, 99, 15, SHADE);
    if (live || i == expandedIndex) Face.round(g, x, y, w, 99, 15, GlowMesh.alpha(ACCENT, .068));
    if (highlight > .015f) {
      Face.round(g, x, y, w, 99, 15, GlowMesh.alpha(ACCENT, .075 * highlight));
      int size = Math.round(36 * highlight);
      Face.round(g, x + 3, y + 48 - size / 2, 3, size, 1, GlowMesh.alpha(ACCENT, .86 * highlight));
    }
    int span = 46;
    if (item.toggle != null) {
      boolean on = item.toggle;
      if (on) Face.round(g, right - 47, y + 17, 50, 30, 15, 0x24000000 | (ACCENT & 0xffffff));
      Face.round(g, right - 44, y + 20, 44, 24, 12, on ? ACCENT : 0xff34343b);
      float goal = on ? 1 : 0;
      float anim = toggles.getOrDefault(item.name, goal);
      anim = smooth(anim, goal);
      toggles.put(item.name, anim);
      Face.round(
          g, right - 41 + Math.round(anim * 20), y + 23, 18, 18, 9, on ? 0xffffffff : 0xff98989f);
    } else if (item.value.equals("→")) {
      Face.round(g, right - 31, y + 16, 31, 31, 10, 0x20000000 | (ACCENT & 0xffffff));
      Face.icon(g, 13, right - 26, y + 21, 21, ACCENT);
    } else {
      String v = Face.clip(item.value, 132, 15, true);
      span = Math.round(Face.measure(v, 15, true)) + 20;
      Face.round(g, right - span, y + 17, span, 29, 9, 0x15000000 | (ACCENT & 0xffffff));
      label(g, v, right - span + 10, y + 23, 15, true, ACCENT);
    }
    int symbol = 6;
    for (int slot = 0; slot < NAV.length; slot++)
      if (NAV[slot] == Catalog.parent(item.place.section())) symbol = ICONS[slot];
    Face.round(g, x + 13, y + 12, 31, 31, 10, GlowMesh.alpha(ACCENT, .14));
    Face.icon(g, symbol, x + 18, y + 17, 21, ACCENT);
    int size = Face.measure(item.name, 17, true) > w - 75 - span ? 15 : 17;
    label(g, Face.clip(item.name, w - 75 - span, size, true), x + 53, y + 16, size, true, PAPER);
    boolean route = searching() || tab == 13;
    if (route) {
      Face.icon(g, 13, x + 15, y + 41, 19, ACCENT);
      String where = item.place.name().isEmpty() ? TABS[item.place.section()] : item.place.label();
      label(g, Face.clip(where, w - 57, 14, true), x + 39, y + 43, 14, true, hot ? PAPER : ACCENT);
    }
    if (!item.key.isEmpty()) {
      if (!route)
        label(g, Face.clip(item.hint, w - 36, 14, false), x + 18, y + 44, 14, false, MUTED);
      rect(g, x + 16, y + 65, w - 32, 1, 0x16ffffff);
      Face.round(g, x + 12, y + 68, 122, 25, 8, GlowMesh.alpha(ACCENT, hot ? .19 : .08));
      Face.icon(g, 6, x + 18, y + 70, 19, ACCENT);
      label(g, i == expandedIndex ? "Свернуть" : "Настройки", x + 44, y + 71, 14, true, ACCENT);
      star(g, right - 16, y + 73, cfg.favorites.contains(item.name));
      var k = keys.get(item.key);
      String value =
          k.isUnbound()
              ? "Бинд  ·  —"
              : Face.clip(k.getTranslatedKeyMessage().getString(), 128, 14, true);
      label(
          g,
          value,
          right - 34 - Math.round(Face.measure(value, 14, true)),
          y + 71,
          14,
          true,
          MUTED);
      return;
    }
    if (route) {
      label(g, Face.clip(item.hint, w - 36, 14, false), x + 18, y + 68, 14, false, MUTED);
      return;
    }
    String desc = item.hint;
    String first = Face.clip(desc, w - 36, 15, false);
    if (first.endsWith("…") && !first.equals(desc)) {
      int cut = first.lastIndexOf(' ');
      if (cut > 0) {
        label(g, desc.substring(0, cut), x + 18, y + 49, 15, false, MUTED);
        label(
            g,
            Face.clip(desc.substring(cut + 1), w - 36, 15, false),
            x + 18,
            y + 68,
            15,
            false,
            MUTED);
        return;
      }
    }
    label(g, first, x + 18, y + 54, 15, false, MUTED);
  }

  private boolean handDrag() {
    return dragging != null
        && (expanded.equals("Правая рука")
            || expanded.equals("Левая рука")
            || expanded.equals("Удар"));
  }

  @Override
  public void extractRenderState(
      net.minecraft.client.gui.GuiGraphicsExtractor g, int mx, int my, float dt) {
    update();
    ACCENT = cfg.accent();
    long now = System.nanoTime();
    elapsed = (now - lastFrame) * 1.e-9;
    lastFrame = now;
    double x = (mx - l) / zoom, y = (my - t) / zoom;
    int hover = rowAt(x, y);
    if (hover < 0) hover = focus;
    var m = g.pose();
    m.pushMatrix();
    float intro =
        cfg.animations
            ? Math.max(
                0, 1 - (System.nanoTime() - opened) * (.5f + cfg.menuSpeed * .10f) / 170000000f)
            : 0;
    m.translate(l, t);
    m.scale(zoom);
    if (Visuals.previewing() || handDrag() && slideIndex < controls.size()) {
      if (Visuals.previewing()) {
        Face.round(g, 272, 18, 420, 48, 14, 0xe6101726);
        label(
            g,
            Visuals.SWINGS[cfg.swing] + "   •   Нажмите для возврата",
            299,
            30,
            18,
            true,
            ACCENT);
      } else {
        Option o = controls.get(slideIndex);
        int start = trackStart - 151, yy = optionY() + 6 + optionOffset(slideIndex);
        Face.round(g, start - 7, yy - 7, 349, 42, 12, 0xf012192b);
        label(g, o.name, start + 7, yy + 4, 15, true, PAPER);
        Face.round(g, trackStart, yy + 12, 96, 4, 2, 0xff484f65);
        int n = Math.round(o.range.fraction() * 96);
        rect(g, trackStart, yy + 12, n, 4, ACCENT);
        Face.round(g, trackStart + n - 5, yy + 9, 10, 10, 5, PAPER);
        label(g, o.value, start + 267, yy + 5, 15, true, ACCENT);
      }
      m.popMatrix();
      return;
    }
    Face.round(g, -7, -3, W + 14, H + 15, 28, 0x40000000);
    Face.round(g, -2, -2, W + 4, H + 4, 23, GlowMesh.alpha(ACCENT, .38));
    Face.round(g, 0, 0, W, H, 21, DARK);
    Face.round(g, 0, 0, SIDE, H, 21, 0xff141923);
    rect(g, SIDE - 22, 0, 22, H, 0xff141923);
    rect(g, SIDE, 0, 1, H, 0xff26262a);
    drawRail(g, x, y);
    Lobby.mark(g, 19, 11, 45);
    label(g, "Visuals", 72, 17, 24, true, PAPER);
    Face.round(g, 157, 21, 33, 20, 7, GlowMesh.alpha(ACCENT, .14));
    label(g, "1.8", 164, 23, 12, true, ACCENT);
    label(g, "ИНТЕРФЕЙС", 24, 65, 13, true, SUB);
    label(g, "ИГРА", 24, 187, 13, true, SUB);
    label(g, "ВИЗУАЛ", 24, 341, 13, true, SUB);
    rect(g, 20, 496, 164, 1, 0xff30384c);
    for (int j = 0; j < 20; j++) rect(g, 22 + j * 8, 589, 8, 2, cfg.tone(j / 20.));
    for (int j = 0; j < NAV.length; j++) {
      int i = NAV[j], yy = navY(j);
      boolean sel = query.isBlank() && Catalog.parent(tab) == i;
      if (sel || tabAt(x, y) == i)
        Face.round(g, 14, yy, 176, 31, 10, sel ? 0x32000000 | (ACCENT & 0xffffff) : 0xff262939);
      if (sel) {
        indicator = indicator < 0 ? yy : smooth(indicator, yy);
        Face.round(g, 14, Math.round(indicator) + 7, 3, 19, 1, ACCENT);
      }
      int c = sel ? ACCENT : 0xffc7cede;
      Face.icon(g, ICONS[j], 26, yy + 5, 21, c);
      label(g, TABS[i], 54, yy + 6, 16, true, c);
    }
    Face.round(g, 477, 16, 112, 38, 12, tab == 13 ? 0xff343b50 : 0xff222738);
    star(g, 486, 28, true);
    label(g, "Избранное", 505, 26, 14, true, tab == 13 ? ACCENT : PAPER);
    label(g, query.isBlank() ? TABS[tab] : "Поиск  ·  " + rows.size(), LEFT, 21, 20, true, PAPER);
    for (int q = 0; q < 2; q++) {
      int xx = 381 + q * 48;
      boolean here = tab == 13 && group == (q == 0 ? 1 : 3);
      Face.round(
          g, xx, 16, 40, 38, 12, here || hit(x, y, xx, 16, 40, 38) ? 0xff354157 : 0xff202633);
      if (q == 0) {
        Face.round(g, xx + 8, 29, 24, 12, 6, ACCENT);
        Face.round(g, xx + 21, 31, 8, 8, 4, PAPER);
      } else {
        Face.round(g, xx + 10, 25, 20, 20, 10, PAPER);
        Face.round(g, xx + 12, 27, 16, 16, 8, DARK);
        rect(g, xx + 19, 29, 2, 7, PAPER);
        rect(g, xx + 19, 34, 6, 2, PAPER);
      }
    }
    if (tab == 1
        && query.isBlank()
        && chips.stream().mapToInt(s -> Math.round(Face.measure(s, 15, true)) + 34).sum() < 648) {
      Face.round(g, 897, 64, 42, 42, 12, 0xff24252c);
      m.pushMatrix();
      m.translate(918, 85);
      m.scale(2f);
      Overlay.reticle(g, 0, 0, null);
      m.popMatrix();
    }
    Face.round(g, 602, 16, 286, 38, 12, typing ? ACCENT : 0xff303746);
    Face.round(g, 603, 17, 284, 36, 11, 0xff151a24);
    Face.icon(g, 11, 614, 23, 23, typing ? ACCENT : SUB);
    String q = naming ? draft : query;
    while (Face.measure(q, 16, false) > 199) q = q.substring(1);
    label(
        g,
        naming
            ? (q.isEmpty() ? "Имя и Enter" : q + "|")
            : tab == 12 && !typing && !searching()
                ? "+ Новый конфиг"
                : typing ? q + "|" : q.isEmpty() ? "Поиск    Ctrl + F" : q,
        646,
        25,
        16,
        false,
        naming || typing || !query.isEmpty() ? PAPER : SUB);
    if (!query.isEmpty()) Face.icon(g, 12, 855, 24, 21, SUB);
    Face.icon(g, 12, 911, 20, 30, closeAt(x, y) ? ACCENT : MUTED);
    m.pushMatrix();
    m.translate(0, 14 * intro * intro);
    for (int i = 0; i < rows.size(); i++) {
      int line = visual(i) - offset;
      if (line >= 0 && line < 4) {
        int delay = Math.round((line * 3f + (i % 2) * 5 + 6) * intro * intro);
        card(g, i, LEFT + COL * (i % 2) + delay, TOP + STEP * line, hover == i);
      }
    }
    drawOptions(g, x, y);
    m.popMatrix();
    if (rows.isEmpty())
      label(
          g,
          tab == 13 && query.isBlank()
              ? switch (group) {
                case 1 -> "Нет включённых переключателей";
                case 2 -> "Назначьте клавишу в настройках модуля";
                case 3 -> "Здесь появятся последние открытые модули";
                default -> "Нажмите ромб рядом с биндом, чтобы добавить модуль";
              }
              : "Ничего не найдено. Попробуйте «прицел» или «zoom»",
          LEFT,
          TOP + 18,
          18,
          true,
          MUTED);
    if (maxScroll() > 0) {
      int th = Math.max(19, 418 * 4 / (maxScroll() + 4));
      Face.round(g, 949, TOP, 4, 418, 2, 0xff303035);
      Face.round(g, 949, TOP + (418 - th) * offset / maxScroll(), 4, th, 2, ACCENT);
    }
    rect(g, LEFT, 540, 704, 1, 0xff303036);
    if (showThemes()) {
      drawThemes(g, x, y);
      m.popMatrix();
      return;
    }
    if (paletteVisible()) {
      drawPalette(g, x, y);
      m.popMatrix();
      return;
    }
    boolean alert = query.isBlank() && (tab == 2 || tab == 4 || tab == 11);
    String info =
        alert
            ? "На FunTime эта сборка запрещена"
            : tab == 5
                ? "ЛКМ выбрать    •    ПКМ удалить"
                : "Tab   Разделы       Ctrl + Tab   Подгруппы       Ctrl + F   Поиск";
    if (!alert && hit(x, y, 381, 16, 40, 38)) info = "Включённые модули";
    if (!alert && hit(x, y, 429, 16, 40, 38)) info = "Недавно открытые модули";
    if (hover >= 0 && hover < rows.size() && !alert) {
      info = rows.get(hover).hint;
      if (!rows.get(hover).key.isEmpty()
          && x - LEFT - hover % 2 * COL >= COL - 53
          && y >= TOP + STEP * (visual(hover) - offset) + 65)
        info =
            cfg.favorites.contains(rows.get(hover).name)
                ? "Убрать из избранного"
                : "Добавить в избранное";
    }
    if (!binding.isEmpty()) info = "Нажмите клавишу   •   Delete снять   •   Esc отменить";
    if (naming) info = "Введите имя нового профиля и нажмите Enter";
    boolean flash = System.nanoTime() < until;
    if (flash) info = notification;
    label(g, Face.clip(info, 590, 14, false), LEFT, 562, 14, false, flash || alert ? WARN : MUTED);
    label(g, "ZL   /   1.8", 856, 561, 14, true, SUB);
    m.popMatrix();
  }
}
