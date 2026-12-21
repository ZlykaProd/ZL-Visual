package ru.zlyka.visuals;

import java.util.ArrayDeque;
import net.minecraft.client.MinecraftClient;

public final class Meter {
  private static final ArrayDeque<Long> left = new ArrayDeque<>(), right = new ArrayDeque<>();
  private static long last, time;
  private static double rate;

  public static void click(int button) {
    if (button < 0 || button > 1 || MinecraftClient.getInstance().currentScreen != null) return;
    clicks(button);
    (button == 0 ? left : right).add(System.nanoTime());
  }

  static int clicks(int button) {
    var q = button == 0 ? left : right;
    long t = System.nanoTime() - 1000000000L;
    while (!q.isEmpty() && q.peek() < t) q.remove();
    return q.size();
  }

  static void reset() {
    left.clear();
    right.clear();
    last = time = 0;
    rate = 0;
  }

  public static void sync(long ticks) {
    long now = System.nanoTime();
    if (last > 0 && ticks > time && now - last > 100000000) {
      double sample = Math.min(20, (ticks - time) * 1e9 / (now - last));
      rate = rate == 0 ? sample : .7 * rate + .3 * sample;
    }
    last = now;
    time = ticks;
  }

  static int duration(int ticks) {
    return Feature.TICK.on() && rate > 1 && System.nanoTime() - last < 6000000000L
        ? (int) Math.round(ticks * 20 / rate)
        : ticks;
  }

  static String tps() {
    return rate == 0 || System.nanoTime() - last > 6000000000L
        ? "—"
        : String.valueOf(Math.round(rate * 10) / 10.0);
  }
}
