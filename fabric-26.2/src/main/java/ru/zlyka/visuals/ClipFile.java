package ru.zlyka.visuals;

import java.io.*;
import java.util.List;

/** Single-stream MJPEG AVI. Keep the index relative to the 'movi' fourcc. */
final class ClipFile {
  private final RandomAccessFile out;

  private ClipFile(RandomAccessFile out) {
    this.out = out;
  }

  private void i(int value) throws IOException {
    out.writeInt(Integer.reverseBytes(value));
  }

  private void s(int value) throws IOException {
    out.writeShort(Short.reverseBytes((short) value));
  }

  private int pos() throws IOException {
    return Math.toIntExact(out.getFilePointer());
  }

  private int start(String id) throws IOException {
    out.writeBytes(id);
    i(0);
    return pos();
  }

  private void end(int start) throws IOException {
    int p = pos();
    out.seek(start - 4);
    i(p - start);
    out.seek(p);
    if ((p & 1) != 0) out.write(0);
  }

  static void save(File path, List<byte[]> frames, int w, int h, int fps) throws IOException {
    try (var file = new RandomAccessFile(path, "rw")) {
      file.setLength(0);
      new ClipFile(file).write(frames, w, h, fps);
    }
  }

  private void write(List<byte[]> frames, int w, int h, int fps) throws IOException {
    int count = frames.size(), max = frames.stream().mapToInt(b -> b.length).max().orElseThrow();
    int riff = start("RIFF");
    out.writeBytes("AVI ");
    int header = start("LIST");
    out.writeBytes("hdrl");
    int avih = start("avih");
    i(1000000 / fps);
    i(max * fps);
    i(0);
    i(16);
    i(count);
    i(0);
    i(1);
    i(max);
    i(w);
    i(h);
    for (int j = 0; j < 4; j++) i(0);
    end(avih);
    int list = start("LIST");
    out.writeBytes("strl");
    int strh = start("strh");
    out.writeBytes("vidsMJPG");
    i(0);
    i(0);
    i(0);
    i(1);
    i(fps);
    i(0);
    i(count);
    i(max);
    i(-1);
    i(0);
    s(0);
    s(0);
    s(w);
    s(h);
    end(strh);
    int info = start("strf");
    i(40);
    i(w);
    i(h);
    s(1);
    s(24);
    out.writeBytes("MJPG");
    i(w * h * 3);
    i(0);
    i(0);
    i(0);
    i(0);
    end(info);
    end(list);
    end(header);
    int movie = start("LIST");
    out.writeBytes("movi");
    int[] offsets = new int[count];
    for (int j = 0; j < count; j++) {
      offsets[j] = pos() - movie;
      int data = start("00dc");
      out.write(frames.get(j));
      end(data);
    }
    end(movie);
    int index = start("idx1");
    for (int j = 0; j < count; j++) {
      out.writeBytes("00dc");
      i(16);
      i(offsets[j]);
      i(frames.get(j).length);
    }
    end(index);
    end(riff);
  }
}
