package ru.zlyka.visuals;

import static org.lwjgl.glfw.GLFW.*;
import static ru.zlyka.visuals.Ink.*;
import static ru.zlyka.visuals.ZL.*;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.option.KeybindsScreen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;

final class Panel extends Screen {
  private static final String[] TABS = {
    "Интерфейс",
    "Прицел",
    "Действия",
    "Облик",
    "Сканер",
    "Метки",
    "Система",
    "Сияние",
    "Руки",
    "Мир",
    "HUD",
    "Фильтры",
    "Конфиги",
    "Избранное",
    "Раскладки"
  };
  private static final int[] NAV = {0, 10, 1, 7, 8, 9, 3, 2, 4, 5, 6};

  private static int navY(int slot) {
    return Logic.navY(slot);
  }

  private static final Logic.MenuMemory memory = new Logic.MenuMemory();
  private static String lastProfile = "";
  private final List<Row> catalog = new ArrayList<>();

  private void remember() {
    memory.leave(tab, offset, page, expanded, !query.isEmpty() || typing);
    if (tab == 12) lastProfile = selected;
  }

  private void restore() {
    var pos = memory.position(tab);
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

  private void star(DrawContext g, int x, int y, boolean active) {
    int color = active ? ACCENT : SUB;
    for (int j = 0; j < 7; j++) {
      int span = 1 + Math.min(j, 6 - j) * 2;
      rect(g, x + 7 - span, y + 2 * j, 2 * span, 2, color);
      if (!active && span >= 3) rect(g, x + 9 - span, y + 2 * j, 2 * span - 4, 2, SHADE);
    }
  }

  static final String[] SHAPES = {"Обычный", "Крест", "Точка", "Крест •", "Т-форма"};
  private int ACCENT;
  private static final int DARK = 0xf60c0e18, SHADE = 0xff191e2e;
  private static final int W = 964,
      H = 604,
      SIDE = 204,
      TOP = 90,
      STEP = 113,
      COL = 359,
      LEFT = 232;
  private float zoom, l, t;
  private int tab, focus = -1, page, offset;
  private boolean typing;
  private String query = "";

  private record Row(String name, String value, String hint, Boolean toggle, IntConsumer action) {}

  private final List<Row> rows = new ArrayList<>();

  private String notification = "";
  private long until;

  private final List<String> profiles = new ArrayList<>();
  private String selected = "", confirm = "", draft = "", expanded = "", binding = "";
  private boolean naming;
  private int expandedIndex = -1;
  private long opened = System.nanoTime(), changed = opened;
  private final java.util.Map<String, Float> toggles = new java.util.HashMap<>();

  private record Option(String name, String value, IntConsumer change) {}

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
          Profiles.load(selected, client);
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
    cfg.theme = cycle(cfg.theme, d, 0, 6);
  }

  private String themeName() {
    return cfg.wave ? Config.THEMES[cfg.theme] : Config.TINTS[cfg.tint];
  }

