package ru.zlyka.visuals;

import static org.junit.jupiter.api.Assertions.*;
import java.util.*;
import org.junit.jupiter.api.Test;

class ThemesTest {
  @Test void colorsLoopAndRemainOpaque() {
    var seen = new HashSet<String>();
    for (int i = 0; i < Themes.NAMES.length; i++) {
      assertTrue(seen.add(Themes.NAMES[i]));
      for (int j = -16; j < 16; j++) {
        int c = Themes.paint(i, j / 16., 0xffabcdef);
        assertEquals(255, c >>> 24);
        assertEquals(c, Themes.paint(i, 1 + j / 16., 0xffabcdef));
        if (i == 6) assertEquals(0xffabcdef, c);
      }
    }
  }

  @Test void allSwatchesAreReachableAndGapsDoNothing() {
    for (int i = 0; i < Themes.NAMES.length; i++) {
      int x = i % 12 * 46, y = i / 12 * 24;
      assertEquals(i, Themes.tile(x + 21, y + 10));
      assertEquals(-1, Themes.tile(x + 42, y));
      assertEquals(-1, Themes.tile(x, y + 20));
    }
    assertEquals(-1, Themes.tile(-.1, 0));
    assertEquals(-1, Themes.tile(0, 48));
  }
}
