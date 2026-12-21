package ru.zlyka.visuals;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.*;
import java.nio.file.*;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class VideoTest {
  @Test
  void commandDraftRequiresOneLine() {
    assertTrue(Logic.isDraft("/home base"));
    for (var text : List.of("hi", "/home\n/exit", "/", "/home\r", "/" + "x".repeat(256)))
      assertFalse(Logic.isDraft(text));
    assertFalse(Logic.isDraft(null));
  }

  @Test
  void rollByAge() {
    assertFalse(Logic.evictFrame(120, 180000000000L, 180));
    assertTrue(Logic.evictFrame(120, 180000000001L, 180));
  }

  @Test
  void rollByBytes() {
    assertFalse(Logic.evictFrame(48 * 1024 * 1024, 0, 180));
    assertTrue(Logic.evictFrame(48 * 1024 * 1024 + 1, 0, 180));
  }

  @Test
  void movieIndexAndRiffLength(@TempDir Path temp) throws Exception {
    Path file = temp.resolve("clip.avi");
    ClipFile.save(file.toFile(), List.of(new byte[] {1, 2, 3}, new byte[] {4, 5}), 640, 360, 6);
    byte[] data = Files.readAllBytes(file);
    String ids = new String(data, java.nio.charset.StandardCharsets.ISO_8859_1);
    var buf = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN);
    assertTrue(ids.startsWith("RIFF"));
    assertEquals(data.length - 8, buf.getInt(4));
    int base = ids.indexOf("movi"), idx = ids.indexOf("idx1") + 8;
    assertEquals(2, buf.getInt(ids.indexOf("avih") + 24));
    assertEquals(32, buf.getInt(idx - 4));
    assertEquals(4, buf.getInt(idx + 8));
    assertEquals(3, buf.getInt(idx + 12));
    assertEquals(16, buf.getInt(idx + 24));
    assertEquals(2, buf.getInt(idx + 28));
    assertEquals(4, data[base + buf.getInt(idx + 24) + 8]);
  }
}
