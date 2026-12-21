package ru.zlyka.visuals;

import static ru.zlyka.visuals.ZL.cfg;

import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;

final class Navigation {
  private Mark active;
  Mark event;
  int eventLife;

  List<Mark> pins() {
    return cfg.pins.stream().filter(m -> m.place().equals(ZL.place)).toList();
  }

  void reset() {
    event = null;
    eventLife = 0;
    active = pins().stream().findFirst().orElse(null);
  }

  void tick() {
    if (eventLife > 0 && --eventLife == 0) event = null;
  }

  void message(String text) {
    if (!cfg.events || MinecraftClient.getInstance().world == null) return;
    var p = Logic.event(text);
    if (p == null) return;
    event = new Mark(ZL.place, "Ивент", p);
    eventLife = 1200 * cfg.eventMinutes;
  }

  Mark goal() {
    if (cfg.events && event != null) return event;
    return cfg.markers ? active : null;
  }

  void manual(MinecraftClient c) {
    BlockPos at =
        c.crosshairTarget instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK
            ? hit.getBlockPos()
            : c.player.getBlockPos();
    pin(new Mark(ZL.place, "Метка", new Logic.Point(at.getX(), at.getY(), at.getZ())));
  }

  boolean isActive(Mark m) {
    return m.equals(active);
  }

  void pin(Mark m) {
    if (!m.place().equals(ZL.place)) return;
    if (pins().size() >= 96 && !cfg.pins.contains(m)) {
      ZL.note("Лимит меток в этом мире • 96");
      return;
    }
    cfg.pins.remove(m);
    cfg.pins.addFirst(m);
    cfg.markers = true;
    active = m;
    event = null;
    cfg.save();
    ZL.note(Views.stream() ? "Метка сохранена" : m.label() + "   " + m.point().xyz());
  }

  void delete(Mark m) {
    cfg.pins.remove(m);
    if (m.equals(active)) active = pins().stream().findFirst().orElse(null);
    cfg.save();
  }
}
