package ru.zlyka.visuals;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

final class HudTest {
  @Test
  void portalUsesFloorBelowZero() {
    assertEquals(-1, Logic.portalCoord(-1, false));
    assertEquals(-2, Logic.portalCoord(-9, false));
    assertEquals(2, Logic.portalCoord(23, false));
  }

  @Test
  void portalClampsAtWorldEdge() {
    assertEquals(-80, Logic.portalCoord(-10, true));
    assertEquals(29999984, Logic.portalCoord(29999983, true));
    assertEquals(-29999984, Logic.portalCoord(-29999983, true));
  }

  @Test
  void northIsZeroAfterSeveralTurns() {
    assertEquals(0, Logic.heading(180));
    assertEquals(0, Logic.heading(-540));
    assertEquals(270, Logic.heading(90));
    assertEquals(90, Logic.heading(-90));
    assertEquals(180, Logic.heading(0));
  }

  @Test
  void sameMotionAtDifferentFrameRates() {
    float a = 0, b = 0;
    for (int i = 0; i < 6; i++) a = Logic.approach(a, 8, 1. / 30, 17);
    for (int i = 0; i < 48; i++) b = Logic.approach(b, 8, 1. / 240, 17);
    assertEquals(a, b, .0001);
    assertTrue(a > 7 && a < 8);
  }

  @Test
  void timedMotionCannotOvershoot() {
    assertEquals(1, Logic.approach(1, 0, 0, 10));
    assertEquals(0, Logic.approach(1, 0, 1800, 10));
  }

  @Test
  void durationDoesNotWrapAtMidnight() {
    assertEquals("00:00:00", Logic.elapsed(0));
    assertEquals("25:10:09", Logic.elapsed(90609));
  }
}
