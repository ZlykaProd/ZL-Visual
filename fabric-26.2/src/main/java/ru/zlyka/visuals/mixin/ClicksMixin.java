package ru.zlyka.visuals.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(net.minecraft.client.MouseHandler.class)
abstract class ClicksMixin {
  @Inject(method = "onButton", at = @At("HEAD"))
  private void zl$click(
      long window, net.minecraft.client.input.MouseButtonInfo input, int action, CallbackInfo ci) {
    if (action == 1) ru.zlyka.visuals.Meter.click(input.button());
  }
}
