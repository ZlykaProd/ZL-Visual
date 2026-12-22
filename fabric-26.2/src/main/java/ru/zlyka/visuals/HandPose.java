package ru.zlyka.visuals;

/** Local grip trajectory. Angles are in degrees. No input or combat state is modified. */
record HandPose(float x, float y, float z, float pitch, float yaw, float roll) {
  static final String[] STYLES = {
    "Обычная",
    "Взмах",
    "Выпад",
    "Срез",
    "Поворот",
    "Апперкот",
    "Дуга",
    "Кистевой",
    "Двойной",
    "Рапира",
    "Мельница",
    "Молот",
    "Восьмёрка"
  };
  static final HandPose REST = new HandPose(0, 0, 0, 0, 0, 0);

  // Compensate for the custom resting angle so the grip lifts along the screen Y axis.
  HandPose local(float angle) {
    if (angle == 0) return this;
    double a = Math.toRadians(angle), c = Math.cos(a), s = Math.sin(a);
    return new HandPose((float) (c * x + s * y), (float) (c * y - s * x), z, pitch, yaw, roll);
  }

  static HandPose at(int mode, float tick, int power, int tempo, int height, int sign) {
    if (tick <= 0 || tick >= 1 || mode == 0) return REST;
    double u = Math.pow(tick, 1.0 - (tempo - 5) * .069);
    double t = u * u * (3 - 2 * u);
    float h = (float) Math.sin(Math.PI * t) * power / 8f;
    float a = (float) Math.sin(2 * Math.PI * t) * h;
    float doubleHit = (float) Math.abs(Math.sin(2 * Math.PI * t)) * h;
    float lift = h * (.07f + .012f * height);
    float x = 0, y = 0, z = 0, pitch = 0, yaw = 0, roll = 0;
    switch (mode) {
      case 1 -> {
        x = -.27f * h;
        z = -.13f * h;
        yaw = -48 * h;
        pitch = -48 * h;
        roll = 12 * a;
      }
      case 2 -> {
        x = -.17f * h;
        z = -.50f * h;
        pitch = -54 * h;
      }
      case 3 -> {
        x = -.39f * h;
        roll = 65 * h;
        pitch = -34 * h;
        yaw = 14 * a;
      }
      case 4 -> {
        x = -.22f * h;
        y = .1f * h;
        z = -.12f * h;
        roll = 360 * (float) t;
        pitch = -16 * a;
      }
      case 5 -> {
        x = -.23f * h;
        y = .22f * h - .12f * a;
        z = -.13f * h;
        pitch = -30 * a;
        roll = 29 * h;
      }
      case 6 -> {
        x = -.35f * h + .15f * a;
        y = .12f * h;
        z = -.18f * h;
        roll = 48 * a;
        pitch = -39 * h;
        yaw = -13 * h;
      }
      case 7 -> {
        x = -.11f * h;
        z = -.07f * h;
        roll = -13 * h;
        pitch = -36 * h;
        yaw = -22 * a;
      }
      case 8 -> {
        x = -.24f * h + .17f * a;
        y = .08f * doubleHit;
        z = -.16f * doubleHit;
        roll = 38 * a;
        pitch = -47 * doubleHit;
        yaw = -17 * h;
      }
      case 9 -> {
        x = -.35f * h;
        z = -.38f * h + .18f * a;
        y = .055f * h;
        pitch = -49 * h;
        roll = 25 * h;
        yaw = 16 * h;
      }
      case 10 -> {
        x = -.29f * h;
        y = .15f * h;
        z = -.11f * h;
        roll = -360 * (float) t;
        pitch = -24 * h;
        yaw = -30 * a;
      }
      case 11 -> {
        x = -.23f * h;
        y = .17f * h + .14f * a;
        z = -.24f * h;
        pitch = -27 * h + 39 * a;
        yaw = -22 * h;
      }
      case 12 -> {
        x = -.26f * h + .19f * a;
        y = .08f * h * (float) (1 + Math.sin(4 * Math.PI * t));
        z = -.1f * h;
        roll = 59 * a;
        pitch = -29 * h;
        yaw = -28 * doubleHit;
      }
      default -> {
        return REST;
      }
    }
    return new HandPose(x * sign, y + lift, z, pitch, yaw * sign, roll * sign);
  }
}
