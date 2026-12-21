import java.awt.image.BufferedImage;
import java.io.*;
import java.util.Random;
import javax.imageio.ImageIO;

// Original low-detail tiles with a restrained 4-tone palette. No vanilla assets are bundled.
class Lite {
  public static void main(String[] args) throws Exception {
    File root = new File("src/main/resources/resourcepacks/lite/assets/minecraft/textures/block");
    root.mkdirs();
    for (String tile :
        ("stone:81848d andesite:898c93 diorite:c6c7cb granite:a1776a sand:e0d5aa gravel:8b8486"
             + " dirt:816044 grass_block_top:b7b7b7 deepslate:484854 netherrack:6f3236"
             + " end_stone:e0e3ab snow:f1f7ff calcite:e3e1df tuff:686e69 blackstone:302a35"
             + " cobblestone:78797e stone_bricks:82858b oak_planks:b79460 spruce_planks:755635"
             + " birch_planks:d4c291")
            .split(" ")) {
      String[] a = tile.split(":");
      var r = new Random(a[0].hashCode());
      int rgb = Integer.parseInt(a[1], 16);
      var img = new BufferedImage(8, 8, BufferedImage.TYPE_INT_RGB);
      for (int y = 0; y < 8; y++)
        for (int x = 0; x < 8; x++) {
          int d = (r.nextInt(4) - 2) * 3;
          if (a[0].endsWith("planks") || a[0].endsWith("bricks"))
            d = y % 4 == 0 || (x + y / 4 * 4) % 8 == 0 ? -20 : d;
          if (a[0].equals("cobblestone") && (y % 4 == 0 || (x + y / 4 * 2) % 4 == 0)) d = -20;
          int col = 0;
          for (int j = 0; j <= 16; j += 8) col |= Math.clamp(((rgb >> j) & 255) + d, 0, 255) << j;
          img.setRGB(x, y, col);
        }
      ImageIO.write(img, "png", new File(root, a[0] + ".png"));
    }
  }
}
