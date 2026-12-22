package ru.zlyka.visuals.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.zlyka.visuals.ZL;

@Mixin(net.minecraft.client.renderer.ScreenEffectRenderer.class)
abstract class FireMixin {
  @Inject(method = "submitFire", at = @At("HEAD"), cancellable = true)
  private static void zl$hideFire(CallbackInfo ci) {
    if (ZL.hideFire()) ci.cancel();
  }
}
