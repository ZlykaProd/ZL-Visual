package ru.zlyka.visuals.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.zlyka.visuals.ZL;

@Mixin(net.minecraft.client.player.KeyboardInput.class)
abstract class MovementMixin {
  @Inject(method = "tick", at = @At("TAIL"))
  private void zl$move(CallbackInfo ci) {
    net.minecraft.client.player.KeyboardInput input =
        (net.minecraft.client.player.KeyboardInput) (Object) this;
    net.minecraft.world.entity.player.Input keys = input.keyPresses;
    // Vanilla has already resolved custom keys, mouse buttons and toggle sneak.
    boolean assist = ZL.shiftNow() || ru.zlyka.visuals.Views.edge();
    boolean run = !keys.shift() && keys.forward() && !keys.backward() && ZL.sprintNow();
    if (!assist && !run) return;
    boolean sneak =
        keys.shift()
            || net.minecraft.client.Minecraft.getInstance().options.keyShift.isDown()
            || assist;
    input.keyPresses =
        new net.minecraft.world.entity.player.Input(
            keys.forward(),
            keys.backward(),
            keys.left(),
            keys.right(),
            keys.jump(),
            sneak,
            !sneak && (keys.sprint() || run));
  }
}
