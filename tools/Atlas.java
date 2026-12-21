import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import javax.imageio.ImageIO;

// java tools/Atlas.java /path/to/Manrope src/main/resources/assets/zlvisuals
class Atlas {
  public static void main(String[] args) throws Exception {
    int factor = args.length > 2 ? 4 : 1;
    var image = new BufferedImage(1024 * factor, 1024 * factor, BufferedImage.TYPE_INT_ARGB);
    var g = image.createGraphics();
    g.scale(factor, factor);
    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    g.setRenderingHint(
        RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
    g.setColor(Color.WHITE);
    StringBuilder letters = new StringBuilder();
    for (int i = 32; i < 127; i++) letters.append((char) i);
    for (int i = 0x410; i <= 0x44f; i++) letters.append((char) i);
    letters.append("ёЁ«»…•·–—№×°±ІіЇїЄєҐґ≈♥◆↑↓→←↗↖↙↘");
    try (var out =
        new PrintWriter(
            factor == 1
                ? new FileOutputStream(new File(args[1], "widths.txt"))
                : OutputStream.nullOutputStream())) {
      int i = 0;
      for (String name : new String[] {"400Regular", "700Bold"}) {
        Font f =
            Font.createFont(Font.TRUETYPE_FONT, new File(args[0], "Manrope_" + name + ".ttf"))
                .deriveFont(24f);
        g.setFont(f);
        for (char c : letters.toString().toCharArray()) {
          Font active = f.canDisplay(c) ? f : new Font("SansSerif", Font.PLAIN, 22);
          g.setFont(active);
          int x = i % 32 * 32, y = i / 32 * 32;
          String label = String.valueOf(c);
          g.setClip(x + 1, y + 1, 30, 30);
          g.drawString(label, x + 3, y + 24);
          out.println(
              (int) c
                  + " "
                  + i
                  + " "
                  + active.getStringBounds(label, g.getFontRenderContext()).getWidth());
          i++;
        }
      }
    }
    g.setClip(null);
    g.fillOval(2, 450, 60, 60);
    g.translate(0, 512);
    g.scale(2, 2);
    g.setStroke(new BasicStroke(1.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
    for (int i = 0; i < 16; i++) {
      switch (i) {
        case 0 -> {
          g.drawRoundRect(5, 6, 22, 16, 4, 4);
          g.drawLine(16, 22, 16, 26);
          g.drawLine(11, 26, 21, 26);
        }
        case 1 -> {
          g.drawOval(7, 7, 18, 18);
          g.fillOval(14, 14, 4, 4);
          for (int j = 0; j < 4; j++) {
            g.drawLine(16, 4, 16, 9);
            g.rotate(Math.PI / 2, 16, 16);
          }
        }
        case 2 -> {
          g.drawRoundRect(4, 8, 24, 16, 4, 4);
          for (int j = 8; j <= 24; j += 4) {
            g.drawLine(j, 12, j, 12);
            g.drawLine(j, 16, j, 16);
          }
          g.drawLine(11, 20, 21, 20);
        }
        case 3 -> {
          g.drawArc(3, 10, 26, 26, 28, 124);
          g.drawArc(3, -4, 26, 26, 208, 124);
          g.drawOval(12, 12, 8, 8);
        }
        case 4 -> {
          g.drawOval(5, 5, 22, 22);
          g.drawOval(10, 10, 12, 12);
          g.drawLine(16, 16, 24, 8);
          g.fillOval(9, 17, 3, 3);
        }
        case 5 -> {
          g.drawArc(7, 4, 18, 18, -30, 240);
          g.drawLine(8, 18, 16, 28);
          g.drawLine(24, 18, 16, 28);
          g.drawOval(13, 10, 6, 6);
        }
        case 6 -> {
          for (int j = 0; j < 3; j++) {
            int y = 8 + j * 8, x = j == 1 ? 21 : 11;
            g.drawLine(5, y, x - 3, y);
            g.drawOval(x - 3, y - 3, 6, 6);
            g.drawLine(x + 3, y, 27, y);
          }
        }
        case 7 -> {
          g.drawPolygon(
              new int[] {14, 17, 24, 17, 14, 11, 4, 11},
              new int[] {7, 15, 18, 21, 28, 21, 18, 15},
              8);
          g.drawLine(24, 4, 24, 10);
          g.drawLine(21, 7, 27, 7);
        }
        case 8 -> {
          g.drawPolygon(new int[] {10, 22, 27, 26, 14}, new int[] {18, 6, 5, 10, 22}, 5);
          g.drawLine(7, 15, 17, 25);
          g.drawLine(5, 27, 11, 21);
        }
        case 9 -> {
          g.drawOval(5, 5, 22, 22);
          g.drawOval(11, 5, 10, 22);
          g.drawLine(6, 16, 26, 16);
        }
        case 10 -> {
          g.drawRoundRect(5, 5, 22, 22, 5, 5);
          g.drawLine(13, 5, 13, 27);
          g.drawLine(13, 15, 27, 15);
        }
        case 11 -> {
          g.drawOval(5, 5, 16, 16);
          g.drawLine(19, 19, 26, 26);
        }
        case 12 -> {
          g.drawLine(9, 9, 23, 23);
          g.drawLine(9, 23, 23, 9);
        }
        case 13 -> {
          g.drawLine(6, 16, 25, 16);
          g.drawLine(18, 9, 25, 16);
          g.drawLine(18, 23, 25, 16);
        }
        case 14 -> {
          g.drawOval(10, 5, 12, 12);
          g.drawArc(6, 20, 20, 13, 0, 180);
        }
        case 15 -> {
          g.drawOval(5, 5, 22, 22);
          g.drawLine(16, 9, 16, 16);
          g.drawLine(16, 16, 21, 19);
        }
      }
      g.translate(32, 0);
    }
    g.dispose();
    ImageIO.write(image, "png", new File(args[1], factor == 1 ? "atlas.png" : "atlas4k.png"));
  }
}
