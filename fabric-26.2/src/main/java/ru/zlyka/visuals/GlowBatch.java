package ru.zlyka.visuals;

import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.renderer.rendertype.RenderTypes;

final class GlowBatch {
  private float[] data = new float[256];
  private int count;

  GlowBatch(LevelRenderContext ctx) {
    ctx.submitNodeCollector()
        .submitCustomGeometry(
            ctx.poseStack(),
            RenderTypes.lightning(),
            (pose, buf) -> {
              for (int i = 0; i < count; i += 4)
                buf.addVertex(pose, data[i], data[i + 1], data[i + 2])
                    .setColor(Float.floatToRawIntBits(data[i + 3]));
            });
  }

  GlowBatch addVertex(float x, float y, float z) {
    if (count == data.length) data = java.util.Arrays.copyOf(data, count * 2);
    data[count++] = x;
    data[count++] = y;
    data[count++] = z;
    return this;
  }

  void setColor(int c) {
    data[count++] = Float.intBitsToFloat(c);
  }
}
