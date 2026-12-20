package ru.zlyka.visuals.mixin;

import net.minecraft.client.render.*;
import net.minecraft.client.render.state.SkyRenderState;
import net.minecraft.client.world.ClientWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.zlyka.visuals.Visuals;

@Mixin(SkyRendering.class)
abstract class SkyMixin {
  @Inject(method = "updateRenderState", at = @At("TAIL"))
  private void zl$sky(
      ClientWorld world, float t, Camera camera, SkyRenderState state, CallbackInfo ci) {
    Visuals.sky(state);
  }
}
