package ru.zlyka.visuals;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Small, game-independent calculations shared by the client and the checks. */
final class Logic {
  static boolean isDraft(String command) {
    return command != null
        && command.length() > 1
        && command.length() <= 256
        && command.startsWith("/")
        && command
            .chars()
            .noneMatch(n -> Character.isISOControl(n) || n == 0xA7 || n == 0x2028 || n == 0x2029);
  }

  static boolean evictFrame(int used, long age, int seconds) {
    return used > 48 * 1024 * 1024 || age > seconds * 1000000000L;
  }

  private Logic() {}

  static float approach(float start, float end, double seconds, double speed) {
    return (float) (end + (start - end) * Math.exp(-Math.max(0, seconds) * speed));
  }

  static int portalCoord(int position, boolean fromNether) {
    return fromNether ? Math.clamp(position * 8L, -29999984, 29999984) : Math.floorDiv(position, 8);
  }

  static int heading(float yaw) {
    return Math.floorMod(Math.round(yaw) + 180, 360);
  }

  static String elapsed(long seconds) {
    return String.format(
        Locale.ROOT, "%02d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60);
  }

  static final class MenuMemory {
    record Position(int offset, int page, String expanded) {}

    private final java.util.Map<Integer, Position> positions = new java.util.HashMap<>();
    private int last;

    void leave(int section, int offset, int page, String expanded, boolean searching) {
      last = section;
      if (!searching) positions.put(section, new Position(offset, page, expanded));
    }

    int last() {
      return last;
    }

    Position position(int section) {
      return positions.getOrDefault(section, new Position(0, 0, ""));
    }
  }

  static int navY(int slot) {
    return 88 + slot * 32 + (slot >= 3 ? 26 : 0) + (slot >= 7 ? 26 : 0);
  }

  static int adjacent(int[] order, int current, int direction) {
    for (int i = 0; i < order.length; i++)
      if (order[i] == current) return order[Math.floorMod(i + direction, order.length)];
    return order[0];
  }

  record Point(int x, int y, int z) {
    String xyz() {
      return x + " " + y + " " + z;
    }

    double sq(double px, double py, double pz) {
      double a = x + .5 - px, b = y - py, c = z + .5 - pz;
      return a * a + b * b + c * c;
    }
  }

  private static final Pattern TAG =
      Pattern.compile(
          "(?:ивент|событи|коорд|маяк|мистик|маги[чя]|сундук|дроп|талисман|взрыв|метеорит|вулкан|клад|тайник|сокровищ|портал|event|airdrop|coords|supply"
              + " drop|босс|boss|ду[хш] |сфера)");
  private static final String N = "([-+]?\\d{1,8})";
  private static final String SEP = "(?:\\s*[,|;/]\\s*|\\s+)";
  private static final Pattern LABELED =
      Pattern.compile(
          "(?<![a-zа-я])x\\s*[:=]?\\s*"
              + N
              + SEP
              + "y\\s*[:=]?\\s*"
              + N
              + SEP
              + "z\\s*[:=]?\\s*"
              + N
              + "(?![.\\d])");
  private static final Pattern TRIPLE =
      Pattern.compile("(?<![\\d.\\-+])" + N + SEP + N + SEP + N + "(?![.\\d])");

  static Point event(String raw) {
    if (raw == null || raw.isEmpty() || raw.length() > 2048) return null;
    String s =
        raw.toLowerCase(Locale.ROOT).replaceAll("§.", "").replace('−', '-').replace(' ', ' ');
    Matcher m = LABELED.matcher(s);
    if (!m.find()) {
      if (!TAG.matcher(s).find()) return null;
      m = TRIPLE.matcher(s);
      if (!m.find()) return null;
    }
    int x = Integer.parseInt(m.group(1)),
        y = Integer.parseInt(m.group(2)),
        z = Integer.parseInt(m.group(3));
    if (Math.abs(x) > 29999984 || Math.abs(z) > 29999984 || y < -2048 || y > 2047) return null;
    return new Point(x, y, z);
  }

  // Check the disconnect reason only. The title "Connection Lost" is also used for kicks.
  private static final Pattern NETWORK =
      Pattern.compile(
          "timed out|timeout|connection (reset|lost|closed|aborted)|end of stream|broken"
              + " pipe|disconnect\\.endofstream|ошибка соединения|соединение"
              + " (сброшено|закрыто|потеряно|разорвано)|время ожидания|превышено время|разрыв"
              + " соединения|ioexception|конец потока|потеряно соединение|сброс соединения");
  private static final Pattern DENIAL =
      Pattern.compile(
          "ban|kick|blocke?d|whitelist|authentica|invalid"
              + " session|maintenance|забан|блокиров|кикнут|исключен|исключён|выгнан|сесси[яи]|белый"
              + " список|авторизац|доступ запрещ|технические работы");

  static boolean retryable(String reason) {
    if (reason == null || reason.isBlank()) return false;
    String s = reason.toLowerCase(Locale.ROOT);
    return !DENIAL.matcher(s).find() && NETWORK.matcher(s).find();
  }

  static int bearing(double dx, double dz, double yaw) {
    double degrees = Math.toDegrees(Math.atan2(-dx, dz)) - yaw;
    return Math.floorMod((int) Math.round(degrees / 45), 8);
  }

  static String duration(int ticks) {
    if (ticks < 0) return "∞";
    int s = (int) ((ticks + 19L) / 20L);
    return (s / 60) + ":" + (s % 60 < 10 ? "0" : "") + s % 60;
  }

  static String tenths(int ticks) {
    int n = (int) ((Math.max(0, ticks) + 1L) / 2);
    return n / 10 + "." + n % 10;
  }

  // Two slow samples lower quality. Recovery is deliberately much slower.
  static final class Governor {
    int level, slow, fast;

    boolean sample(double fps, int target) {
      if (fps <= 0 || target <= 0) return false;
      slow = fps < target * .86 ? slow + 1 : 0;
      fast = fps >= target * .98 ? fast + 1 : 0;
      int next = level;
      if (slow >= 2) next = Math.min(3, level + 1);
      else if (fast >= 6) next = Math.max(0, level - 1);
      if (next == level) return false;
      level = next;
      slow = fast = 0;
      return true;
    }
  }

  static String signature(
      int frames,
      int bricks,
      int bars,
      int books,
      int bells,
      int beds,
      int paths,
      int obsidian,
      int crying,
      int lavaRock,
      int magma,
      int gold) {
    if (frames > 0 || (bricks >= 24 && (bars >= 5 || books >= 12))) return "Крепость";
    if (bells > 0 || (beds >= 2 && paths >= 6)) return "Деревня";
    if (obsidian + crying >= 3 && (crying > 0 || gold > 0 || magma > 0) && lavaRock >= 4)
      return "Руины портала";
    return null;
  }
}
