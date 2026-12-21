package ru.zlyka.visuals;

import static ru.zlyka.visuals.ZL.cfg;

/** Time-based easing keeps the same response across frame rates. */
final class Motion {
  private long last;
  private float value;

  void reset() {
    last = 0;
  }

  float follow(float goal, float rate) {
    long now = System.nanoTime();
    if (last == 0 || !Feature.MOTION.on()) value = goal;
    else
      value = Logic.approach(value, goal, (now - last) * 1e-9, rate * (.4 + cfg.motionSpeed * .10));
    last = now;
    return value;
  }

  static Motion[] bank(int size) {
    var all = new Motion[size];
    java.util.Arrays.setAll(all, i -> new Motion());
    return all;
  }
}
