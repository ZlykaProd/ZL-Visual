package ru.zlyka.visuals.mixin;

import net.minecraft.client.render.LightmapTextureManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import ru.zlyka.visuals.Visuals;

@Mixin(LightmapTextureManager.class)
abstract class LightMixin {
  @Redirect(
      method = "update",
      at =
          @At(
              value = "INVOKE",
              target = "Ljava/lang/Double;floatValue()F",
              ordinal = 1,
              remap = false))
  private float zl$gamma(Double value) {
    return ru.zlyka.visuals.Views.gamma(value);
  }

  @ModifyArg(
      method = "update",
      at =
          @At(
              value = "INVOKE",
              target = "Lnet/minecraft/util/math/ColorHelper;toRgbVector(I)Lorg/joml/Vector3f;"),
      index = 0)
  private int zl$tint(int value) {
    return Visuals.light(value);
  }
}
