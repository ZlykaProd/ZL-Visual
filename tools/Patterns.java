import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Random;
import javax.imageio.ImageIO;

/** Deterministic emissive masks. Run from the repository root with Java 21. */
public final class Patterns {
  static Graphics2D g;
  static final Random random = new Random(719);
  static final double TAU = 2 * Math.PI;

  static void shape(Shape s, float width, int alpha) {
    g.setColor(new Color(255, 255, 255, alpha));
    if (width == 0) g.fill(s);
    else {
      g.setStroke(new BasicStroke(width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
      g.draw(s);
    }
  }

  static void edge(double x, double y, double X, double Y, float w, int a) {
    shape(new Line2D.Double(x, y, X, Y), w, a);
  }

  static void circle(double x, double y, double r, float w, int a) {
    shape(new Ellipse2D.Double(x - r, y - r, 2 * r, 2 * r), w, a);
  }

  static void poly(float w, int alpha, double... pts) {
    var p = new Path2D.Double();
    p.moveTo(pts[0], pts[1]);
    for (int i = 2; i < pts.length; i += 2) p.lineTo(pts[i], pts[i + 1]);
    p.closePath();
    shape(p, w, alpha);
  }

  static void star(double x, double y, double r, int n, double ratio, int a) {
    double[] pts = new double[4 * n];
    for (int i = 0; i < 2 * n; i++) {
      double f = i * TAU / (2 * n), d = (i % 2 == 0 ? 1 : ratio) * r;
      pts[2 * i] = x + Math.sin(f) * d;
      pts[2 * i + 1] = y - Math.cos(f) * d;
    }
    poly(0, a, pts);
  }

  static void orbit(int k) {
    circle(0, 0, 110, 2, 217);
    circle(0, 0, 103, 1, 152);
    int count = new int[] {8, 12, 16, 6}[k];
    for (int i = 0; i < count; i++) {
      g.rotate(TAU / count);
      switch (k) {
        case 0 -> {
          var petal = new Path2D.Double();
          petal.moveTo(0, -18);
          petal.curveTo(-25, -52, -20, -70, 0, -94);
          petal.curveTo(20, -70, 25, -52, 0, -18);
          shape(petal, 1.8f, 246);
          shape(petal, 0, 48);
          poly(0, 190, 0, -37, 4, -66, 0, -82, -4, -66);
          star(0, -108, 10, 4, .28, 255);
        }
        case 1 -> {
          edge(0, -99, 0, -87, 2, 255);
          edge(0, -87, 9, -79, 2, 240);
          edge(9, -79, 9, -63, 2, 240);
          circle(9, -59, 4, 1.8f, 255);
          shape(new Arc2D.Float(-44, -44, 88, 88, i % 2 == 0 ? 90 : 78, 19, Arc2D.OPEN), 3, 175);
          for (int j = 0; j < 4; j++) circle(12 + j * 5, -94 + j, 1.2, 0, 217);
          poly(0, 150, -23, -76, -13, -72, -23, -56);
        }
        case 2 -> {
          poly(2, 240, 0, -101, 8, -87, 0, -75, -8, -87);
          edge(0, -77, 0, -67, 1.9f, 232);
          if (i % 2 == 0) {
            poly(1.7f, 211, 0, -67, 13, -41, -13, -41);
            star(0, -56, 6, 4, .29, 255);
          } else circle(0, -55, 4, 0, 255);
        }
        case 3 -> {
          shape(new Arc2D.Double(-87, -87, 174, 174, 65, 41, Arc2D.OPEN), 3, 249);
          var moon = new Area(new Ellipse2D.Double(-18, -73, 36, 36));
          moon.subtract(new Area(new Ellipse2D.Double(-9, -80, 36, 36)));
          shape(moon, 0, 231);
          star(13, -57, 8, 4, .21, 255);
          star(-23, -87, 12, 4, .29, 240);
          circle(34, -85, 2, 0, 233);
        }
      }
    }
    if (k == 0 || k == 2) circle(0, 0, k == 0 ? 23 : 67, 2, 220);
    star(0, 0, k == 3 ? 35 : 18, 4, .22, 214);
  }

  static void sprite(int k) {
    switch (k) {
      case 0 -> {
        star(0, 0, 110, 4, .2, 210);
        star(0, 0, 73, 4, .43, 255);
        g.rotate(.785);
        star(0, 0, 78, 4, .22, 223);
      }
      case 1 -> {
        var heart = new Path2D.Double();
        heart.moveTo(0, 94);
        heart.curveTo(-18, 77, -111, 23, -107, -43);
        heart.curveTo(-103, -98, -41, -112, 0, -63);
        heart.curveTo(41, -112, 103, -98, 107, -43);
        heart.curveTo(111, 23, 18, 77, 0, 94);
        shape(heart, 0, 118);
        shape(heart, 11, 245);
        shape(new Arc2D.Double(-84, -74, 60, 78, 88, 85, Arc2D.OPEN), 8, 254);
      }
      case 2 -> {
        for (int i = 0; i < 2; i++) {
          g.scale(-1, 1);
          var wing = new Path2D.Double();
          wing.moveTo(2, 11);
          wing.curveTo(5, -44, 122, -138, 104, -69);
          wing.curveTo(93, -8, 95, -3, 44, 13);
          wing.curveTo(114, 10, 68, 88, 49, 82);
          wing.curveTo(12, 75, 11, 34, 2, 11);
          shape(wing, 7, 255);
          shape(wing, 0, 144);
          edge(6, -15, 25, -52, 4, 242);
          circle(69, -42, 10, 0, 249);
        }
        edge(0, -23, 0, 45, 11, 255);
      }
      case 3 -> {
        for (int i = 0; i < 6; i++) {
          g.rotate(TAU / 6);
          edge(0, 0, 0, -108, 7, 250);
          circle(0, -107, 8, 0, 233);
          for (int y = 40; y <= 80; y += 20)
            for (int j : new int[] {-1, 1}) edge(0, -y, j * 19, -y - 14, 6, 251);
        }
        circle(0, 0, 28, 5, 220);
      }
    }
  }

  static void wing(int k) {
    g.translate(-118, 20);
    for (int i = 0; i < 8; i++) {
      double t = i / 7., x = 238 - 138 * t, y = -136 + t * 230;
      if (k == 0) {
        var pen = new Path2D.Double();
        pen.moveTo(0, 0);
        pen.curveTo(39, -96, 158 - 95 * t, -28 + 90 * t, x, y);
        pen.curveTo(x - 3, y + 42, 71 - t * 48, y + 50, 0, 0);
        shape(pen, 0, 51);
        shape(pen, 2, 222);
        edge(8, 0, x - 13, y + 15, 1, 161);
      } else if (k == 1) {
        double r = 214 - 79 * t, theta = -.65 + 1.29 * t;
        x = r * Math.cos(theta) + 30;
        y = r * Math.sin(theta);
        poly(0, 99, 0, 0, x, y, x * .83, y + 22, x * .86, y + 38);
        edge(0, 0, x, y, 2, 247);
        edge(x, y, x * .83, y + 22, 1.7f, 218);
        star(x * .73, y * .73, 5, 4, .25, 244);
      } else if (k == 2) {
        if (i == 0) {
          var p = new Path2D.Double();
          p.moveTo(0, 0);
          p.curveTo(70, -114, 244, -162, 231, -106);
          p.curveTo(205, -43, 253, -38, 130, -4);
          p.curveTo(265, 21, 152, 138, 97, 86);
          p.curveTo(87, 74, 24, 46, 0, 0);
          shape(p, 0, 85);
          shape(p, 3, 242);
          for (int j = 0; j < 7; j++) {
            double a = 20 * j;
            edge(0, 0, 210 - a * .3, -104 + a * .78, 1.6f, 193);
            circle(209 - a * .26, -99 + j * 9, 2, 0, 210);
          }
          circle(135, 45, 19, 2, 252);
          star(135, 45, 17, 5, .34, 233);
          for (int j = 0; j < 6; j++) edge(0, 0, 98 + j * 15, 79 - j * 10, 1.4f, 187);
        }
      } else {
        double xx = x - (i % 2) * 18;
        poly(0, 78, 7, 0, xx * .67, y * .68 - 13, xx, y, xx * .56, y * .72 + 11);
        poly(2, 249, 7, 0, xx * .67, y * .68 - 13, xx, y, xx * .56, y * .72 + 11);
        edge(7, 0, xx, y, 1, 191);
      }
    }
  }

  static void panel(int k) {
    if (k == 0) {
      int[][] xs = new int[8][8], ys = new int[8][8];
      for (int i = 0; i < 8; i++)
        for (int j = 0; j < 8; j++) {
          xs[i][j] = -155 + i * 44 + random.nextInt(29) - 14;
          ys[i][j] = -155 + j * 44 + random.nextInt(29) - 14;
        }
      for (int i = 0; i < 7; i++)
        for (int j = 0; j < 7; j++) {
          double x = xs[i][j], y = ys[i][j];
          edge(x, y, xs[i + 1][j], ys[i + 1][j], 1 + random.nextFloat() * 2, 196);
          edge(x, y, xs[i][j + 1], ys[i][j + 1], 2, 243);
          if (random.nextBoolean()) edge(x, y, xs[i + 1][j + 1], ys[i + 1][j + 1], 1, 101);
        }
    } else if (k == 1) {
      for (int i = 0; i < 200; i++) {
        double x = random.nextDouble() * 250 - 125, y = random.nextDouble() * 250 - 125;
        if (i % 12 == 0) star(x, y, 4 + random.nextDouble() * 8, 4, .17, 255);
        else circle(x, y, random.nextDouble() * 1.7, 0, 193);
      }
      for (int i = 0; i < 80; i++) circle(i * 3 - 125, 62 * Math.sin(i * .07), 20, 0, 9);
    } else if (k == 2) {
      for (int x = -5; x <= 5; x++)
        for (int y = -5; y <= 5; y++) {
          var hex = new Path2D.Double();
          for (int j = 0; j < 6; j++) {
            double a = TAU * j / 6,
                u = x * 30 + 18 * Math.cos(a),
                v = (y + .5 * (x % 2)) * 34.64 + 18 * Math.sin(a);
            if (j == 0) hex.moveTo(u, v);
            else hex.lineTo(u, v);
          }
          hex.closePath();
          shape(hex, 1.5f, 176);
          if (random.nextInt(5) == 0) shape(hex, 0, 71);
        }
    } else {
      for (int i = 0; i < 16; i++) {
        double x = random.nextDouble() * 256 - 128;
        poly(
            0,
            80,
            x,
            128,
            x - 10,
            46 + random.nextInt(63),
            x + 27,
            -35 + random.nextInt(99),
            x + 15,
            128);
        edge(x, 128, x - 10, 32 + random.nextInt(68), 1.6f, 227);
      }
      for (int i = 0; i < 84; i++)
        star(
            random.nextDouble() * 256 - 128,
            random.nextDouble() * 256 - 128,
            random.nextDouble() * 8,
            4,
            .25,
            195);
    }
  }

  public static void main(String[] args) throws Exception {
    int k = args.length > 0 ? 4 : 1;
    int n = 256 * k;
    byte[] white = new byte[64], alpha = new byte[64];
    java.util.Arrays.fill(white, (byte) 255);
    for (int i = 0; i < 64; i++) alpha[i] = (byte) Math.round(i * 255f / 63);
    var atlas =
        k == 1
            ? new BufferedImage(n * 4, n * 4, BufferedImage.TYPE_INT_ARGB)
            : new BufferedImage(
                n * 4,
                n * 4,
                BufferedImage.TYPE_BYTE_INDEXED,
                new java.awt.image.IndexColorModel(8, 64, white, white, white, alpha));
    for (int i = 0; i < 16; i++) {
      var layer = new BufferedImage(n, n, BufferedImage.TYPE_INT_ARGB);
      g = layer.createGraphics();
      g.scale(k, k);
      g.translate(128, 128);
      g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
      if (i < 4) orbit(i);
      else if (i < 8) sprite(i % 4);
      else if (i < 12) wing(i % 4);
      else panel(i % 4);
      g.dispose();
      float[] kernel = new float[16 * k + 1];
      float sum = 0;
      for (int j = 0; j < kernel.length; j++) {
        kernel[j] = (float) Math.exp(-Math.pow(j / (float) k - 8, 2) / 35);
        sum += kernel[j];
      }
      for (int j = 0; j < kernel.length; j++) kernel[j] /= sum;
      var glow =
          new java.awt.image.ConvolveOp(new java.awt.image.Kernel(kernel.length, 1, kernel))
              .filter(layer, null);
      glow =
          new java.awt.image.ConvolveOp(new java.awt.image.Kernel(1, kernel.length, kernel))
              .filter(glow, null);
      for (int x = 0; x < n; x++)
        for (int y = 0; y < n; y++) {
          int a = layer.getRGB(x, y) >>> 24, b = glow.getRGB(x, y) >>> 24;
          if (k > 1)
            atlas
                .getRaster()
                .setSample(
                    i % 4 * n + x, i / 4 * n + y, 0, Math.min(255, a + Math.round(b * .9f)) >> 2);
          else
            atlas.setRGB(
                i % 4 * n + x,
                i / 4 * n + y,
                (Math.min(255, a + Math.round(b * .9f)) << 24) | 0xffffff);
        }
    }
    ImageIO.write(
        atlas,
        "png",
        new File(
            "src/main/resources/assets/zlvisuals/" + (k == 1 ? "patterns.png" : "patterns4k.png")));
  }
}
