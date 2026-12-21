package ru.zlyka.visuals;

import static ru.zlyka.visuals.ZL.*;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;

final class Profiles {
  static final Path DIR =
      net.fabricmc.loader.api.FabricLoader.getInstance()
          .getConfigDir()
          .resolve("zlvisuals/profiles");

  private record Snapshot(int version, Config settings, Map<String, String> bindings) {}

  static String clean(String name) {
    String value = name.strip();
    if (!value.matches("[\\p{L}\\p{N}_ -]{1,28}")
        || value.matches("(?i)CON|PRN|AUX|NUL|COM[0-9]|LPT[0-9]"))
      throw new IllegalArgumentException("Название от 1 до 28 букв, цифр, пробелов или дефисов");
    return value;
  }

  private static Path file(String name) {
    return DIR.resolve(clean(name) + ".json");
  }

  static List<String> names() throws IOException {
    Files.createDirectories(DIR);
    try (var list = Files.list(DIR)) {
      return list.filter(p -> Files.isRegularFile(p, LinkOption.NOFOLLOW_LINKS))
          .map(p -> p.getFileName().toString())
          .filter(n -> n.endsWith(".json"))
          .map(n -> n.substring(0, n.length() - 5))
          .sorted(String.CASE_INSENSITIVE_ORDER)
          .toList();
    }
  }

  static void store(String name, boolean replace) throws IOException {
    Path dest = file(name);
    Files.createDirectories(DIR);
    if (!replace && names().stream().anyMatch(clean(name)::equalsIgnoreCase))
      throw new FileAlreadyExistsException(name);
    Config copy = Config.parse(Config.JSON.toJson(cfg));
    copy.original = null;
    copy.draft = "/help";
    copy.pins.clear();
    Map<String, String> binds = new TreeMap<>();
    keys.forEach((id, k) -> binds.put(id, k.getBoundKeyTranslationKey()));
    Path tmp = Files.createTempFile(DIR, "zl-", ".tmp");
    try {
      Files.writeString(tmp, Config.JSON.toJson(new Snapshot(1, copy, binds)));
      if (!replace) Files.move(tmp, dest);
      else
        try {
          Files.move(
              tmp, dest, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException fallback) {
          Files.move(tmp, dest, StandardCopyOption.REPLACE_EXISTING);
        }
    } finally {
      Files.deleteIfExists(tmp);
    }
  }

  static void delete(String name) throws IOException {
    Files.delete(file(name));
  }

  static void load(String name, MinecraftClient c) throws IOException {
    Path src = file(name);
    if (!Files.isRegularFile(src, LinkOption.NOFOLLOW_LINKS) || Files.size(src) > 1048576)
      throw new IOException();
    var data = Config.JSON.fromJson(Files.readString(src), Snapshot.class);
    if (data == null || data.version != 1 || data.settings == null || data.bindings == null)
      throw new IOException();
    Config next = Config.parse(Config.JSON.toJson(data.settings));
    next.original = cfg.original;
    next.draft = cfg.draft;
    next.pins = cfg.pins;
    Map<KeyBinding, InputUtil.Key> mapped = new HashMap<>();
    for (var e : keys.entrySet()) {
      String id = data.bindings.get(e.getKey());
      if (id != null) mapped.put(e.getValue(), InputUtil.fromTranslationKey(id));
    }
    if (!next.save()) throw new IOException();
    stop(c);
    cfg = next;
    hud.reset();
    Aura.reset();
    mapped.forEach(KeyBinding::setBoundKey);
    KeyBinding.updateKeysByCode();
    c.options.write();
  }
}
