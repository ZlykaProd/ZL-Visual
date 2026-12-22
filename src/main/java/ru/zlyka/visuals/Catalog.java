package ru.zlyka.visuals;

import java.util.*;

/** Stable IDs are the same ones used for key bindings and profile data. */
final class Catalog {
  private Catalog() {}

  static final String[] TITLES = {
    "Оформление", "Бой и прицел", "Помощники", "Камера", "Навигация", "Навигация", "Система",
        "Персонаж",
    "Руки и оружие", "Мир и блоки", "Виджеты HUD", "Навигация", "Конфиги", "Мои модули",
        "Раскладки", "Инвентарь"
  };
  static final int[] NAV = {0, 10, 14, 1, 2, 15, 5, 7, 8, 9, 3, 6, 12};
  static final String[] PLACES = {"Метки", "Сканер чанков", "Что искать"};
  static final int[] PLACE_PAGES = {5, 4, 11};
  static final String[] PERSONAL = {"Избранное", "Включены", "С клавишей", "Недавние"};
  static final int PERSONAL_TAB = 13;

  record Path(int section, int group, int order, String name) {
    String label() {
      return TITLES[section] + "  /  " + name;
    }
  }

  private static final Map<Integer, List<String>> GROUPS = new HashMap<>();
  private static final Map<String, Path> PATHS = new LinkedHashMap<>();
  private static final Map<String, String> SEARCH = new HashMap<>();

  private static void group(int id, String name, String keys) {
    var groups = GROUPS.computeIfAbsent(id, k -> new ArrayList<>(List.of("Все")));
    groups.add(name);
    for (String key : keys.split(" ")) {
      String token = key.equals(key.toUpperCase(Locale.ROOT)) ? "zl_" + key : key;
      if (PATHS.put(token, new Path(id, groups.size() - 1, PATHS.size(), name)) != null)
        throw new IllegalStateException(token);
    }
  }

  private static void synonyms(String key, String names) {
    SEARCH.put(key, clean(names));
  }

