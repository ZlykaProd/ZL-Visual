package ru.zlyka.visuals;

import static ru.zlyka.visuals.ZL.cfg;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.CloudRenderMode;
import net.minecraft.client.option.GameOptions;
import net.minecraft.particle.ParticlesMode;

final class Performance {
  record Original(
      int chunks,
      double entities,
      boolean shadows,
      ParticlesMode particles,
      CloudRenderMode clouds) {
    Original(GameOptions o) {
      this(
          o.getViewDistance().getValue(),
          o.getEntityDistanceScaling().getValue(),
          o.getEntityShadows().getValue(),
          o.getParticles().getValue(),
          o.getCloudRenderMode().getValue());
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

  void toggle(MinecraftClient c) {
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

  void start(MinecraftClient c) {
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

  void tick(MinecraftClient c) {
    if (cfg.original == null || c.currentScreen != null || c.isPaused() || !c.isWindowFocused())
      return;
    if (delay-- > 0) return;
    delay = 19;
    int fps = c.getCurrentFps();
    if (fps <= 0) return;
    sum += fps;
    if (++count < 5) return;
    int target = Math.min(Config.GOALS[cfg.target], c.options.getMaxFps().getValue());
    if (c.options.getEnableVsync().getValue() && c.getWindow().getRefreshRate() > 1)
      target = Math.min(target, c.getWindow().getRefreshRate());
    if (governor.sample(sum / (double) count, target)) apply(c, governor.level);
    sum = count = 0;
  }

  private void apply(MinecraftClient c, int level) {
    GameOptions o = c.options;
    Original b = cfg.original;
    int cap =
        switch (level) {
          case 2 -> 10;
          case 3 -> 6;
          default -> b.chunks;
        };
    o.getViewDistance().setValue(Math.min(b.chunks, cap));
    o.getEntityDistanceScaling()
        .setValue(level < 2 ? b.entities : Math.min(b.entities, level == 2 ? .85 : .6));
    o.getEntityShadows().setValue(level == 0 && b.shadows);
    o.getCloudRenderMode().setValue(level >= 2 ? CloudRenderMode.OFF : b.clouds);
    o.getParticles()
        .setValue(
            level == 0
                ? b.particles
                : level == 3 || b.particles == ParticlesMode.MINIMAL
                    ? ParticlesMode.MINIMAL
                    : ParticlesMode.DECREASED);
    o.write();
  }
}
