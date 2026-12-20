package ru.zlyka.visuals;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

final class MenuTest {
  @Test
  void newMenuStartsAtInterface() {
    var memory = new Logic.MenuMemory();
    assertEquals(0, memory.last());
    assertEquals(new Logic.MenuMemory.Position(0, 0, ""), memory.position(0));
  }

  @Test
  void keepsSeparatePositionsAfterReopen() {
    var memory = new Logic.MenuMemory();
    memory.leave(10, 6, 0, "Броня HUD", false);
    memory.leave(4, 1, 3, "Сканер чанков", false);
    assertEquals(4, memory.last());
    assertEquals(
        new Logic.MenuMemory.Position(1, 3, "Сканер чанков"), memory.position(memory.last()));
    assertEquals(new Logic.MenuMemory.Position(6, 0, "Броня HUD"), memory.position(10));
  }

  @Test
  void searchDoesNotOverwriteModule() {
    var memory = new Logic.MenuMemory();
    memory.leave(7, 1, 0, "След в F5", false);
    memory.leave(7, 0, 0, "Автоспринт", true);
    assertEquals("След в F5", memory.position(7).expanded());
    assertEquals(1, memory.position(7).offset());
  }

  @Test
  void closingModuleClearsExpansion() {
    var memory = new Logic.MenuMemory();
    memory.leave(7, 1, 0, "След в F5", false);
    memory.leave(7, 0, 0, "", false);
    assertEquals("", memory.position(7).expanded());
  }

  @Test
  void navigationWrapsInVisualOrder() {
    int[] sections = {0, 10, 1, 7};
    assertEquals(10, Logic.adjacent(sections, 0, 1));
    assertEquals(7, Logic.adjacent(sections, 0, -1));
    assertEquals(0, Logic.adjacent(sections, 7, 1));
  }

  @Test
  void sidebarRowsClearPresetButton() {
    for (int i = 1; i < 11; i++) assertTrue(Logic.navY(i) >= Logic.navY(i - 1) + 31);
    assertTrue(Logic.navY(10) + 31 < 503);
  }
}