  private String keyFor(String name) {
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
      case "Форма" -> "cross";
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

  private void assign(net.minecraft.client.util.InputUtil.Key input) {
    var key = keys.get(binding);
    if (input != net.minecraft.client.util.InputUtil.UNKNOWN_KEY)
      for (var other : client.options.allKeys)
        if (other != key && other.getBoundKeyTranslationKey().equals(input.getTranslationKey())) {
          flash("Клавиша занята. Выберите другую или нажмите Esc");
          return;
        }
    key.setBoundKey(input);
    net.minecraft.client.option.KeyBinding.updateKeysByCode();
    client.options.write();
    binding = "";
    flash("Бинд сохранён");
  }

  private void option(String n, String value, IntConsumer f) {
    controls.add(new Option(n, value, f));
  }

  private void use(String... names) {
    for (var n : names)
      for (var r : catalog)
        if (r.name.equals(n)) {
          option(n, r.toggle == null ? r.value : r.toggle ? "Вкл" : "Выкл", r.action);
          break;
        }
  }

  private String palette(int n) {
    return n == 0 ? "Как HUD" : Config.THEMES[n - 1];
  }

  private void settings() {
    controls.clear();
    expandedIndex = -1;
    if (expanded.isEmpty() || tab == 12) return;
    for (int i = 0; i < rows.size(); i++)
      if (rows.get(i).name.equals(expanded)) {
        expandedIndex = i;
        break;
      }
    if (expandedIndex < 0) return;
    String k = keyFor(expanded);
    if (k.isEmpty()) return;
    var key = keys.get(k);
    option(
        "Бинд",
        binding.equals(k)
            ? "Нажмите клавишу"
            : key.isUnbound() ? "Назначить" : key.getBoundKeyLocalizedText().getString(),
        d -> binding = k);
    if (k.startsWith("tile")) {
      var tile = cfg.tile(k.substring(4));
      option("Размер", tile.scale + " %", d -> tile.scale = cycle(tile.scale, 5 * d, 60, 150));
      option(
          "Непрозрачность",
          tile.opacity + " %",
          d -> tile.opacity = cycle(tile.opacity, 5 * d, 25, 100));
      option("Группа", tile.group.isEmpty() ? "Нет" : "Отсоединить", d -> tile.group = "");
    }
    if (k.equals("trail"))
      option(
          "Яркость следа",
          cfg.trailGlow * 10 + " %",
          d -> cfg.trailGlow = cycle(cfg.trailGlow, d, 1, 10));
    if (k.equals("halo"))
      option(
          "Яркость нимба",
          cfg.haloGlow * 10 + " %",
          d -> cfg.haloGlow = cycle(cfg.haloGlow, d, 1, 10));
    if (k.equals("rings"))
      option(
          "Яркость круга",
          cfg.ringGlow * 10 + " %",
          d -> cfg.ringGlow = cycle(cfg.ringGlow, d, 1, 10));
    switch (k) {
      case "hud", "tileTARGET" -> {
        option(
            "Удержание",
            cfg.targetTicks / 20f + " с",
            d -> cfg.targetTicks = Math.clamp(cfg.targetTicks + 2 * d, 10, 160));
        option(
            "След урона",
            cfg.damageTrail ? "Вкл" : "Выкл",
            d -> cfg.damageTrail = !cfg.damageTrail);
      }
      case "tilePOTIONS" ->
          option(
              "Иконки игры",
              cfg.keepIcons ? "Всегда" : "Авто",
              d -> cfg.keepIcons = !cfg.keepIcons);
      case "tileARMOR" -> {
        option(
            "Предупреждать",
            cfg.armorWarning ? "Да" : "Нет",
            d -> cfg.armorWarning = !cfg.armorWarning);
        option(
            "Прочность",
            cfg.warnPercent + " %",
            d -> cfg.warnPercent = Math.clamp(cfg.warnPercent + d, 5, 50));
      }
      case "halo" -> {
        option(
            "Тема нимба",
            palette(cfg.haloTheme),
            d -> cfg.haloTheme = cycle(cfg.haloTheme, d, 0, 7));
        option("Радиус", cfg.haloSize + " см", d -> cfg.haloSize = cycle(cfg.haloSize, d, 18, 65));
        option(
            "Высота",
            cfg.haloHeight + " см",
            d -> cfg.haloHeight = cycle(cfg.haloHeight, d, 12, 65));
      }
      case "trail" -> {
        option(
            "Тема следа",
            palette(cfg.trailTheme),
            d -> cfg.trailTheme = cycle(cfg.trailTheme, d, 0, 7));
        option(
            "Толщина", "" + cfg.trailWidth, d -> cfg.trailWidth = cycle(cfg.trailWidth, d, 2, 14));
        use("Длина следа");
      }
      case "rings" -> {
        option(
            "Тема круга",
            palette(cfg.ringTheme),
            d -> cfg.ringTheme = cycle(cfg.ringTheme, d, 0, 7));
        option(
            "Время",
            cfg.ringTime / 20.0 + " с",
            d -> cfg.ringTime = cycle(cfg.ringTime, d * 2, 10, 60));
        use("Радиус круга");
      }
      case "shift" ->
          option(
              "Заряд удара",
              cfg.shiftCharge + " %",
              d -> cfg.shiftCharge = cycle(cfg.shiftCharge, d * 5, 50, 100));
      case "fish" ->
          option(
              "Пауза заброса",
              cfg.rodPause + " т.",
              d -> cfg.rodPause = cycle(cfg.rodPause, d, 5, 40));
      case "snap", "editor" ->
          option(
              "Расстояние",
              cfg.magnetic + " px",
              d -> cfg.magnetic = cycle(cfg.magnetic, d, 2, 14));
      case "theme", "wave" ->
          option(
              "Скорость цвета",
              "" + cfg.waveSpeed,
              d -> cfg.waveSpeed = cycle(cfg.waveSpeed, d, 1, 10));
      case "eat" -> use("Порог голода");
      case "potion" -> use("Порог здоровья");
      case "reconnect" -> use("Задержка");
      case "scan" -> use("Радиус", "Фильтры");
      case "swing" -> use("Амплитуда");
      case "fps" -> use("Цель FPS");
      case "ambient" -> {
        option("Частицы", "" + cfg.density, d -> cfg.density = cycle(cfg.density, d, 1, 5));
        option("Звук", cfg.sounds ? "Вкл" : "Выкл", d -> cfg.sounds = !cfg.sounds);
      }
      case "sky", "light" -> use("Насыщенность", "Звёзды");
      case "cross" -> use("Размер", "Зазор", "Цвет", "Заряд атаки");
    }
  }

  private int visual(int i) {
    return i / 2 + (expandedIndex >= 0 && i / 2 > expandedIndex / 2 ? 1 : 0);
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

  private void open(int i) {
    var s = rows.get(i).name;
    boolean close = expanded.equals(s);
    fold();
    changed = System.nanoTime();
    if (!close) {
      expanded = s;
      settings();
      offset = Math.max(offset, i / 2 - 2);
    }
    update();
  }

  private int optionAt(double x, double y) {
    if (expandedIndex < 0 || y < TOP || y >= TOP + STEP * 4) return -1;
    for (int j = 0; j < controls.size(); j++)
      if (hit(x, y, LEFT + 10 + j % 2 * 350, optionY() + 6 + j / 2 * 30, 335, 28)) return j;
    return -1;
  }

  private record Slider(int value, int low, int high, IntConsumer set) {
    float fraction() {
      return (value - low) / (float) (high - low);
    }
  }

  private Slider slider(String name) {
    return switch (name) {
      case "Удержание" -> new Slider(cfg.targetTicks, 10, 160, v -> cfg.targetTicks = v);
      case "Прочность" -> new Slider(cfg.warnPercent, 5, 50, v -> cfg.warnPercent = v);
      case "Яркость следа" -> new Slider(cfg.trailGlow, 1, 10, v -> cfg.trailGlow = v);
      case "Яркость круга" -> new Slider(cfg.ringGlow, 1, 10, v -> cfg.ringGlow = v);
      case "Яркость нимба" -> new Slider(cfg.haloGlow, 1, 10, v -> cfg.haloGlow = v);
      case "Толщина" -> new Slider(cfg.trailWidth, 2, 14, v -> cfg.trailWidth = v);
      case "Высота" -> new Slider(cfg.haloHeight, 12, 65, v -> cfg.haloHeight = v);
      case "Радиус" ->
          keyFor(expanded).equals("halo")
              ? new Slider(cfg.haloSize, 18, 65, v -> cfg.haloSize = v)
              : new Slider(cfg.radius, 1, 8, v -> cfg.radius = v);
      case "Длина следа" -> new Slider(cfg.length, 6, 40, v -> cfg.length = v);
      case "Время" -> new Slider(cfg.ringTime, 10, 60, v -> cfg.ringTime = v);
      case "Радиус круга" -> new Slider(cfg.ringSize, 6, 30, v -> cfg.ringSize = v);
      case "Зазор" -> new Slider(cfg.gap, 0, 6, v -> cfg.gap = v);
      case "Скорость цвета" -> new Slider(cfg.waveSpeed, 1, 10, v -> cfg.waveSpeed = v);
      case "Амплитуда" -> new Slider(cfg.power, 1, 10, v -> cfg.power = v);
      case "Порог голода" -> new Slider(cfg.hunger, 2, 19, v -> cfg.hunger = v);
      case "Порог здоровья" -> new Slider(cfg.heal, 2, 19, v -> cfg.heal = v);
      case "Расстояние" -> new Slider(cfg.magnetic, 2, 14, v -> cfg.magnetic = v);
      case "Частицы" -> new Slider(cfg.density, 1, 5, v -> cfg.density = v);
      case "Заряд удара" -> new Slider(cfg.shiftCharge, 50, 100, v -> cfg.shiftCharge = v);
      case "Пауза заброса" -> new Slider(cfg.rodPause, 5, 40, v -> cfg.rodPause = v);
      case "Размер", "Непрозрачность" -> {
        String k = keyFor(expanded);
        if (!k.startsWith("tile")) yield new Slider(cfg.size, 2, 9, v -> cfg.size = v);
        var tile = cfg.tile(k.substring(4));
        yield name.equals("Размер")
            ? new Slider(tile.scale, 60, 150, v -> tile.scale = v)
            : new Slider(tile.opacity, 25, 100, v -> tile.opacity = v);
      }
      default -> null;
    };
  }

  private Slider dragging;
  private int trackStart;

  private void slide(double x) {
    double t = Math.clamp((x - trackStart) / 96., 0, 1);
    dragging.set.accept(dragging.low + (int) Math.round(t * (dragging.high - dragging.low)));
  }

  private void finishDrag() {
    if (dragging != null && !cfg.save()) flash("Ошибка записи настроек");
    dragging = null;
  }

  @Override
  public boolean mouseDragged(Click click, double dx, double dy) {
    if (dragging == null) return super.mouseDragged(click, dx, dy);
    slide((click.x() - l) / zoom);
    return true;
  }

  @Override
  public boolean mouseReleased(Click click) {
    if (dragging == null) return super.mouseReleased(click);
    finishDrag();
    return true;
  }

  private void drawOptions(DrawContext g, double x, double y) {
    int top = optionY();
    if (expandedIndex < 0 || top < TOP || top >= TOP + 4 * STEP) return;
    int hot = optionAt(x, y);
    float ease = cfg.animations ? Math.min(1f, (System.nanoTime() - changed) / 150000000f) : 1;
    var matrix = g.getMatrices();
    matrix.pushMatrix();
    matrix.translate(0, top);
    matrix.scale(1f, .75f + .25f * ease);
    matrix.translate(0, -top);
    Face.round(g, LEFT, top, 704, 99, 13, 0xff1a1b22);
    int pos = LEFT + expandedIndex % 2 * COL + 20;
    Face.round(g, pos, top - 16, 3, 20, 1, ACCENT);
    for (int j = 0; j < controls.size(); j++) {
      var control = controls.get(j);
      int xx = LEFT + 10 + j % 2 * 350, yy = top + 6 + j / 2 * 30;
      Face.round(g, xx, yy, 335, 28, 8, j == hot ? 0xff343641 : 0xff23242d);
      label(g, control.name, xx + 9, yy + 5, 15, true, PAPER);
      var range = slider(control.name);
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

  Panel() {
    super(Text.literal("ZL Visuals"));
    tab = memory.last();
    restore();
  }

  @Override
  public boolean shouldPause() {
    return false;
  }

  @Override
  public void renderBackground(DrawContext g, int x, int y, float dt) {
    g.fillGradient(0, 0, width, height, 0x81080f19, 0xad080e18);
  }

  private void tab(int next) {
    finishDrag();
    remember();
    query = "";
    typing = false;
    offset = 0;
    fold();
    naming = false;
    confirm = "";
    opened = System.nanoTime();
    tab = next;
    page = 0;
    focus = -1;
    until = 0;
    restore();
    update();
  }

  private void flash(String s) {
    notification = s;
    until = System.nanoTime() + 2100000000L;
  }

  private void toggle(String name, boolean value, String hint, Runnable f) {
    rows.add(new Row(name, "", hint, value, d -> f.run()));
  }

  private void row(String name, String value, String hint, IntConsumer act) {
    rows.add(new Row(name, value, hint, null, act));
  }

  private void link(String name, String hint, Runnable act) {
    row(name, "→", hint, d -> act.run());
  }

  private int cycle(int v, int d, int lo, int hi) {
    return lo + Math.floorMod(v - lo + d, hi - lo + 1);
  }

  private void update() {

    zoom = Math.min(Math.min(width * .92f / W, height * .91f / H), .72f);
    l = (width - W * zoom) / 2;
    t = (height - H * zoom) / 2;
    rows.clear();
    catalog.clear();
    if (tab == 12) profileRows();
    else if (query.isBlank() && tab != 13) populate(tab);
    else {
      int oldPage = page;
      for (int i = 0; i < 12; i++) populate(i);
      populate(14);
      page = oldPage;
      catalog.addAll(rows);
      var seen = new java.util.HashSet<String>();
      String q = query.strip().toLowerCase(java.util.Locale.ROOT);
      rows.removeIf(
          r ->
              (tab == 13 && q.isEmpty() && !cfg.favorites.contains(r.name))
                  || !r.name.toLowerCase(java.util.Locale.ROOT).contains(q)
                  || !seen.add(r.name));
    }
    if (catalog.isEmpty()) catalog.addAll(rows);
    settings();
    if (focus >= rows.size()) focus = -1;
    offset = Math.clamp(offset, 0, maxScroll());
  }

  private int maxScroll() {
    return Math.max(0, (rows.size() + 1) / 2 - 4 + (expandedIndex >= 0 ? 1 : 0));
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
        link("Полная", "Все 14 виджетов в исходных позициях", () -> preset(HudPresets.Style.FULL));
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
            () -> client.setScreen(new LayoutScreen(this)));
        toggle(
            "Скрывать пустые",
            cfg.cleanHud,
            "Эффекты и перезарядки без записей",
            () -> cfg.cleanHud = !cfg.cleanHud);
        link("Конфиги", "Сохранить текущую раскладку в профиле", () -> tab(12));
        link("Виджеты", "Настроить видимость и размер блоков", () -> tab(10));
      }
      case 0 -> {
        link(
            "Редактор HUD",
            "Перенос и масштаб виджетов",
            () -> client.setScreen(new LayoutScreen(this)));
        toggle(
            "Панель цели",
            cfg.hud,
            "Здоровье, броня, расстояние и снаряжение",
            () -> cfg.hud = !cfg.hud);
        link("Раскладки HUD", "Арена, съёмка, полная и отмена", () -> tab(14));
        toggle(
            "Таймеры",
            cfg.timers,
            "≈ означает оценку по действиям",
            () -> cfg.timers = !cfg.timers);
        toggle("Подсказки еды", cfg.food, "Насыщение от еды в руке", () -> cfg.food = !cfg.food);
        toggle(
            "Координаты ивентов",
            cfg.events,
            "Из чата и строки над хотбаром",
            () -> {
              cfg.events = !cfg.events;
              nav.event = null;
            });
        toggle(
            "Навигация",
            cfg.markers,
            "Направление, расстояние и высота метки",
            () -> cfg.markers = !cfg.markers);
        toggle(
            "Счётчик FPS",
            cfg.meter,
            "Частота кадров в левом верхнем углу",
            () -> cfg.meter = !cfg.meter);
        row("Тема", themeName(), "Цвет меню, виджетов и свечения", this::theme);
        toggle(
            "Анимации меню",
            cfg.animations,
            "Смена вкладок и движение переключателей",
            () -> cfg.animations = !cfg.animations);
      }
      case 1 -> {
        row(
            "Форма",
            SHAPES[cfg.cross],
            "Обычный прицел возвращает настройки игры",
            d -> cfg.cross = cycle(cfg.cross, d, 0, 4));
        row(
            "Размер",
            String.valueOf(cfg.size),
            "Длина линий или диаметр точки",
            d -> cfg.size = cycle(cfg.size, d, 2, 9));
        row(
            "Зазор",
            String.valueOf(cfg.gap),
            "Расстояние от центра до линий",
            d -> cfg.gap = cycle(cfg.gap, d, 0, 6));
        row(
            "Цвет",
            Config.TINTS[cfg.crossTint],
            "При наведении на цель прицел станет красным",
            d -> cfg.crossTint = cycle(cfg.crossTint, d, 0, Config.COLORS.length - 1));
        toggle(
            "Заряд атаки",
            cfg.charge,
            "Показывать заряд под прицелом",
            () -> cfg.charge = !cfg.charge);
        link(
            "Сбросить прицел",
            "Только форма, размер, зазор, цвет и заряд",
            () -> {
              cfg.resetCross();
              flash("Прицел сброшен");
            });
      }
      case 2 -> {
        toggle(
            "Авто-еда",
            cfg.eat,
            "Берёт еду из хотбара и возвращает слот",
            () -> cfg.eat = !cfg.eat);
        row(
            "Порог голода",
            cfg.hunger + " / 20",
            "Начать есть при указанном уровне или ниже",
            d -> cfg.hunger = cycle(cfg.hunger, d, 2, 19));
        toggle(
            "Авто-зелье",
            cfg.potion,
            "Питьевые зелья лечения и регенерации",
            () -> cfg.potion = !cfg.potion);
        row(
            "Порог здоровья",
            cfg.heal + " HP",
            "Срабатывает при нехватке здоровья",
            d -> cfg.heal = cycle(cfg.heal, d, 2, 19));
        toggle(
            "Авто-рыбалка",
            cfg.fish,
            "Держите удочку и смотрите на воду",
            () -> cfg.fish = !cfg.fish);
        toggle(
            "Авто-шифт",
            cfg.shift,
            "Приседание · "
                + client.options.sneakKey.getBoundKeyLocalizedText().getString()
                + " · при падении на цель",
            () -> cfg.shift = !cfg.shift);
        toggle(
            "Автоспринт",
            cfg.sprint,
            "При движении вперёд. Приседание в приоритете",
            () -> cfg.sprint = !cfg.sprint);
        toggle(
            "Переподключение",
            cfg.reconnect,
            "Одна попытка после обрыва соединения",
            () -> cfg.reconnect = !cfg.reconnect);
        row(
            "Задержка",
            cfg.retry + " с",
            "Выход в меню отменит повторный вход",
            d -> cfg.retry = cycle(cfg.retry / 5, d, 1, 12) * 5);
      }
      case 3 -> {
        boolean on = client.getResourcePackManager().getEnabledIds().contains(PACK);
        toggle(
            "Объёмное оружие",
            on,
            "Мечи, копья и булава. Перезагрузит ресурсы",
            () -> {
              var manager = client.getResourcePackManager();
              if (on ? manager.disable(PACK) : manager.enable(PACK))
                client.options.refreshResourcePacks(manager);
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
        toggle(
            "Атмосфера",
            cfg.ambient,
            "Днём лепестки, ночью светлячки и тихие звуки",
            () -> cfg.ambient = !cfg.ambient);
      }
      case 4 -> {
        toggle(
            "Сканер чанков",
            cfg.scan,
            "Только загруженные чанки. Учитывайте правила",
            ZL::toggleScan);
        row(
            "Радиус",
            cfg.radius + (cfg.radius == 1 ? " чанк" : cfg.radius < 5 ? " чанка" : " чанков"),
            "Радиус вокруг игрока в чанках",
            d -> {
              cfg.radius = cycle(cfg.radius, d, 1, 8);
              survey.clear();
            });
        link("Фильтры", "Выбрать структуры для поиска", () -> tab(11));
        row(
            "Проверить заново",
            survey.status(),
            "Очистить результаты и обновить поиск",
            d -> {
              if (cfg.scan) survey.clear();
              else toggleScan();
            });
        if (!survey.results().isEmpty()) matches(survey.results(), false, 3);
      }
      case 5 -> {
        link(
            "Новая метка",
            "Введите название и координаты",
            () -> client.setScreen(new PinEditor(this)));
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
                nav.manual(client);
                flash("Метка сохранена");
              });
        toggle(
            "Показывать метку",
            cfg.markers,
            "Видимость навигации на экране",
            () -> cfg.markers = !cfg.markers);
        matches(nav.pins(), true, 4);
      }
      case 6 -> {
        row(
            "Автоподбор FPS",
            perf.status(),
            "Выключение вернёт исходную графику",
            d -> perf.toggle(client));
        row(
            "Цель FPS",
            String.valueOf(Config.GOALS[cfg.target]),
            "Учитывает лимит кадров и вертикальную синхронизацию",
            d -> cfg.target = cycle(cfg.target, d, 0, Config.GOALS.length - 1));
        link(
            "Назначить клавиши",
            "Найдите раздел ZL Visuals в управлении",
            () -> client.setScreen(new KeybindsScreen(this, client.options)));
        link(
            "Остановить помощников",
            "Выключает еду, рыбалку, зелья, шифт, автоспринт и поиск",
            () -> {
              stop(client);
              flash("Помощники остановлены");
            });
        link("Сохранить и выйти", "Настройки сохраняются при каждом изменении", this::close);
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
        row("Тема эффектов", themeName(), "Свой цвет задаётся в настройках", this::theme);
        row(
            "Яркость",
            cfg.glow * 10 + "%",
            "Интенсивность свечения",
            d -> cfg.glow = cycle(cfg.glow, d, 1, 10));
        row(
            "Длина следа",
            cfg.length + " т.",
            "Длительность следа в тиках",
            d -> cfg.length = cycle(cfg.length, d * 2, 6, 40));
        row(
            "Радиус круга",
            cfg.ringSize / 10.0 + " м",
            "Размер волны под ногами",
            d -> cfg.ringSize = cycle(cfg.ringSize, d, 6, 30));
      }
      case 8 -> {
        row(
            "Удар",
            Visuals.SWINGS[cfg.swing],
            "Анимация предмета от первого лица",
            d -> cfg.swing = cycle(cfg.swing, d, 0, 4));
        row(
            "Амплитуда",
            cfg.power * 10 + "%",
            "Меняет движение, урон остаётся прежним",
            d -> cfg.power = cycle(cfg.power, d, 1, 10));
        row(
            "Правая · X",
            "" + cfg.rightX,
            "Влево / вправо",
            d -> cfg.rightX = cycle(cfg.rightX, d, -10, 10));
        row(
            "Правая · Y",
            "" + cfg.rightY,
            "Вниз / вверх",
            d -> cfg.rightY = cycle(cfg.rightY, d, -10, 10));
        row(
            "Правая · Z",
            "" + cfg.rightZ,
            "Дальше / ближе",
            d -> cfg.rightZ = cycle(cfg.rightZ, d, -10, 10));
        row(
            "Левая · X",
            "" + cfg.leftX,
            "Влево / вправо",
            d -> cfg.leftX = cycle(cfg.leftX, d, -10, 10));
        row(
            "Левая · Y",
            "" + cfg.leftY,
            "Вниз / вверх",
            d -> cfg.leftY = cycle(cfg.leftY, d, -10, 10));
        row(
            "Левая · Z",
            "" + cfg.leftZ,
            "Дальше / ближе",
            d -> cfg.leftZ = cycle(cfg.leftZ, d, -10, 10));
        link(
            "Вернуть положение",
            "Сбросить только смещения рук",
            () -> cfg.rightX = cfg.rightY = cfg.rightZ = cfg.leftX = cfg.leftY = cfg.leftZ = 0);
      }
      case 9 -> {
        row(
            "Небо",
            Visuals.SKIES[cfg.sky],
            "Палитра неба обычного мира",
            d -> cfg.sky = cycle(cfg.sky, d, 0, 4));
        row(
            "Свет мира",
            Visuals.LIGHTS[cfg.light],
            "Оттенок дневного освещения",
            d -> cfg.light = cycle(cfg.light, d, 0, 4));
        row(
            "Насыщенность",
            cfg.strength * 10 + "%",
            "Смешивание с цветами биома",
            d -> cfg.strength = cycle(cfg.strength, d, 1, 10));
        row(
            "Звёзды",
            cfg.stars == 0 ? "Авто" : cfg.stars * 10 + "%",
            "Яркость звёзд на небе",
            d -> cfg.stars = cycle(cfg.stars, d, 0, 10));
        toggle(
            "Атмосфера",
            cfg.ambient,
            "Лепестки и светлячки на открытом воздухе",
            () -> cfg.ambient = !cfg.ambient);
        row(
            "Частицы",
            "" + cfg.density,
            "Плотность атмосферных частиц",
            d -> cfg.density = cycle(cfg.density, d, 1, 5));
        toggle(
            "Звуки атмосферы",
            cfg.sounds,
            "Тихие звуки при включённой атмосфере",
            () -> cfg.sounds = !cfg.sounds);
        link(
            "Сбросить освещение",
            "Вернуть естественные цвета мира",
            () -> {
              cfg.sky = cfg.light = cfg.stars = 0;
              cfg.strength = 6;
            });
      }
      case 10 -> {
        link(
            "Редактор HUD",
            "Положение, размер, видимость каждого блока",
            () -> client.setScreen(new LayoutScreen(this)));
        toggle(
            "Новый хотбар",
            cfg.styled,
            "Тёмные ячейки и цветное выделение",
            () -> cfg.styled = !cfg.styled);
        toggle(
            "Шкалы состояния",
            cfg.gauges,
            "Здоровье и голод в цифрах",
            () -> cfg.gauges = !cfg.gauges);
        toggle(
            "Переливание",
            cfg.wave,
            "Анимированные акценты интерфейса",
            () -> cfg.wave = !cfg.wave);
        row(
            "Скорость цвета",
            "" + cfg.waveSpeed,
            "Скорость смены оттенков",
            d -> cfg.waveSpeed = cycle(cfg.waveSpeed, d, 1, 10));
        row(
            "Статичный цвет",
            Config.TINTS[cfg.tint],
            "Отключает переливание при выборе",
            d -> {
              cfg.wave = false;
              cfg.tint = cycle(cfg.tint, d, 0, 4);
            });
        link(
            "Бинды функций",
            "Раздел ZL Visuals в настройках клавиш",
            () -> client.setScreen(new KeybindsScreen(this, client.options)));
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
          "Тотемы, жемчуг и два вида золотых яблок"
        };
        for (var p : LayoutScreen.Part.values()) {
          var tile = p.tile();
          toggle(
              p.title + " HUD", !tile.hidden, hints[p.ordinal()], () -> tile.hidden = !tile.hidden);
        }
        toggle(
            "Стыковка",
            cfg.snap,
            "Присоединение блоков при переносе в чате",
            () -> cfg.snap = !cfg.snap);
        row("Тема", themeName(), "Цвет HUD и меню", this::theme);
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
  }

  private void matches(List<Mark> data, boolean pinned, int count) {
    if (data.isEmpty()) return;
    int pages = (data.size() + count - 1) / count;
    page = Math.min(page, pages - 1);
    for (int i = page * count; i < Math.min(data.size(), page * count + count); i++) {
      Mark m = data.get(i);
      String pos = m.point().xyz();
      int vertical = client.player == null ? 0 : client.player.getBlockY() - m.point().y();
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
  }

  private static boolean hit(double x, double y, int x0, int y0, int w, int h) {
    return x >= x0 && x < x0 + w && y >= y0 && y < y0 + h;
  }

  private int rowAt(double x, double y) {
    if (!hit(x, y, LEFT, TOP, COL * 2, STEP * 4)) return -1;
    int col = (int) (x - LEFT) / COL, row = (int) (y - TOP) / STEP;
    int slot = row + offset;
    if (expandedIndex >= 0 && slot == expandedIndex / 2 + 1) return -1;
    if (expandedIndex >= 0 && slot > expandedIndex / 2 + 1) slot--;
    int i = slot * 2 + col;
    return i < rows.size() && hit(x, y, LEFT + col * COL, TOP + row * STEP, COL - 14, STEP - 14)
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
    if (client.player != null)
      client.player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), .30f, 1.12f);
  }

  private void activate(int i, int dir) {
    if (i < 0 || i >= rows.size()) return;
    click();
    rows.get(i).action().accept(dir);
    if (!cfg.save()) flash("Ошибка записи настроек");
    update();
  }

  @Override
  public boolean mouseClicked(Click click, boolean dbl) {
    finishDrag();
    update();
    double x = (click.x() - l) / zoom, y = (click.y() - t) / zoom;
    if (!binding.isEmpty()) {
      if (click.button() > 1)
        assign(net.minecraft.client.util.InputUtil.Type.MOUSE.createFromCode(click.button()));
      else binding = "";
      return true;
    }
    if (hit(x, y, 477, 16, 112, 38)) {
      tab(13);
      return true;
    }
    if (hit(x, y, 14, 503, 176, 35)) {
      tab(14);
      return true;
    }
    if (hit(x, y, 10, 543, 184, 55)) {
      tab(12);
      return true;
    }
    if (tab == 12 && hit(x, y, 602, 16, 286, 38)) {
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
          && (dragging = slider(opt.name)) != null) {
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
      close();
      return true;
    }
    int next = tabAt(x, y);
    if (next >= 0) {
      click();
      tab(next);
      return true;
    }
    int row = rowAt(x, y);
    if (row >= 0 && click.button() <= 1) {
      focus = -1;
      if (tab != 12
          && !keyFor(rows.get(row).name).isEmpty()
          && y >= TOP + STEP * (visual(row) - offset) + 65) {
        String name = rows.get(row).name;
        if (x - LEFT - row % 2 * COL >= COL - 53) {
          if (!cfg.favorites.add(name)) cfg.favorites.remove(name);
          if (expanded.equals(name) && tab == 13) fold();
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
  public boolean charTyped(net.minecraft.client.input.CharInput c) {
    if (naming) {
      if (c.isValidChar() && draft.length() < 28 && c.asString().matches("[\\p{L}\\p{N}_ -]"))
        draft += c.asString();
      return true;
    }
    if (!typing) return super.charTyped(c);
    if (c.isValidChar() && query.length() < 30) {
      query += c.asString();
      offset = 0;
      focus = -1;
      update();
    }
    return true;
  }

  @Override
  public boolean keyPressed(KeyInput key) {
    if (!binding.isEmpty()) {
      if (key.key() == GLFW_KEY_ESCAPE) binding = "";
      else
        assign(
            key.key() == GLFW_KEY_DELETE || key.key() == GLFW_KEY_BACKSPACE
                ? net.minecraft.client.util.InputUtil.UNKNOWN_KEY
                : net.minecraft.client.util.InputUtil.fromKeyCode(key));
      return true;
    }
    if (naming) {
      if (key.key() == GLFW_KEY_ESCAPE) naming = false;
      if (key.key() == GLFW_KEY_ENTER) profile("new");
      if (key.key() == GLFW_KEY_BACKSPACE && !draft.isEmpty())
        draft = draft.substring(0, draft.length() - 1);
      return true;
    }
    if (key.key() == GLFW_KEY_F && (key.modifiers() & GLFW_MOD_CONTROL) != 0) {
      if (tab == 12) tab(0);
      beginSearch();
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
    if (keys.get("menu").matchesKey(key)) {
      close();
      return true;
    }
    update();
    switch (key.key()) {
      case GLFW_KEY_ESCAPE -> {
        if (tab == 11) tab(4);
        else close();
      }
      case GLFW_KEY_TAB ->
          tab(
              Logic.adjacent(
                  NAV, tab == 11 ? 4 : tab, (key.modifiers() & GLFW_MOD_SHIFT) != 0 ? -1 : 1));
      case GLFW_KEY_UP -> focus = focus <= 0 ? rows.size() - 1 : focus - 1;
      case GLFW_KEY_DOWN -> focus = rows.isEmpty() ? -1 : (focus + 1) % rows.size();
      case GLFW_KEY_LEFT -> activate(focus, -1);
      case GLFW_KEY_RIGHT, GLFW_KEY_ENTER, GLFW_KEY_SPACE -> activate(focus, 1);
      default -> {
        return super.keyPressed(key);
      }
    }

    if (focus >= 0) offset = Math.clamp(offset, Math.max(0, visual(focus) - 3), visual(focus));
    return true;
  }

  private void label(DrawContext g, String s, int x, int y, int size, boolean bold, int color) {
    Face.print(g, s, x, y, size, bold, color);
  }

  private void card(DrawContext g, int i, int x, int y, boolean hot) {
    var item = rows.get(i);
    int ACCENT = cfg.tone((i % 2) * .24 + i / 2 * .08);
    int w = COL - 14, right = x + w - 18;
    Face.round(g, x, y, w, 99, 15, hot ? 0xff282f44 : SHADE);
    int span = 46;
    if (item.toggle != null) {
      boolean on = item.toggle;
      if (on) Face.round(g, right - 47, y + 17, 50, 30, 15, 0x24000000 | (ACCENT & 0xffffff));
      Face.round(g, right - 44, y + 20, 44, 24, 12, on ? ACCENT : 0xff34343b);
      float goal = on ? 1 : 0;
      float anim = toggles.getOrDefault(item.name, goal);
      anim = cfg.animations ? anim + (goal - anim) * .30f : goal;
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
    label(g, Face.clip(item.name, w - 46 - span, 18, true), x + 18, y + 21, 18, true, PAPER);
    if (tab != 12 && !keyFor(item.name).isEmpty()) {
      label(g, Face.clip(item.hint, w - 36, 14, false), x + 18, y + 44, 14, false, MUTED);
      Face.round(g, x + 12, y + 67, w - 24, 26, 8, 0x0effffff);
      Face.icon(g, 6, x + 18, y + 70, 19, ACCENT);
      label(g, i == expandedIndex ? "Свернуть" : "Настройки", x + 44, y + 71, 14, true, ACCENT);
      star(g, right - 16, y + 73, cfg.favorites.contains(item.name));
      var k = keys.get(keyFor(item.name));
      String value =
          k.isUnbound()
              ? "Бинд  ·  —"
              : Face.clip(k.getBoundKeyLocalizedText().getString(), 128, 14, true);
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

  @Override
  public void render(DrawContext g, int mx, int my, float dt) {
    update();
    ACCENT = cfg.accent();
    double x = (mx - l) / zoom, y = (my - t) / zoom;
    int hover = rowAt(x, y);
    if (hover < 0) hover = focus;
    var m = g.getMatrices();
    m.pushMatrix();
    float intro = cfg.animations ? Math.max(0, 1 - (System.nanoTime() - opened) / 170000000f) : 0;
    m.translate(l, t);
    m.scale(zoom);
    Face.round(g, -7, -3, W + 14, H + 15, 28, 0x40000000);
    Face.round(g, -2, -2, W + 4, H + 4, 23, 0xff333337);
    Face.round(g, 0, 0, W, H, 21, DARK);
    Face.round(g, 0, 0, SIDE, H, 21, 0xfa121624);
    rect(g, SIDE - 22, 0, 22, H, 0xfa121624);
    rect(g, SIDE, 0, 1, H, 0xff26262a);
    rect(g, SIDE, 70, W - SIDE, 1, 0xff29292e);
    for (int j = 0; j < 88; j++) rect(g, LEFT + 8 * j, 69, 8, 2, cfg.tone(j / 88.));
    Face.round(g, 19, 14, 43, 38, 12, 0xff272d43);
    m.pushMatrix();
    m.translate(25, 24);
    m.scale(1.38f);
    Ink.logo(g, 0, 0, ACCENT);
    m.popMatrix();
    label(g, "Visuals", 72, 17, 24, true, PAPER);
    label(g, "ЭКРАН", 24, 65, 13, true, SUB);
    label(g, "ВИЗУАЛ", 24, 187, 13, true, SUB);
    label(g, "ИНСТРУМЕНТЫ", 24, 341, 13, true, SUB);
    for (int j = 0; j < NAV.length; j++) {
      int i = NAV[j], yy = navY(j);
      boolean sel = query.isBlank() && (tab == 11 ? 4 : tab) == i;
      if (sel || tabAt(x, y) == i)
        Face.round(g, 14, yy, 176, 31, 10, sel ? 0x32000000 | (ACCENT & 0xffffff) : 0xff262939);
      if (sel) Face.round(g, 14, yy + 7, 3, 19, 1, ACCENT);
      int c = sel ? ACCENT : 0xffc7cede;
      Face.icon(g, i, 29, yy + 6, 21, c);
      label(g, TABS[i], 63, yy + 6, 16, true, c);
    }
    Face.round(g, 15, 503, 174, 34, 10, tab == 14 ? ACCENT : 0xff252b3e);
    Face.icon(g, 10, 29, 509, 21, tab == 14 ? DARK : ACCENT);
    label(g, "Раскладки", 63, 510, 16, true, tab == 14 ? DARK : PAPER);
    Face.round(g, 477, 16, 112, 38, 12, tab == 13 ? 0xff343b50 : 0xff222738);
    star(g, 486, 28, true);
    label(g, "Избранное", 505, 26, 14, true, tab == 13 ? ACCENT : PAPER);
    rect(g, 20, 540, 164, 1, 0xff303038);
    Face.round(g, 15, 552, 174, 38, 10, tab == 12 ? ACCENT : 0xff252630);
    Face.icon(g, 14, 29, 559, 23, tab == 12 ? DARK : ACCENT);
    label(g, "Конфиги", 63, 561, 16, true, tab == 12 ? DARK : PAPER);
    label(g, query.isBlank() ? TABS[tab] : "Поиск  ·  " + rows.size(), LEFT, 21, 23, true, PAPER);
    if (tab == 1 && query.isBlank()) {
      Face.round(g, 408, 11, 58, 48, 12, 0xff24252c);
      m.pushMatrix();
      m.translate(437, 35);
      m.scale(2f);
      Overlay.reticle(g, 0, 0, null);
      m.popMatrix();
    }
    Face.round(g, 602, 16, 286, 38, 12, typing ? ACCENT : 0xff242429);
    Face.round(g, 603, 17, 284, 36, 11, 0xff1d1d22);
    Face.icon(g, 11, 614, 23, 23, typing ? ACCENT : SUB);
    String q = naming ? draft : query;
    while (Face.measure(q, 16, false) > 199) q = q.substring(1);
    label(
        g,
        naming
            ? (q.isEmpty() ? "Имя и Enter" : q + "|")
            : tab == 12
                ? "+ Новый конфиг"
                : typing ? q + "|" : q.isEmpty() ? "Поиск по настройкам" : q,
        646,
        25,
        16,
        false,
        naming || typing || !query.isEmpty() ? PAPER : SUB);
    if (!query.isEmpty()) Face.icon(g, 12, 855, 24, 21, SUB);
    Face.icon(g, 12, 911, 20, 30, closeAt(x, y) ? ACCENT : MUTED);
    m.pushMatrix();
    m.translate(0, 9 * intro * intro);
    for (int i = 0; i < rows.size(); i++) {
      int line = visual(i) - offset;
      if (line >= 0 && line < 4) card(g, i, LEFT + COL * (i % 2), TOP + STEP * line, hover == i);
    }
    drawOptions(g, x, y);
    m.popMatrix();
    if (rows.isEmpty())
      label(
          g,
          tab == 13 && query.isBlank()
              ? "Нажмите ромб рядом с биндом, чтобы добавить модуль"
              : "Ничего не найдено",
          LEFT,
          TOP + 18,
          18,
          true,
          MUTED);
    if (maxScroll() > 0) {
      int th = 436 * 4 / (maxScroll() + 4);
      Face.round(g, 949, TOP, 4, 436, 2, 0xff303035);
      Face.round(g, 949, TOP + (436 - th) * offset / maxScroll(), 4, th, 2, ACCENT);
    }
    rect(g, LEFT, 540, 704, 1, 0xff303036);
    boolean alert = query.isBlank() && (tab == 2 || tab == 4 || tab == 11);
    String info =
        alert
            ? "На FunTime эта сборка запрещена"
            : tab == 5
                ? "ЛКМ выбрать    •    ПКМ удалить"
                : "ЛКМ вперёд    •    ПКМ назад    •    Ctrl + F для поиска";
    if (hover >= 0 && hover < rows.size() && !alert) {
      info = rows.get(hover).hint;
      if (tab != 12
          && !keyFor(rows.get(hover).name).isEmpty()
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
    label(g, "ZL   /   1.4", 856, 561, 14, true, SUB);
    m.popMatrix();
  }
}
