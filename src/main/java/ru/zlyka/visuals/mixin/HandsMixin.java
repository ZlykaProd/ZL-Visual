package ru.zlyka.visuals.mixin;

import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.zlyka.visuals.Visuals;

@Mixin(HeldItemRenderer.class)
abstract class HandsMixin {
  @Inject(
      method = "renderFirstPersonItem",
      at =
          @At(
              value = "INVOKE",
              target = "Lnet/minecraft/client/util/math/MatrixStack;push()V",
              ordinal = 0,
              shift = At.Shift.AFTER))
  private void zl$offset(
      AbstractClientPlayerEntity p,
      float delta,
      float pitch,
      Hand hand,
      float swing,
      ItemStack item,
      float equip,
      MatrixStack m,
      OrderedRenderCommandQueue q,
      int light,
      CallbackInfo ci) {
    Visuals.hands(m, hand == Hand.MAIN_HAND ? p.getMainArm() : p.getMainArm().getOpposite());
  }

  @Inject(method = "swingArm", at = @At("HEAD"), cancellable = true)
  private void zl$attack(float t, MatrixStack m, int sign, Arm arm, CallbackInfo ci) {
    if (Visuals.swing(m, sign, t)) ci.cancel();
  }
}
