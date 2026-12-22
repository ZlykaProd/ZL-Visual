package ru.zlyka.visuals.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.zlyka.visuals.Visuals;

@Mixin(net.minecraft.client.renderer.SkyRenderer.class)
abstract class SkyMixin {
  @Inject(method = "extractRenderState", at = @At("TAIL"))
  private void zl$sky(
      net.minecraft.client.multiplayer.ClientLevel world,
      float t,
      net.minecraft.client.Camera camera,
      net.minecraft.client.renderer.state.level.SkyRenderState state,
      CallbackInfo ci) {
    Visuals.sky(state);
  }
}
