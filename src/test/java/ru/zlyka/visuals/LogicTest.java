package ru.zlyka.visuals;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

final class LogicTest {
  @ParameterizedTest
  @ValueSource(
      strings = {
        "§6[Ивент] Вулкан • координаты: -341 65 902",
        "§cМистик | [−341, 65, +902]",
        "X:-341, Y:65, Z:902",
        "boss -341 / 65 / 902",
        "Сундук  -341; 65; 902",
        "Airdrop: X = -341 | Y = 65 | Z = +902",
        "§aКоординаты: -341\u00a065\u00a0902"
      })
  void parsesEventCoordinates(String message) {
    assertEquals(new Logic.Point(-341, 65, 902), Logic.event(message));
  }

  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(
      strings = {
        "Готово 123 67 52", "event +30000000 60 17", "event 23 -2049 45",
        "координаты -3.2 60 5", "boss -12 90 44.55", "Event 34 9",
        "aIRdrop 999999999 61 43", "X: 3, Z: 4", "ивент будет через 20 секунд"
      })
  void ignoresUnrelatedAndInvalidCoordinates(String message) {
    assertNull(Logic.event(message));
  }

  @Test
  void limitsMessageSize() {
    assertNull(Logic.event(" ".repeat(2048) + "event 1 2 3"));
  }

  @Test
  void waypointsRespectPlayerView() {
    assertEquals(0, Logic.bearing(0, 1, 0));
    assertEquals(2, Logic.bearing(-1, 0, 0));
    assertEquals(4, Logic.bearing(0, -1, 0));
    assertEquals(6, Logic.bearing(1, 0, 0));
    assertEquals(0, Logic.bearing(1, 0, 270));
    assertEquals(5, Logic.bearing(1, -1, 720));
    assertEquals(25, new Logic.Point(-1, -30, 1).sq(-.5, -26, 4.5));
  }

  @Test
  void durationsRoundUpAndHandleInfiniteEffects() {
    assertEquals("∞", Logic.duration(-1));
    assertEquals("0:00", Logic.duration(0));
    assertEquals("0:01", Logic.duration(1));
    assertEquals("1:00", Logic.duration(1199));
    assertEquals("1:01", Logic.duration(1201));
    assertEquals("0.1", Logic.tenths(1));
    assertEquals("1.0", Logic.tenths(20));
    assertEquals("107374182.4", Logic.tenths(Integer.MAX_VALUE));
  }

  @Test
  void governorWaitsBeforeReducingOrRestoringQuality() {
    var g = new Logic.Governor();
    assertFalse(g.sample(0, 60));
    assertFalse(g.sample(40, 60));
    assertFalse(g.sample(58, 60));
    for (int i = 1; i <= 3; i++) {
      assertFalse(g.sample(30, 60));
      assertTrue(g.sample(30, 60));
      assertEquals(i, g.level);
    }
    for (int i = 0; i < 8; i++) assertFalse(g.sample(12, 60));
    for (int i = 0; i < 5; i++) assertFalse(g.sample(60, 60));
    assertTrue(g.sample(60, 60));
    assertEquals(2, g.level);
    for (int i = 0; i < 100; i++) g.sample(120, 60);
    assertEquals(0, g.level);
  }

  @Test
  void scannerRequiresMultipleCluesExceptForBellsAndFrames() {
    assertEquals("Крепость", Logic.signature(1, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0));
    assertEquals("Крепость", Logic.signature(0, 24, 5, 0, 0, 0, 0, 0, 0, 0, 0, 0));
    assertEquals("Деревня", Logic.signature(0, 0, 0, 0, 1, 0, 0, 0, 0, 0, 0, 0));
    assertEquals("Деревня", Logic.signature(0, 0, 0, 0, 0, 2, 6, 0, 0, 0, 0, 0));
    assertEquals("Руины портала", Logic.signature(0, 0, 0, 0, 0, 0, 0, 2, 1, 4, 0, 0));
    assertNull(Logic.signature(0, 24, 0, 0, 0, 1, 0, 10, 0, 30, 0, 0));
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "Timed out",
        "Internal Exception: java.io.IOException: connection reset",
        "Превышено время ожидания",
        "Соединение потеряно",
        "End of stream"
      })
  void retriesNetworkErrors(String reason) {
    assertTrue(Logic.retryable(reason));
  }

  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(
      strings = {
        "Disconnected",
        "Connection lost: banned",
        "Ошибка авторизации",
        "Вы были исключены: время ожидания",
        "Connection reset: whitelist",
        "Restarting server"
      })
  void neverRetriesKnownDenialsOrUnknownReasons(String reason) {
    assertFalse(Logic.retryable(reason));
  }
}
