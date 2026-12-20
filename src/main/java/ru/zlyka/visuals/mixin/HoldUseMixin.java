package ru.zlyka.visuals.mixin;

import net.minecraft.client.option.KeyBinding;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.zlyka.visuals.ZL;

@Mixin(KeyBinding.class)
abstract class HoldUseMixin {
  @Inject(method = "isPressed", at = @At("HEAD"), cancellable = true)
  private void zl$hold(CallbackInfoReturnable<Boolean> ci) {
    if (ZL.using((KeyBinding) (Object) this)) ci.setReturnValue(true);
  }
}
