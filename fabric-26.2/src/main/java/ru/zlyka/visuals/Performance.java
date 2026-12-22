package ru.zlyka.visuals;

import static ru.zlyka.visuals.ZL.cfg;

final class Performance {
  record Original(
      int chunks,
      double entities,
      boolean shadows,
      net.minecraft.server.level.ParticleStatus particles,
      net.minecraft.client.CloudStatus clouds) {
    Original(net.minecraft.client.Options o) {
      this(
          o.renderDistance().get(),
          o.entityDistanceScaling().get(),
          o.entityShadows().get(),
          o.particles().get(),
          o.cloudStatus().get());
    }

    boolean valid() {
      return chunks >= 2
          && chunks <= 128
          && entities >= .5
          && entities <= 5
          && particles != null
          && clouds != null;
    }
  }

  private Logic.Governor governor = new Logic.Governor();
  private int delay, count, sum;

  String status() {
    return cfg.original == null ? "Выкл" : "Уровень " + governor.level + "/3";
  }

  void toggle(net.minecraft.client.Minecraft c) {
    if (cfg.original != null) {
      apply(c, 0);
      cfg.original = null;
      cfg.save();
    } else {
      cfg.original = new Original(c.options);
      if (!cfg.save()) {
        cfg.original = null;
        ZL.note("Не удалось сохранить графику");
        return;
      }
      start(c);
    }
  }

  void start(net.minecraft.client.Minecraft c) {
    governor = new Logic.Governor();
    delay = 200;
    count = sum = 0;
    if (cfg.original != null) {
      governor.level =
          Runtime.getRuntime().availableProcessors() <= 4
                  || Runtime.getRuntime().maxMemory() < 2000000000L
              ? 2
              : 1;
      apply(c, governor.level);
    }
  }

  void tick(net.minecraft.client.Minecraft c) {
    if (cfg.original == null || c.gui.screen() != null || c.isPaused() || !c.isWindowActive())
      return;
    if (delay-- > 0) return;
    delay = 19;
    int fps = c.getFps();
    if (fps <= 0) return;
    sum += fps;
    if (++count < 5) return;
    int target = Math.min(Config.GOALS[cfg.target], c.options.framerateLimit().get());
    if (c.options.enableVsync().get() && c.getWindow().getRefreshRate() > 1)
      target = Math.min(target, c.getWindow().getRefreshRate());
    if (governor.sample(sum / (double) count, target)) apply(c, governor.level);
    sum = count = 0;
  }

  private void apply(net.minecraft.client.Minecraft c, int level) {
    net.minecraft.client.Options o = c.options;
    Original b = cfg.original;
    int cap =
        switch (level) {
          case 2 -> 10;
          case 3 -> 6;
          default -> b.chunks;
        };
    o.renderDistance().set(Math.min(b.chunks, cap));
    o.entityDistanceScaling()
        .set(level < 2 ? b.entities : Math.min(b.entities, level == 2 ? .85 : .6));
    o.entityShadows().set(level == 0 && b.shadows);
    o.cloudStatus().set(level >= 2 ? net.minecraft.client.CloudStatus.OFF : b.clouds);
    o.particles()
        .set(
            level == 0
                ? b.particles
                : level == 3 || b.particles == net.minecraft.server.level.ParticleStatus.MINIMAL
                    ? net.minecraft.server.level.ParticleStatus.MINIMAL
                    : net.minecraft.server.level.ParticleStatus.DECREASED);
    o.save();
  }
}
