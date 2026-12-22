package ru.zlyka.visuals;

/** Stable theme indices are part of the on-disk profile format. */
final class Themes {
  private Themes() {}

  static final String[] NAMES = {
    "Радуга",
    "Аврора",
    "Сакура",
    "Океан",
    "Лайм",
    "Лёд",
    "Свой цвет",
    "Магма",
    "Космос",
    "Мята",
    "Мираж",
    "Пульсар",
    "Рассвет",
    "Кобальт",
    "Слива",
    "Лагуна",
    "Рубин",
    "Фантом",
    "Север",
    "Золото",
    "Азалия",
    "Шторм",
    "Жемчуг",
    "Киберпанк"
  };

  private static final float[] HUES = {0, .60f, .91f, .54f, .29f, .53f};
  private static final int[][] STOPS = {
    {0xff4659, 0xff932d, 0xffdf7c},
    {0xa993ff, 0x6ab8ff, 0xf486ff},
    {0x45e6bb, 0xabffcb, 0x55dfea},
    {0xf5c584, 0xdb8cff, 0xff98ae},
    {0x28deff, 0x9270ff, 0xff52c5},
    {0xff9b85, 0xffdfaf, 0xfca8d8},
    {0x5987ff, 0x63bfff, 0x909aff},
    {0xda71ff, 0xff9ac1, 0xab80ff},
    {0x36d4cf, 0x62baff, 0xb1ffe4},
    {0xff486b, 0xff9dbe, 0xff5861},
    {0xb2a3ed, 0x92a1c9, 0xdaceff},
    {0x5bddff, 0x88ffb2, 0xa581ff},
    {0xffc457, 0xffefab, 0xebad5e},
    {0xff71b3, 0xffc4f1, 0xff899c},
    {0x7197bd, 0xc3ebff, 0x8e94dd},
    {0xf4eeff, 0xffe6ec, 0xd3f7ff},
    {0xff54f2, 0x36f5ff, 0xe9ff56}
  };

  static int paint(int style, double phase, int fixed) {
    if (style == 6) return fixed;
    double t = phase - Math.floor(phase);
    if (style <= 0 || style >= NAMES.length) return java.awt.Color.HSBtoRGB((float) t, .57f, 1);
    if (style < 6)
      return java.awt.Color.HSBtoRGB(
          HUES[style] + (float) Math.sin(t * 2 * Math.PI) * (style == 1 ? .17f : .065f),
          style == 5 ? .16f : .54f,
          1);

    int[] palette = STOPS[style - 7];
    double position = t * palette.length;
    int i = Math.min((int) position, palette.length - 1);
    double f = position - i;
    f = f * f * (3 - 2 * f);
    int a = palette[i], b = palette[(i + 1) % palette.length];
    return 0xff000000 | channel(a, b, 16, f) | channel(a, b, 8, f) | channel(a, b, 0, f);
  }

  private static int channel(int a, int b, int shift, double f) {
    return (int) Math.round((a >> shift & 255) * (1 - f) + (b >> shift & 255) * f) << shift;
  }

  static int tile(double x, double y) {
    if (x < 0 || x >= 552 || y < 0 || y >= 48 || x % 46 >= 42 || y % 24 >= 20) return -1;
    int i = (int) (x / 46) + 12 * (int) (y / 24);
    return i < NAMES.length ? i : -1;
  }
}
