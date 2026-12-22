package ru.zlyka.visuals.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import ru.zlyka.visuals.ZL;

@Mixin(net.minecraft.client.renderer.fog.FogRenderer.class)
abstract class FogMixin {
  @ModifyVariable(method = "getBuffer", at = @At("HEAD"), argsOnly = true)
  private net.minecraft.client.renderer.fog.FogRenderer.FogMode zl$clearAir(
      net.minecraft.client.renderer.fog.FogRenderer.FogMode type) {
    return type == net.minecraft.client.renderer.fog.FogRenderer.FogMode.WORLD && ZL.clearAir()
        ? net.minecraft.client.renderer.fog.FogRenderer.FogMode.NONE
        : type;
  }
}
