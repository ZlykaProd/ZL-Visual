package ru.zlyka.visuals;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashSet;
import org.junit.jupiter.api.Test;

final class VisualsTest {
  @Test
  void allCustomSwingsAreUniqueAndReturnToRest() {
    var samples = new HashSet<HandPose>();
    assertEquals(HandPose.REST, HandPose.at(0, .5f, 6, 5, 5, 1));
    for (int mode = 1; mode < HandPose.STYLES.length; mode++) {
      for (float t : new float[] {-.01f, 0, 1, 1.01f})
        assertEquals(HandPose.REST, HandPose.at(mode, t, 10, 5, 5, 1));
      assertTrue(samples.add(HandPose.at(mode, .41f, 6, 5, 5, 1)), HandPose.STYLES[mode]);
    }
    assertEquals(12, samples.size());
  }

  @Test
  void gripStaysAboveRestForBothHandsAtAllTempos() {
    for (int style = 1; style < HandPose.STYLES.length; style++)
      for (int speed = 1; speed <= 10; speed++)
        for (int i = 1; i < 200; i++) {
          var right = HandPose.at(style, i / 200f, 10, speed, 0, 1);
          var left = HandPose.at(style, i / 200f, 10, speed, 0, -1);
          assertTrue(
              right.y() >= 0
                  && right.y() < 1
                  && Float.isFinite(
                      right.x() + right.z() + right.yaw() + right.pitch() + right.roll()));
          assertEquals(right.y(), left.y());
          assertEquals(right.x(), -left.x());
          assertEquals(right.roll(), -left.roll());
          assertEquals(right.yaw(), -left.yaw());
        }
  }

  @Test
  void rotatedViewModelDoesNotRotateSwingDown() {
    for (int d = -90; d <= 90; d += 5)
      for (int mode = 1; mode < HandPose.STYLES.length; mode++) {
        var grip = HandPose.at(mode, .53f, 10, 5, 0, 1);
        var local = grip.local(d);
        double a = Math.toRadians(d);
        assertEquals(grip.y(), Math.sin(a) * local.x() + Math.cos(a) * local.y(), .000001);
        assertEquals(grip.x(), Math.cos(a) * local.x() - Math.sin(a) * local.y(), .000001);
      }
  }

  @Test
  void moduleDestinationDoesNotDependOnEntryPoint() {
    for (int from : Catalog.NAV) {
      assertEquals(9, Catalog.locate("zl_OUTLINE", from).section());
      assertEquals(1, Catalog.locate("zl_OUTLINE", from).group());
      assertEquals(8, Catalog.locate("zl_HAND_R", from).section());
      assertEquals(2, Catalog.locate("swing", from).group());
      assertEquals(7, Catalog.locate("zl_WINGS", from).section());
      assertEquals(1, Catalog.locate("hud", from).section());
    }
    for (int id : Catalog.PLACE_PAGES) assertEquals(5, Catalog.parent(id));
  }

  @Test
  void everyHudTileHasAUniquePosition() {
    var order = new HashSet<Integer>();
    for (String tile :
        "BRAND CLOCK SESSION GRAPH POSITION KEYS TARGET ARMOR POTIONS COOLDOWNS TNT NEAR BAG SUPPLIES HELD MEAL ROUTE COMPASS PORTAL MODES BINDS MEDIA BOW INSPECT LIGHTS FRAMES"
            .split(" ")) {
      var route = Catalog.locate("tile" + tile, 0);
      assertEquals(10, route.section());
      assertTrue(order.add(route.order()));
      assertEquals(Catalog.groups(10).get(route.group()), route.name());
    }
    assertEquals(26, order.size());
    assertEquals("Виджеты HUD  /  Бой", Catalog.locate("tileTARGET", 0).label());
  }

  @Test
  void searchIgnoresPunctuationAndSupportsAliases() {
    assertEquals(Catalog.clean("таргет HUD"), Catalog.clean("ТАРГЕТ-ХУД"));
    assertEquals(
        3, Catalog.rank(Catalog.clean("Block Overlay"), "zl_OUTLINE", "Обводка блоков", ""));
    assertEquals(3, Catalog.rank(Catalog.clean("viewModel"), "zl_HAND_L", "Левая рука", ""));
    assertEquals(
        4, Catalog.rank(Catalog.clean("восьмерка"), "swing", "Удар", Catalog.clean("Восьмёрка")));
    assertEquals(0, Catalog.rank("удар", "swing", "Удар", ""));
  }

  @Test
  void remembersEachHandsSubsectionWhileSearching() {
    var m = new Logic.MenuMemory();
    m.leave(8 + 32, 1, 0, "Левая рука", false);
    m.leave(8 + 64, 0, 0, "Удар", false);
    m.leave(8 + 64, 3, 1, "", true);
    assertEquals(8, m.last() % 32);
    assertEquals("Удар", m.position(m.last()).expanded());
    assertEquals("Левая рука", m.position(8 + 32).expanded());
  }
}