  static {
    group(0, "Тема и меню", "editor theme animations WINDOWS");
    group(0, "Игровой HUD", "MOTION NOTICES styled gauges meter SCORE");
    group(10, "Статус", "tileBRAND tileCLOCK tileSESSION tileGRAPH tilePOSITION tileKEYS");
    group(10, "Бой", "tileTARGET tileARMOR tilePOTIONS tileCOOLDOWNS tileTNT tileNEAR tileBOW");
    group(10, "Предметы", "tileBAG tileSUPPLIES tileHELD tileMEAL");
    group(10, "Навигация", "tileROUTE tileCOMPASS tilePORTAL tileINSPECT tileLIGHTS");
    group(10, "Прочее", "tileMODES tileBINDS tileMEDIA tileFRAMES");

    group(1, "Прицел", "cross charge DYNAMIC AIM MARKER");
    group(1, "Цель", "hud HP FOCUS HITBOX timers");
    group(1, "Попадания", "DAMAGE CHIME FLASH SPARKS BUBBLES KILL DEATH");
    group(1, "Защита", "HEALTH SHIELD GUARD KILLER");
    group(1, "Практика", "DUMMY FLIGHT PEARL");

    group(2, "Выживание", "eat potion fish food");
    group(2, "Движение", "sprint shift SAFE CLICK");
    group(2, "Оповещения", "TOOLS FULL EXPIRY TIMER");
    group(2, "Сервер", "reconnect COMMAND stop");
    group(15, "Слоты и броня", "SWAP FAST SLOTS LOCK");
    group(15, "Инструменты", "AUTO_TOOL REFILL SAVE EXP");
    group(15, "Предметы", "SCROLL SHULKER RARITY");
    group(7, "След и прыжок", "trail rings STEPS JUMP");
    group(7, "Гардероб", "halo WINGS AURA HAT ORBIT CAPE skin MODEL BODY CLOSET");
    group(8, "Положение рук", "HAND_R HAND_L HANDS");
    group(8, "Оружие", "swing weapon");
    group(9, "Блоки", "OUTLINE PLACE DROP CHUNKS");
    group(9, "Атмосфера", "ambient sky light SEASON SKYFX");
    group(9, "Видимость", "BRIGHT noFog noFire LAVA");
    group(3, "Обзор", "ZOOM FREE ASPECT");
    group(3, "Движение", "HURT FLOW");
    group(6, "Управление", "fps @keys TICK @close");
    group(6, "Запись и стрим", "RECALL CLIP STREAM");
    group(6, "Звук", "SOUND MUSIC");

    synonyms(
        "editor",
        "редактировать расположение переместить двигать перетаскивать чат худ hud editor привязка"
            + " группировка");
    synonyms(
        "theme", "радужный радуга цвета интерфейса палитра оформление theme rainbow client color");
    synonyms("zl_MOTION", "стиль панелей графит воздух призма анимации худ hud animation");
    synonyms("zl_WINDOWS", "tab таб анимации окон");
    synonyms("styled", "hotbar слоты хотбар");
    synonyms("gauges", "хп сердца здоровье голод hp");
    synonyms("meter", "фпс fps counter");
    synonyms("fps", "буст фпс оптимизация производительность fps booster auto settings");
    synonyms("zl_SCORE", "scoreboard скорборд");
    synonyms("tileBRAND", "watermark пинг логотип tps тпс fps фпс");
    synonyms("tilePOSITION", "xyz координаты bps");
    synonyms("tilePOTIONS", "potions баффы зелья эффекты");
    synonyms("tileCOOLDOWNS", "cooldowns кд откаты кулдауны");
    synonyms("tileKEYS", "keystrokes кнопки wasd cps");
    synonyms("tileBINDS", "бинды клавиши keybinds hotkeys");
    synonyms("tileBAG", "inventory рюкзак");
    synonyms("tileARMOR", "armor броня");
    synonyms("tileNEAR", "nearest near ближайшие игроки");
    synonyms("tileTARGET", "target hud таргет худ цель поворот головы портрет масштаб частей");
    synonyms("tileMEDIA tileFRAMES", "music музыка плеер");
    synonyms("tileTNT", "динамит tnt timer");
    synonyms("hud", "target hud таргет худ противник цель хп hp здоровье врага");
    synonyms("timers", "таймеры противника cooldowns кулдауны откаты эффекты");
    synonyms("cross", "crosshair cross hair прицел крестик сбросить сброс прицела");
    synonyms("zl_HITBOX", "fly hitbox хитбокс цвет границы");
    synonyms("zl_DUMMY", "fake player фейк тренировка бот");
    synonyms("zl_CHIME", "hit sound хитсаунд звук крита загрузить wav свой звук");
    synonyms("zl_MARKER", "hit marker");
    synonyms("zl_HP", "fly health хп hp");
    synonyms("zl_SHIELD", "shield status щит");
    synonyms("zl_GUARD", "kt save кт выход");
    synonyms("zl_AIM", "smart aim");
    synonyms("zl_FLIGHT", "pearl helper predictions жемчуг перл траектория");
    synonyms("zl_PEARL", "pearl helper эндер перл");
    synonyms("zl_BUBBLES", "hit bubbles");
    synonyms("zl_SPARKS", "hit particles частицы удара");
    synonyms("zl_FLASH", "hit color");
    synonyms("zl_KILL", "kill effect убийство");
    synonyms("zl_DEATH", "death aura");
    synonyms("zl_FOCUS", "targeting подсветка противника");
    synonyms("food", "appleskin apple skin насыщение");
    synonyms("shift", "auto shift авто приседание присесть крит криты");
    synonyms("sprint", "auto sprint авто спринт бег");
    synonyms("eat", "auto eat авто еда голод");
    synonyms("potion", "auto potion зелья");
    synonyms("fish", "auto fish рыба");
    synonyms("reconnect", "auto reconnect реконнект");
    synonyms("zl_SAFE", "safe walk край");
    synonyms("zl_CLICK", "tape mouse автокликер");
    synonyms("zl_COMMAND", "бинд команды binds");
    synonyms("zl_SWAP", "elytra swap элитры нагрудник");
    synonyms("zl_FAST", "fast swap слот");
    synonyms("zl_SLOTS", "slot swap");
    synonyms("zl_AUTO_TOOL", "auto tool автотул");
    synonyms("zl_REFILL", "auto refill");
    synonyms("zl_SAVE", "tool save прочность");
    synonyms("zl_SHULKER", "shulker scanner шалкер");
    synonyms("zl_LOCK", "lock slot");
    synonyms("zl_RARITY", "item color");
    synonyms("zl_EXP", "fast exp");
    synonyms("zl_SCROLL", "item scroller");
    synonyms("trail", "trails трейл следы сияние шлейф");
    synonyms("rings", "jump circles джамп круги прыжок");
    synonyms("halo", "halo сияние нимб ангел");
    synonyms("zl_JUMP", "jump particles частицы прыжок");
    synonyms("zl_AURA", "aura аура свечение персонажа");
    synonyms("animations", "масштаб меню размер меню 4к 4k разрешение");
    synonyms("zl_WINGS", "wings крылья");
    synonyms("zl_CAPE", "fly faces маска");
    synonyms("zl_HAT", "china hat шляпа");
    synonyms("zl_MODEL", "player mode размер игрока перевернуть");
    synonyms("zl_BODY", "player animations анимация игрока");
    synonyms("skin", "skin облик одежда");
    synonyms("swing", "swing animation свинг взмах анимация удара атака удар рукой просадка");
    synonyms("weapon", "оружие мечи булава копье модели ресурспак");
    for (String k : List.of("zl_HAND_R", "zl_HAND_L"))
      synonyms(
          k,
          "view model viewmodel положение рук руки отодвинуть руки ближе дальше расстояние"
              + " дистанция");
    synonyms("zl_HANDS", "hand effects анимация рук");
    synonyms(
        "zl_OUTLINE",
        "block overlay blockoutline блоковерлей обводка блоков выделение контур подсветка блока"
            + " magma cosmo rainbow default облик");
    synonyms("zl_PLACE", "block animation установка");
    synonyms("zl_DROP", "item physics предметы");
    synonyms("zl_CHUNKS", "chunk animator чанки");
    synonyms("ambient", "ambience эмбиент эмбиенс день ночь дождь снег погода рассвет закат");
    synonyms("sky", "sky цвет неба звезды облака кастомное небо свой цвет rgb");
    synonyms("zl_BRIGHT", "full bright фулбрайт яркость");
    synonyms("noFog", "no fog no render туман");
    synonyms("noFire", "no fire no render огонь горение");
    synonyms("zl_LAVA", "lava visible");
    synonyms("zl_FREE", "free look free lock фрилук");
    synonyms("zl_ZOOM", "zoom зум");
    synonyms("zl_ASPECT", "fly size разрешение растяжение");
    synonyms("zl_HURT", "no hurt cam тряска");
    synonyms("zl_FLOW", "world flow");
    synonyms("zl_RECALL", "record video видео клипы реплей запись");
    synonyms("zl_CLIP", "recall видео экспорт");
    synonyms("zl_STREAM", "streamer mode стример приватность");
    synonyms("zl_TICK", "tick sync tps тпс");
    synonyms("zl_SOUND", "sound settings громкость");
    synonyms("zl_MUSIC", "music плеер");
    synonyms("scan", "scanner сканер поиск структур чанков");
    synonyms("events", "fly tags ивенты координаты");
    synonyms("zl_REGION", "region helper регион приват");
    synonyms("@keys", "назначить переназначить клавиши управление хоткеи бинды binds");
  }

  static int parent(int id) {
    return id == 4 || id == 11 ? 5 : id;
  }

  static List<String> groups(int id) {
    return GROUPS.getOrDefault(id, List.of());
  }

  static Path locate(String key, int source) {
    Path p = PATHS.get(key);
    if (p != null) return p;
    for (int i = 0; i < PLACE_PAGES.length; i++)
      if (source == PLACE_PAGES[i]) return new Path(source, 0, 1000, PLACES[i]);
    return new Path(source, 0, 1000, "");
  }

  static String clean(String value) {
    String s = value.toLowerCase(Locale.ROOT).replace('ё', 'е').replace("худ", "hud");
    StringBuilder out = new StringBuilder();
    for (int i = 0; i < s.length(); i++)
      if (Character.isLetterOrDigit(s.charAt(i))) out.append(s.charAt(i));
    return out.toString();
  }

  static int rank(String q, String key, String title, String options) {
    String name = clean(title);
    if (q.isEmpty()) return 0;
    if (name.equals(q)) return 0;
    if (name.startsWith(q)) return 1;
    if (name.contains(q)) return 2;
    String extra = SEARCH.getOrDefault(key, "");
    if (extra.contains(q)) return 3;
    return options.contains(q) ? 4 : 9;
  }
}
