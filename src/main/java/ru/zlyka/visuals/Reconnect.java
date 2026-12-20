package ru.zlyka.visuals;

import static ru.zlyka.visuals.ZL.cfg;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.DisconnectedScreen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.multiplayer.ConnectScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.network.ServerAddress;
import net.minecraft.client.network.ServerInfo;

final class Reconnect {
  private ServerInfo previous;
  private DisconnectedScreen pending;
  private long due;
  private int stable;

  void register() {
    ScreenEvents.AFTER_INIT.register(
        (c, s, w, h) -> {
          if (s instanceof DisconnectedScreen screen)
            ScreenEvents.afterRender(s)
                .register(
                    (screen2, g, x, y, dt) -> {
                      if (pending != screen) return;
                      String msg =
                          "ZL  •  Повтор через "
                              + Math.max(1, (due - System.nanoTime() + 999999999L) / 1000000000L)
                              + " с   /   Выход в меню отменит";
                      g.drawCenteredTextWithShadow(
                          c.textRenderer, msg, screen.width / 2, screen.height - 19, cfg.accent());
                    });
        });
  }

  void tick(MinecraftClient c) {
    if (!cfg.reconnect) {
      clear();
      return;
    }
    if (c.player != null && c.world != null) {
      pending = null;
      ServerInfo current = c.getCurrentServerEntry();
      if (current == null || current.isRealm() || current.isLocal()) {
        clear();
        return;
      }
      if (++stable >= 60) previous = current;
      return;
    }
    stable = 0;
    if (!(c.currentScreen instanceof DisconnectedScreen s)) {
      if (c.currentScreen instanceof TitleScreen
          || c.currentScreen instanceof MultiplayerScreen
          || c.currentScreen instanceof ConnectScreen
          || pending != null) clear();
      return;
    }
    if (previous == null) return;
    if (pending == null) {
      String reason = s.getNarratedTitle().getString();
      String title = s.getTitle().getString();
      if (reason.startsWith(title)) reason = reason.substring(title.length());
      if (!Logic.retryable(reason)) {
        clear();
        return;
      }
      pending = s;
      due = System.nanoTime() + cfg.retry * 1000000000L;
    }
    if (pending == s && System.nanoTime() >= due) {
      ServerInfo info = previous;
      clear();
      if (ServerAddress.isValid(info.address))
        ConnectScreen.connect(
            new MultiplayerScreen(new TitleScreen()),
            c,
            ServerAddress.parse(info.address),
            info,
            false,
            null);
    }
  }

  private void clear() {
    previous = null;
    pending = null;
    stable = 0;
  }
}
