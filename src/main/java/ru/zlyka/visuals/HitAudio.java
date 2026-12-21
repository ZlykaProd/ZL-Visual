package ru.zlyka.visuals;

import java.nio.file.*;
import java.util.concurrent.*;
import javax.sound.sampled.*;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.sound.SoundCategory;

final class HitAudio {
  static boolean slot;
  static final Path dir = FabricLoader.getInstance().getConfigDir().resolve("zlvisuals/sounds");
  private static final ExecutorService worker =
      Executors.newSingleThreadExecutor(
          r -> {
            var t = new Thread(r, "ZL WAV");
            t.setDaemon(true);
            return t;
          });
  private static final Semaphore active = new Semaphore(4);

  static Path file(boolean crit) {
    return dir.resolve(crit ? "crit.wav" : "hit.wav");
  }

  static void folder() {
    try {
      Files.createDirectories(dir);
      net.minecraft.util.Util.getOperatingSystem().open(dir.toFile());
    } catch (Exception e) {
      ZL.note("config/zlvisuals/sounds");
    }
  }

  static AudioInputStream open(Path path) throws Exception {
    if (!Files.isRegularFile(path)
        || Files.size(path) > 1500000
        || AudioSystem.getAudioFileFormat(path.toFile()).getType() != AudioFileFormat.Type.WAVE)
      throw new IllegalArgumentException();
    var stream = AudioSystem.getAudioInputStream(path.toFile());
    var f = stream.getFormat();
    if (!AudioFormat.Encoding.PCM_SIGNED.equals(f.getEncoding())
        || f.getSampleSizeInBits() != 16
        || f.getChannels() < 1
        || f.getChannels() > 2
        || f.getFrameSize() != f.getChannels() * 2
        || f.getSampleRate() < 8000
        || f.getSampleRate() > 96000
        || stream.getFrameLength() <= 0
        || stream.getFrameLength() > f.getSampleRate() * 3) {
      stream.close();
      throw new IllegalArgumentException();
    }
    return stream;
  }

  static String install(Path src) {
    try (var sound = open(src)) {
      Files.createDirectories(dir);
      Files.copy(src, file(slot), StandardCopyOption.REPLACE_EXISTING);
      if (slot) {
        ZL.cfg.critSound = true;
        ZL.cfg.crit = 6;
      } else ZL.cfg.chime = 6;
      ZL.cfg.save();
      return slot ? "Загружен crit.wav" : "Загружен hit.wav";
    } catch (Exception e) {
      return "Нужен WAV PCM 16 бит до 3 секунд";
    }
  }

  static void play(MinecraftClient c, boolean crit, float volume) {
    float gain =
        volume
            * c.options.getSoundVolume(SoundCategory.MASTER)
            * c.options.getSoundVolume(SoundCategory.PLAYERS);
    if (gain <= 0 || !active.tryAcquire()) return;
    worker.submit(
        () -> {
          try (var sound = open(file(crit));
              var clip = AudioSystem.getClip()) {
            var data = sound.readAllBytes();
            for (int i = 0; i + 1 < data.length; i += 2) {
              int sample = (short) ((data[i] & 255) | (data[i + 1] << 8));
              sample = Math.round(sample * gain);
              data[i] = (byte) sample;
              data[i + 1] = (byte) (sample >> 8);
            }
            clip.open(sound.getFormat(), data, 0, data.length);
            clip.start();
            clip.drain();
          } catch (Exception e) {
            c.execute(() -> ZL.note("Не удалось воспроизвести " + file(crit).getFileName()));
          } finally {
            active.release();
          }
        });
  }
}
