package ru.zlyka.visuals;

import static ru.zlyka.visuals.ZL.cfg;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;

final class Reconnect {
  private net.minecraft.client.multiplayer.ServerData previous;
  private net.minecraft.client.gui.screens.DisconnectedScreen pending;
  private long due;
  private int stable;

  void register() {
    ScreenEvents.AFTER_INIT.register(
        (c, s, w, h) -> {
          if (s instanceof net.minecraft.client.gui.screens.DisconnectedScreen screen)
            ScreenEvents.afterExtract(s)
                .register(
                    (screen2, g, x, y, dt) -> {
                      if (pending != screen) return;
                      String msg =
                          "ZL  •  Повтор через "
                              + Math.max(1, (due - System.nanoTime() + 999999999L) / 1000000000L)
                              + " с   /   Выход в меню отменит";
                      g.centeredText(
                          c.font, msg, screen.width / 2, screen.height - 19, cfg.accent());
                    });
        });
  }

  void tick(net.minecraft.client.Minecraft c) {
    if (!cfg.reconnect) {
      clear();
      return;
    }
    if (c.player != null && c.level != null) {
      pending = null;
      net.minecraft.client.multiplayer.ServerData current = c.getCurrentServer();
      if (current == null || current.isRealm() || current.isLan()) {
        clear();
        return;
      }
      if (++stable >= 60) previous = current;
      return;
    }
    stable = 0;
    if (!(c.gui.screen() instanceof net.minecraft.client.gui.screens.DisconnectedScreen s)) {
      if (c.gui.screen() instanceof net.minecraft.client.gui.screens.TitleScreen
          || c.gui.screen()
              instanceof net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen
          || c.gui.screen() instanceof net.minecraft.client.gui.screens.ConnectScreen
          || pending != null) clear();
      return;
    }
    if (previous == null) return;
    if (pending == null) {
      String reason = s.getNarrationMessage().getString();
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
      net.minecraft.client.multiplayer.ServerData info = previous;
      clear();
      if (net.minecraft.client.multiplayer.resolver.ServerAddress.isValidAddress(info.ip))
        net.minecraft.client.gui.screens.ConnectScreen.startConnecting(
            new net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen(
                new net.minecraft.client.gui.screens.TitleScreen()),
            c,
            net.minecraft.client.multiplayer.resolver.ServerAddress.parseString(info.ip),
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
