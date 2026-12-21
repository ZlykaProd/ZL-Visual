package ru.zlyka.visuals;

import static ru.zlyka.visuals.ZL.*;

import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import javax.imageio.ImageIO;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.util.ScreenshotRecorder;

/** Only explicitly enabled gameplay frames enter RAM. Export is a separate manual action. */
final class Recall {
  private static final ExecutorService worker =
      Executors.newSingleThreadExecutor(Thread.ofPlatform().daemon().name("ZL-clips").factory());
  private static final int FPS = 6;

  private record Frame(long time, byte[] jpg) {}

  private static final ArrayDeque<Frame> frames = new ArrayDeque<>();
  private static int generation, used, w, h;
  private static long next;
  private static boolean writing, encoding, recording;

  static void reset() {
    generation++;
    recording = false;
    used = 0;
    frames.clear();
    next = 0;
  }

  private static void fail() {
    cfg.modules.remove("RECALL");
    reset();
    note("Запись остановлена из-за ошибки");
  }

  static void tick(MinecraftClient c) {
    if (!Feature.RECALL.on()) {
      if (recording) reset();
      return;
    }
    recording = true;
    long now = System.nanoTime();
    while (!frames.isEmpty()
        && Logic.evictFrame(used, now - frames.getFirst().time, cfg.clipSeconds))
      used -= frames.removeFirst().jpg.length;
    if (encoding
        || now < next
        || c.currentScreen != null
        || !c.isWindowFocused()
        || c.options.hudHidden
        || c.isPaused()) return;
    int id = generation;
    encoding = true;
    next = now + 1000000000L / FPS;
    try {
      ScreenshotRecorder.takeScreenshot(
          c.getFramebuffer(),
          image ->
              worker.execute(
                  () -> {
                    try (image) {
                      int width = image.getWidth(), height = image.getHeight();
                      double ratio = Math.min(1, Math.min(640. / width, 480. / height));
                      int targetW = Math.max(2, (int) (width * ratio) & ~1),
                          targetH = Math.max(2, (int) (height * ratio) & ~1);
                      try (var small = new NativeImage(targetW, targetH, false);
                          var bytes = new ByteArrayOutputStream()) {
                        image.resizeSubRectTo(0, 0, width, height, small);
                        var img = new BufferedImage(targetW, targetH, BufferedImage.TYPE_INT_RGB);
                        img.setRGB(0, 0, targetW, targetH, small.copyPixelsArgb(), 0, targetW);
                        if (!ImageIO.write(img, "jpeg", bytes)) throw new IOException();
                        byte[] jpg = bytes.toByteArray();
                        c.execute(
                            () -> {
                              encoding = false;
                              if (id != generation || !Feature.RECALL.on()) return;
                              if (w != targetW || h != targetH) {
                                frames.clear();
                                used = 0;
                                w = targetW;
                                h = targetH;
                              }
                              frames.addLast(new Frame(now, jpg));
                              used += jpg.length;
                              while (!frames.isEmpty()
                                  && Logic.evictFrame(used, 0, cfg.clipSeconds))
                                used -= frames.removeFirst().jpg.length;
                            });
                      }
                    } catch (Exception e) {
                      c.execute(
                          () -> {
                            encoding = false;
                            if (id == generation) fail();
                          });
                    }
                  }));
    } catch (RuntimeException e) {
      encoding = false;
      fail();
    }
  }

  static int count() {
    return frames.size();
  }

  static void save(MinecraftClient c) {
    if (writing) {
      note("Предыдущий клип сохраняется");
      return;
    }
    if (frames.isEmpty()) {
      note("Сначала включите запись Recall");
      return;
    }
    var snapshot = new ArrayList<byte[]>();
    long cursor = frames.getFirst().time;
    byte[] prev = frames.getFirst().jpg;
    for (var f : frames) {
      cursor = Math.max(cursor, f.time - 500000000L);
      while (cursor < f.time) {
        snapshot.add(prev);
        cursor += 1000000000L / FPS;
      }
      prev = f.jpg;
    }
    snapshot.add(prev);
    int width = w, height = h;
    var dir = c.runDirectory.toPath().resolve("ZL-Clips");
    writing = true;
    worker.execute(
        () -> {
          Path temp = null;
          try {
            Files.createDirectories(dir);
            temp = Files.createTempFile(dir, "recording-", ".part");
            ClipFile.save(temp.toFile(), snapshot, width, height, FPS);
            var name =
                "ZL-"
                    + java.time.LocalDateTime.now()
                        .format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss-SSS"))
                    + ".avi";
            Files.move(temp, dir.resolve(name));
            c.execute(
                () -> {
                  writing = false;
                  note("ZL-Clips / " + name);
                });
          } catch (Exception e) {
            if (temp != null)
              try {
                Files.deleteIfExists(temp);
              } catch (IOException ignored) {
              }
            c.execute(
                () -> {
                  writing = false;
                  note("Не удалось сохранить клип");
                });
          }
        });
  }
}
