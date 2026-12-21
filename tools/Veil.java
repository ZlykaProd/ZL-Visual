import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

// A transparent line mesh. The menu tints each layer separately.
class Veil {
  public static void main(String[] args) throws Exception {
    BufferedImage img = new BufferedImage(2048, 1024, BufferedImage.TYPE_INT_ARGB);
    Graphics2D g = img.createGraphics();
    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    for (int i = 0; i < 95; i++) {
      double q = i / 94.;
      var p = new Path2D.Double();
      p.moveTo(-2, 566 + q * 370);
      p.curveTo(486, 997 - q * 510, 832, 1060 - q * 362, 1216, 563 + q * 60);
      p.curveTo(1490, 220 + q * 340, 1620, 40 + q * 680, 2052, 211 + q * 172);
      g.setColor(new Color(255, 255, 255, (int) (160 - 144 * q)));
      g.setStroke(new BasicStroke(1.7f));
      g.draw(p);
    }
    g.dispose();
    ImageIO.write(img, "png", new File("src/main/resources/assets/zlvisuals/veil.png"));
  }
}
