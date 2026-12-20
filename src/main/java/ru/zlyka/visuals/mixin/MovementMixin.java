package ru.zlyka.visuals.mixin;

import net.minecraft.client.input.KeyboardInput;
import net.minecraft.util.PlayerInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.zlyka.visuals.ZL;

@Mixin(KeyboardInput.class)
abstract class MovementMixin {
  @Inject(method = "tick", at = @At("TAIL"))
  private void zl$shift(CallbackInfo ci) {
    if (!ZL.shiftNow()) return;
    KeyboardInput input = (KeyboardInput) (Object) this;
    PlayerInput keys = input.playerInput;
    input.playerInput =
        new PlayerInput(
            keys.forward(), keys.backward(), keys.left(), keys.right(), keys.jump(), true, false);
  }
}
