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
  private static final int PANEL = 0xff121925,
      SIDE = 0xff0e1520,
      TILE = 0xff1a2535,
      OVER = 0xff26364a;

  private record Row(String name, String value, String hint, Boolean toggle, IntConsumer action) {}

  private final List<Row> rows = new ArrayList<>();
  private int tab, focus = -1, page, l, t, w, h, side, rw, rh, top, navH;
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
    w = Math.min(442, width - 12);
    h = Math.min(286, height - 12);
    l = (width - w) / 2;
    t = (height - h) / 2;
    side = Math.min(113, Math.max(85, w / 4));
    rw = w - side - 20;
    top = t + 34;
    navH = (h - 74) / 11;
    rows.clear();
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
            "Статичный цвет меню и HUD",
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
            "Выключает еду, рыбалку, зелья, шифт автоспринт и поиск",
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
    rh = Math.min(33, (h - 67) / Math.max(6, rows.size()));
    if (focus >= rows.size()) focus = -1;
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
    if (!hit(x, y, l + side + 10, top, rw, rh * rows.size())) return -1;
    return (int) (y - top) / rh;
  }

  private int tabAt(double x, double y) {
    if (!hit(x, y, l + 5, t + 40, side - 10, 11 * navH)) return -1;
    return (int) (y - t - 40) / navH;
  }

  private boolean closeAt(double x, double y) {
    return hit(x, y, l + w - 28, t + 7, 19, 18);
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
    double x = click.x(), y = click.y();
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
    if (tab == 4 || tab == 5) {
      int count = tab == 4 ? 3 : 4, n = tab == 4 ? survey.results().size() : nav.pins().size();
      page = Math.clamp(page + (dy < 0 ? 1 : -1), 0, Math.max(0, (n - 1) / count));
      return true;
    }
    return super.mouseScrolled(x, y, dx, dy);
  }

  @Override
  public boolean keyPressed(KeyInput key) {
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
      case GLFW_KEY_DOWN -> focus = (focus + 1) % rows.size();
      case GLFW_KEY_LEFT -> activate(focus, -1);
      case GLFW_KEY_RIGHT, GLFW_KEY_ENTER, GLFW_KEY_SPACE -> activate(focus, 1);
      default -> {
        return super.keyPressed(key);
      }
    }
    return true;
  }

  @Override
  public void render(DrawContext g, int mx, int my, float dt) {
    update();
    int a = cfg.accent(), x = l + side + 10, r = l + w, sel = tab == 11 ? 4 : tab;
    int hover = rowAt(mx, my);
    if (hover < 0) hover = focus;
    box(g, l - 2, t + 3, w + 4, h + 1, 0x52000000);
    box(g, l, t, w, h, PANEL);
    box(g, l, t, side, h, SIDE);
    rect(g, l + side - 1, t + 3, 1, h - 6, 0xff253244);
    logo(g, l + 11, t + 13, a);
    text(g, "VISUALS", l + 39, t + 16, PAPER);
    for (int i = 0; i < 11; i++) {
      int y = t + 40 + navH * i;
      boolean selected = sel == i;
      if (selected || tabAt(mx, my) == i)
        box(g, l + 6, y, side - 12, navH - 2, selected ? (a & 0xffffff) | 0x23000000 : TILE);
      if (selected) rect(g, l + 6, y + 5, 2, Math.max(3, navH - 10), a);
      int k = y + (navH - 10) / 2;
      icon(g, i, l + 14, k, selected ? a : SUB);
      text(g, TABS[i], l + 30, k, selected ? a : MUTED);
    }
    rect(g, l + 10, t + h - 31, side - 20, 1, 0xff273449);
    text(g, "v1.1", l + 12, t + h - 19, SUB);
    end(g, "1.21.11", l + side - 10, t + h - 19, MUTED);
    text(g, TABS[tab], x + 2, t + 13, PAPER);
    String tag =
        switch (tab) {
          case 2 -> "Помощники";
          case 4 -> "Найдено  " + survey.results().size();
          case 5 -> "Сохранено  " + nav.pins().size();
          case 6 -> client.getCurrentFps() + " FPS";
          default -> "";
        };
    end(g, tag, r - 38, t + 13, SUB);
    if (tab == 1) {
      box(g, r - 86, t + 3, 44, 28, 0xff263548);
      Overlay.reticle(g, r - 64, t + 17, null);
    }
    box(g, r - 28, t + 7, 19, 18, closeAt(mx, my) ? 0xff724050 : TILE);
    center(g, "×", r - 19, t + 12, PAPER);
    for (int i = 0; i < rows.size(); i++) {
      Row item = rows.get(i);
      int y = top + rh * i, yy = y + (rh - 11) / 2;
      box(g, x, y, rw, rh - 3, i == hover ? OVER : TILE);
      int right = x + rw - 9;
      int reserve = item.toggle != null ? 32 : width(item.value) + 13;
      if (item.toggle != null) {
        int py = yy - 2;
        box(g, right - 23, py, 23, 12, item.toggle ? a : 0xff42516a);
        box(g, right - (item.toggle ? 10 : 21), py + 2, 8, 8, item.toggle ? SIDE : PAPER);
      } else end(g, fit(item.value, rw - 42), right, yy, a);
      text(g, fit(item.name, rw - reserve - 16), x + 9, yy, i == hover ? 0xffffffff : PAPER);
    }
    if (tab == 4 && survey.results().isEmpty()) {
      center(
          g,
          cfg.scan ? "Поиск в загруженных чанках" : "Сканер выключен",
          x + rw / 2,
          top + rh * 4 + 10,
          SUB);
    }
    if (tab == 5 && nav.pins().isEmpty())
      center(g, "В этом мире ещё нет меток", x + rw / 2, top + rh * 3 + 13, SUB);
    if (tab == 6) {
      int yy = top + rh * 5 + 5;
      text(
          g, "Меню   " + keys.get("menu").getBoundKeyLocalizedText().getString(), x + 8, yy, MUTED);
      end(
          g,
          "Стоп   " + keys.get("stop").getBoundKeyLocalizedText().getString(),
          x + rw - 8,
          yy,
          MUTED);
    }
    String hint =
        switch (tab) {
          case 2, 4, 11 -> "На FunTime эта сборка запрещена";
          case 5 -> "ЛКМ выбрать    •    ПКМ удалить";
          case 6 -> "FPS зависит от мира и компьютера";
          default -> "ЛКМ вперёд    •    ПКМ назад    •    Tab";
        };
    int color = tab == 2 || tab == 4 || tab == 11 ? WARN : SUB;
    if (hover >= 0 && hover < rows.size()) {
      hint = rows.get(hover).hint;
      color = MUTED;
    }
    if (System.nanoTime() < until) {
      hint = notification;
      color = a;
    }
    rect(g, x, t + h - 28, rw, 1, 0xff283749);
    text(g, fit(hint, rw - 4), x + 2, t + h - 17, color);
  }

  private static void icon(DrawContext g, int which, int x, int y, int c) {
    switch (which) {
      case 7 -> center(g, "✦", x + 5, y, c);
      case 8 -> center(g, "⚔", x + 5, y, c);
      case 9 -> center(g, "☀", x + 5, y, c);
      case 10 -> {
        g.drawStrokedRectangle(x, y, 10, 9, c);
        rect(g, x + 2, y + 2, 2, 5, c);
        rect(g, x + 5, y + 2, 3, 2, c);
      }
      case 0 -> {
        g.drawStrokedRectangle(x, y, 10, 7, c);
        rect(g, x + 3, y + 8, 4, 1, c);
      }
      case 1 -> {
        g.drawStrokedRectangle(x + 1, y + 1, 7, 7, c);
        rect(g, x + 4, y - 1, 1, 4, c);
        rect(g, x + 4, y + 6, 1, 4, c);
        rect(g, x - 1, y + 4, 4, 1, c);
        rect(g, x + 6, y + 4, 4, 1, c);
      }
      case 2 -> {
        for (int i = 0; i < 5; i++) {
          rect(g, x + 4 - i, y + i, 5, 1, c);
          rect(g, x + 1 + i, y + 4 + i, 5, 1, c);
        }
      }
      case 3 -> {
        for (int i = -4; i <= 4; i++) {
          int n = Math.abs(i);
          rect(g, x + n, y + 4 + i, 9 - 2 * n, 1, c);
        }
        rect(g, x + 3, y + 3, 3, 3, SIDE);
      }
      case 4 -> {
        g.drawStrokedRectangle(x, y, 9, 9, c);
        rect(g, x + 2, y + 2, 5, 5, SIDE);
        rect(g, x + 4, y + 4, 5, 1, c);
        rect(g, x + 4, y, 1, 5, c);
      }
      case 5 -> {
        box(g, x + 1, y, 7, 7, c);
        rect(g, x + 3, y + 2, 3, 3, SIDE);
        rect(g, x + 4, y + 7, 1, 3, c);
      }
      case 6 -> {
        for (int i = 0; i < 3; i++) {
          rect(g, x, y + 1 + 3 * i, 10, 1, c);
          rect(g, x + (i == 1 ? 6 : 2), y + 3 * i, 2, 3, c);
        }
      }
    }
  }
}
