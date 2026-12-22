package ru.zlyka.visuals.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.zlyka.visuals.ZL;

@Mixin(net.minecraft.client.KeyMapping.class)
abstract class HoldUseMixin {
  @Inject(method = "isDown", at = @At("HEAD"), cancellable = true)
  private void zl$hold(CallbackInfoReturnable<Boolean> ci) {
    if (ZL.using((net.minecraft.client.KeyMapping) (Object) this)) ci.setReturnValue(true);
  }
}
