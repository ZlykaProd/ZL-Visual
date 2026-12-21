package ru.zlyka.visuals.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.input.KeyboardInput;
import net.minecraft.util.PlayerInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.zlyka.visuals.ZL;

@Mixin(KeyboardInput.class)
abstract class MovementMixin {
  @Inject(method = "tick", at = @At("TAIL"))
  private void zl$move(CallbackInfo ci) {
    KeyboardInput input = (KeyboardInput) (Object) this;
    PlayerInput keys = input.playerInput;
    // Vanilla has already resolved custom keys, mouse buttons and toggle sneak.
    boolean assist = ZL.shiftNow() || ru.zlyka.visuals.Views.edge();
    boolean run = !keys.sneak() && keys.forward() && !keys.backward() && ZL.sprintNow();
    if (!assist && !run) return;
    boolean sneak =
        keys.sneak() || MinecraftClient.getInstance().options.sneakKey.isPressed() || assist;
    input.playerInput =
        new PlayerInput(
            keys.forward(),
            keys.backward(),
            keys.left(),
            keys.right(),
            keys.jump(),
            sneak,
            !sneak && (keys.sprint() || run));
  }
}
