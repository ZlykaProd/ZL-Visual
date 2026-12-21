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

  // Empty hands bypass swingArm. Reset only the swing argument, preserving equip and map
  // animations.
  @ModifyArgs(
      method = "renderFirstPersonItem",
      at =
          @At(
              value = "INVOKE",
              target =
                  "Lnet/minecraft/client/render/item/HeldItemRenderer;renderArmHoldingItem(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;IFFLnet/minecraft/util/Arm;)V"))
  private void zl$fist(org.spongepowered.asm.mixin.injection.invoke.arg.Args args) {
    Arm arm = args.get(5);
    if (Visuals.punch(args.get(0), args.get(4), arm)) args.set(4, 0f);
  }

  // Vanilla still lowers a replaced stack. Only suppress the cooldown-dependent dip.
  @Redirect(
      method = "updateHeldItems",
      at =
          @At(
              value = "INVOKE",
              target =
                  "Lnet/minecraft/client/network/ClientPlayerEntity;getHandEquippingProgress(F)F"))
  private float zl$steady(net.minecraft.client.network.ClientPlayerEntity player, float delta) {
    return Visuals.steadyGrip() ? 1f : player.getHandEquippingProgress(delta);
  }

  @Redirect(
      method = "renderFirstPersonItem",
      at =
          @At(
              value = "INVOKE",
              target =
                  "Lnet/minecraft/client/render/entity/state/Lancing;method_75391(FLnet/minecraft/client/util/math/MatrixStack;ILnet/minecraft/util/Arm;)V"))
  private void zl$spear(float t, MatrixStack m, int sign, Arm arm) {
    if (!Visuals.swing(m, sign, t, arm))
      net.minecraft.client.render.entity.state.Lancing.method_75391(t, m, sign, arm);
  }

  @Inject(method = "swingArm", at = @At("HEAD"), cancellable = true)
  private void zl$attack(float t, MatrixStack m, int sign, Arm arm, CallbackInfo ci) {
    if (Visuals.swing(m, sign, t, arm)) ci.cancel();
  }
}
