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
    "Фильтры"
  };
  static final String[] SHAPES = {"Обычный", "Крест", "Точка", "Крест •", "Т-форма"};
  private static final int ACCENT = 0xffff832e, DARK = 0xff121215, SHADE = 0xff19191e;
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

  Panel() {
    super(Text.literal("ZL Visuals"));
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
    query = "";
    typing = false;
    offset = 0;
    tab = next;
    page = 0;
    focus = -1;
    until = 0;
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
    if (query.isBlank()) populate(tab);
    else {
      int oldPage = page;
      for (int i = 0; i < TABS.length; i++) populate(i);
      page = oldPage;
      var seen = new java.util.HashSet<String>();
      String q = query.strip().toLowerCase(java.util.Locale.ROOT);
      rows.removeIf(
          r -> !r.name.toLowerCase(java.util.Locale.ROOT).contains(q) || !seen.add(r.name));
    }
    if (focus >= rows.size()) focus = -1;
    offset = Math.clamp(offset, 0, maxScroll());
  }

  private int maxScroll() {
    return Math.max(0, (rows.size() + 1) / 2 - 4);
  }

  private void populate(int tab) {
    switch (tab) {
      case 0 -> {
        link(
            "Редактор HUD",
            "Перетащите блоки и меняйте масштаб колесом",
            () -> client.setScreen(new LayoutScreen(this)));
        toggle(
            "Панель цели",
            cfg.hud,
            "Здоровье, броня, расстояние и снаряжение",
            () -> cfg.hud = !cfg.hud);
        toggle(
            "Таймеры",
            cfg.timers,
            "Знак ≈ означает оценку по видимым действиям",
            () -> cfg.timers = !cfg.timers);
        toggle(
            "Подсказки еды",
            cfg.food,
            "Возьмите еду в руку, чтобы увидеть насыщение",
            () -> cfg.food = !cfg.food);
        toggle(
            "Координаты ивентов",
            cfg.events,
            "Из системного чата и строки над хотбаром",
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
        row(
            "Цвет интерфейса",
            cfg.wave ? "Перелив" : Config.TINTS[cfg.tint],
            "Цвет виджетов и подсветки в игре",
            d -> {
              cfg.wave = false;
              cfg.tint = cycle(cfg.tint, d, 0, Config.COLORS.length - 1);
            });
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
        row(
            "Цвет свечения",
            new String[] {"Спектр", "Лазурь", "Аметист", "Огонь", "Как HUD"}[cfg.palette],
            "Общая палитра трёх эффектов",
            d -> cfg.palette = cycle(cfg.palette, d, 0, 4));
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
          "Местное время компьютера"
        };
        for (var p : LayoutScreen.Part.values()) {
          var tile = p.tile();
          toggle(
              p.title + " HUD", !tile.hidden, hints[p.ordinal()], () -> tile.hidden = !tile.hidden);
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
    int i = (row + offset) * 2 + col;
    return i < rows.size() && hit(x, y, LEFT + col * COL, TOP + row * STEP, COL - 14, STEP - 14)
        ? i
        : -1;
  }

  private int tabAt(double x, double y) {
    return hit(x, y, 14, 78, 176, 11 * 41) ? (int) (y - 78) / 41 : -1;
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
    update();
    double x = (click.x() - l) / zoom, y = (click.y() - t) / zoom;
    typing = hit(x, y, 602, 16, 286, 38);
    if (typing) {
      if (x >= 851 || click.button() == 1) {
        query = "";
        offset = 0;
        focus = -1;
      }
      return true;
    }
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
      activate(row, click.button() == 1 ? -1 : 1);
      return true;
    }
    return super.mouseClicked(click, dbl);
  }

  @Override
  public boolean mouseScrolled(double x, double y, double dx, double dy) {
    update();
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
    if (key.key() == GLFW_KEY_F && (key.modifiers() & GLFW_MOD_CONTROL) != 0) {
      typing = true;
      return true;
    }
    if (key.key() == GLFW_KEY_ESCAPE && (typing || !query.isEmpty())) {
      typing = false;
      query = "";
      focus = -1;
      offset = 0;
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
              Math.floorMod(
                  (tab == 11 ? 4 : tab) + ((key.modifiers() & GLFW_MOD_SHIFT) != 0 ? -1 : 1), 11));
      case GLFW_KEY_UP -> focus = focus <= 0 ? rows.size() - 1 : focus - 1;
      case GLFW_KEY_DOWN -> focus = rows.isEmpty() ? -1 : (focus + 1) % rows.size();
      case GLFW_KEY_LEFT -> activate(focus, -1);
      case GLFW_KEY_RIGHT, GLFW_KEY_ENTER, GLFW_KEY_SPACE -> activate(focus, 1);
      default -> {
        return super.keyPressed(key);
      }
    }

    if (focus >= 0) offset = Math.clamp(offset, Math.max(0, focus / 2 - 3), focus / 2);
    return true;
  }

  private void label(DrawContext g, String s, int x, int y, int size, boolean bold, int color) {
    Face.print(g, s, x, y, size, bold, color);
  }

  private void card(DrawContext g, int i, int x, int y, boolean hot) {
    var item = rows.get(i);
    int w = COL - 14, right = x + w - 18;
    Face.round(g, x, y, w, 99, 15, hot ? 0xff29292f : SHADE);
    int span = 46;
    if (item.toggle != null) {
      boolean on = item.toggle;
      if (on) Face.round(g, right - 47, y + 17, 50, 30, 15, 0x24ff882c);
      Face.round(g, right - 44, y + 20, 44, 24, 12, on ? ACCENT : 0xff34343b);
      Face.round(g, right - (on ? 21 : 41), y + 23, 18, 18, 9, on ? 0xffffffff : 0xff98989f);
    } else if (item.value.equals("→")) {
      Face.round(g, right - 31, y + 16, 31, 31, 10, 0x20ff832e);
      Face.icon(g, 13, right - 26, y + 21, 21, ACCENT);
    } else {
      String v = Face.clip(item.value, 132, 15, true);
      span = Math.round(Face.measure(v, 15, true)) + 20;
      Face.round(g, right - span, y + 17, span, 29, 9, 0x15ff912f);
      label(g, v, right - span + 10, y + 23, 15, true, 0xffffa361);
    }
    label(g, Face.clip(item.name, w - 46 - span, 18, true), x + 18, y + 21, 18, true, PAPER);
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
    double x = (mx - l) / zoom, y = (my - t) / zoom;
    int hover = rowAt(x, y);
    if (hover < 0) hover = focus;
    var m = g.getMatrices();
    m.pushMatrix();
    m.translate(l, t);
    m.scale(zoom);
    Face.round(g, -7, -3, W + 14, H + 15, 28, 0x40000000);
    Face.round(g, -2, -2, W + 4, H + 4, 23, 0xff333337);
    Face.round(g, 0, 0, W, H, 21, DARK);
    Face.round(g, 0, 0, SIDE, H, 21, 0xff16161a);
    rect(g, SIDE - 22, 0, 22, H, 0xff16161a);
    rect(g, SIDE, 0, 1, H, 0xff26262a);
    rect(g, SIDE, 70, W - SIDE, 1, 0xff29292e);
    Face.round(g, 23, 18, 36, 36, 12, ACCENT);
    label(g, "ZL", 30, 24, 19, true, 0xff201a14);
    label(g, "Visuals", 69, 21, 23, true, PAPER);
    for (int i = 0; i < 11; i++) {
      int yy = 78 + 41 * i;
      boolean sel = query.isBlank() && (tab == 11 ? 4 : tab) == i;
      if (sel) {
        Face.round(g, 12, yy - 2, 180, 41, 14, 0x20ff832e);
        Face.round(g, 15, yy + 1, 174, 35, 11, ACCENT);
      } else if (tabAt(x, y) == i) Face.round(g, 15, yy + 1, 174, 35, 11, 0xff26262c);
      int c = sel ? 0xff251a11 : 0xffc1c1c9;
      Face.icon(g, i, 29, yy + 7, 23, c);
      label(g, TABS[i], 63, yy + 9, 16, true, c);
    }
    rect(g, 20, 540, 164, 1, 0xff303038);
    Face.round(g, 23, 553, 34, 34, 17, 0xff30251e);
    Face.icon(g, 14, 28, 558, 24, ACCENT);
    label(
        g,
        Face.clip(
            client.player == null ? "ZL" : client.player.getName().getString(), 117, 15, true),
        67,
        551,
        15,
        true,
        PAPER);
    label(g, "Fabric  •  1.21.11", 67, 572, 13, false, SUB);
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
    String q = query;
    while (Face.measure(q, 16, false) > 199) q = q.substring(1);
    label(
        g,
        typing ? q + "|" : q.isEmpty() ? "Поиск по настройкам" : q,
        646,
        25,
        16,
        false,
        typing || !query.isEmpty() ? PAPER : SUB);
    if (!query.isEmpty()) Face.icon(g, 12, 855, 24, 21, SUB);
    Face.icon(g, 12, 911, 20, 30, closeAt(x, y) ? ACCENT : MUTED);
    for (int i = offset * 2; i < Math.min(rows.size(), offset * 2 + 8); i++)
      card(g, i, LEFT + COL * (i % 2), TOP + STEP * (i / 2 - offset), hover == i);
    if (rows.isEmpty()) label(g, "Ничего не найдено", LEFT, TOP + 18, 18, true, MUTED);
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
    if (hover >= 0 && hover < rows.size() && !alert) info = rows.get(hover).hint;
    boolean flash = System.nanoTime() < until;
    if (flash) info = notification;
    label(g, Face.clip(info, 590, 14, false), LEFT, 562, 14, false, flash || alert ? WARN : MUTED);
    label(g, "ZL   /   1.2", 856, 561, 14, true, SUB);
    m.popMatrix();
  }
}
