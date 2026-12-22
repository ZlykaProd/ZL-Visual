package ru.zlyka.visuals;

public final class Lobby {
  static final net.minecraft.resources.Identifier LOGO = ZL.id("icon.png"),
      VEIL = ZL.id("veil.png");

  static boolean hd() {
    var cfg = ZL.cfg;
    return cfg != null
        && (cfg.quality == 2
            || cfg.quality == 0
                && net.minecraft.client.Minecraft.getInstance().getWindow().getWidth() >= 2560);
  }

  static void mark(net.minecraft.client.gui.GuiGraphicsExtractor g, int x, int y, int size) {
    g.blit(
        net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED,
        LOGO,
        x,
        y,
        0f,
        0f,
        size,
        size,
        size,
        size);
  }

  public static boolean list(net.minecraft.client.gui.screens.Screen s) {
    return s instanceof net.minecraft.client.gui.screens.worldselection.SelectWorldScreen
        || s instanceof net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
  }

  public static boolean browsing() {
    return list(net.minecraft.client.Minecraft.getInstance().gui.screen());
  }

  static String key(net.minecraft.client.gui.components.AbstractWidget w) {
    return w.getMessage().getContents()
            instanceof net.minecraft.network.chat.contents.TranslatableContents t
        ? t.getKey()
        : "";
  }

  static int row(net.minecraft.client.gui.components.AbstractWidget w) {
    return switch (key(w)) {
      case "menu.singleplayer", "menu.playdemo" -> 0;
      case "menu.multiplayer", "menu.resetdemo" -> 1;
      case "menu.online" -> 2;
      case "menu.options" -> 3;
      case "menu.quit" -> 4;
      default -> -1;
    };
  }

  static int left(net.minecraft.client.gui.screens.Screen s) {
    return Math.max(12, (int) (s.width * .105));
  }

  static int step(net.minecraft.client.gui.screens.Screen s) {
    return Math.clamp(s.height / 11, 23, 37);
  }

  static int top(net.minecraft.client.gui.screens.Screen s) {
    return (s.height - step(s) * 5) / 2 + 16;
  }

  static int span(net.minecraft.client.gui.screens.Screen s) {
    return Math.min(s.width / 2, step(s) * 7);
  }

  public static void layout(net.minecraft.client.gui.screens.TitleScreen s) {
    int small = 0;
    for (var e : s.children())
      if (e instanceof net.minecraft.client.gui.components.AbstractWidget w) {
        int r = row(w);
        if (r >= 0) w.setRectangle(span(s), step(s) - 4, left(s), top(s) + r * step(s));
        else if (w instanceof net.minecraft.client.gui.components.SpriteIconButton)
          w.setPosition(s.width - 28 - 25 * small++, 9);
      }
  }

  public static void backdrop(
      net.minecraft.client.gui.screens.Screen s, net.minecraft.client.gui.GuiGraphicsExtractor g) {
    int w = s.width, h = s.height;
    g.fillGradient(0, 0, w, h, 0xff060817, 0xff16132e);
    double time = ZL.cfg != null && ZL.cfg.animations ? System.nanoTime() * 1e-9 : 0;
    for (int i = 0; i < 3; i++) {
      int y = (int) (h * (.08 * i + .036 * Math.sin(time * .49 + i) - .04));
      g.blit(
          net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED,
          VEIL,
          0,
          y,
          0f,
          0f,
          w,
          h,
          w,
          h,
          ZL.cfg == null ? 0xff75dcff : ZL.cfg.tone(i * .32));
    }
    if (list(s)) {
      g.fill(0, 0, w, h, 0x9a080b19);
      mark(g, 9, 5, 21);
      if (w > 360) Face.print(g, "Visuals", 34, 10, 10, true, 0xffccd7ff);
    }
  }

  public static void title(
      net.minecraft.client.gui.screens.TitleScreen s,
      net.minecraft.client.gui.GuiGraphicsExtractor g,
      int mx,
      int my,
      float dt) {
    backdrop(s, g);
    int x = left(s), r = step(s), y = top(s) - r * 2;
    mark(g, x, y, r * 2 - 6);
    Face.print(g, "Visuals", x + 2 * r, y + r * .24f, r * .94f, true, 0xfff7f8ff);
    Face.print(g, "FABRIC    /    26.2", x + 2 * r + 1, y + r * 1.28f, r * .31f, true, 0xff9caedd);
    Face.print(g, "ZL Visuals    1.8.0", 10, s.height - 14, 8, true, 0xffb3bcdd);
    for (var e : s.children())
      if (e instanceof net.minecraft.client.gui.components.Renderable d)
        d.extractRenderState(g, mx, my, dt);
  }

  private static int pastel(int rgb) {
    return 0xff808080 + ((rgb & 0x00fefefe) >>> 1);
  }

  public static boolean button(
      net.minecraft.client.gui.components.AbstractButton b,
      net.minecraft.client.gui.GuiGraphicsExtractor g) {
    var s = net.minecraft.client.Minecraft.getInstance().gui.screen();
    boolean home = s instanceof net.minecraft.client.gui.screens.TitleScreen;
    int r = row(b);
    if (home && b instanceof net.minecraft.client.gui.components.SpriteIconButton) {
      int x = b.getX(), y = b.getY(), w = b.getWidth();
      Face.round(g, x, y, w, b.getHeight(), 6, b.isHoveredOrFocused() ? 0xff414666 : 0xff202641);
      Face.icon(g, x > s.width - 40 ? 9 : 6, x + 3, y + 3, w - 6, 0xffd5efff);
      return true;
    }
    if (home ? r < 0 : !list(s) || !(b instanceof net.minecraft.client.gui.components.Button))
      return false;
    int x = b.getX(), y = b.getY(), w = b.getWidth(), h = b.getHeight();
    boolean hot = b.isHoveredOrFocused() && b.active, primary = home && r == 0;
    int accent = ZL.cfg == null ? 0xff75dcff : ZL.cfg.tone(.05);
    if (hot) Face.round(g, x - 1, y - 1, w + 2, h + 2, 7, accent);
    Face.round(
        g,
        x,
        y,
        w,
        h,
        6,
        primary ? pastel(accent) : hot ? 0xff323d61 : b.active ? 0xff202641 : 0xff171b2c);
    int color = !b.active ? 0xff77809e : primary ? 0xff121931 : 0xffedf1ff;
    int size = Math.min(home ? 14 : 10, (h + 1) / 2);
    String t = Face.clip(b.getMessage().getString(), w - (home ? 42 : 5), size, true);
    if (home) {
      Face.icon(
          g,
          switch (r) {
            case 0 -> 9;
            case 1 -> 5;
            case 2 -> 7;
            case 3 -> 6;
            default -> 12;
          },
          x + 8,
          y + (h - size - 2) / 2,
          size + 2,
          color);
      Face.icon(g, 13, x + w - size - 8, y + (h - size) / 2, size, primary ? color : accent);
    }
    Face.print(
        g,
        t,
        home ? x + size + 16 : x + (w - Face.measure(t, size, true)) / 2,
        y + (h - size) / 2f,
        size,
        true,
        color);
    return true;
  }

  public static boolean heading(
      net.minecraft.client.gui.components.AbstractStringWidget w,
      net.minecraft.client.gui.GuiGraphicsExtractor g) {
    var s = net.minecraft.client.Minecraft.getInstance().gui.screen();
    if (!list(s)
        || !(w instanceof net.minecraft.client.gui.components.StringWidget)
        || !w.getMessage().equals(s.getTitle())) return false;
    String text = w.getMessage().getString();
    Face.print(
        g,
        text,
        (s.width - Face.measure(text, 12, true)) * .5f,
        w.getY() - 2,
        12,
        true,
        0xfff4f6ff);
    return true;
  }

  public static void entry(
      net.minecraft.client.gui.GuiGraphicsExtractor g,
      net.minecraft.client.gui.layouts.LayoutElement e,
      boolean selected) {
    int x = e.getX(), y = e.getY(), w = e.getWidth(), h = e.getHeight();
    Face.round(g, x, y, w, h - 1, 5, selected ? 0xff343654 : 0xee171c32);
    if (selected) Face.round(g, x, y + 4, 2, h - 9, 1, 0xff82ddff);
  }
}
