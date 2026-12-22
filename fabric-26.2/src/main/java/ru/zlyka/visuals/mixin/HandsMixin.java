package ru.zlyka.visuals.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.zlyka.visuals.Visuals;

@Mixin(net.minecraft.client.renderer.ItemInHandRenderer.class)
abstract class HandsMixin {
  @Inject(
      method = "submitArmWithItem",
      at =
          @At(
              value = "INVOKE",
              target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V",
              ordinal = 0,
              shift = At.Shift.AFTER))
  private void zl$offset(
      net.minecraft.client.player.AbstractClientPlayer p,
      float delta,
      float pitch,
      net.minecraft.world.InteractionHand hand,
      float swing,
      net.minecraft.world.item.ItemStack item,
      float equip,
      com.mojang.blaze3d.vertex.PoseStack m,
      net.minecraft.client.renderer.SubmitNodeCollector q,
      int light,
      CallbackInfo ci) {
    Visuals.hands(
        m,
        hand == net.minecraft.world.InteractionHand.MAIN_HAND
            ? p.getMainArm()
            : p.getMainArm().getOpposite());
  }

  // Empty hands bypass swingArm. Reset only the swing argument, preserving equip and map
  // animations.
  @ModifyArgs(
      method = "submitArmWithItem",
      at =
          @At(
              value = "INVOKE",
              target =
                  "Lnet/minecraft/client/renderer/ItemInHandRenderer;renderPlayerArm(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;IFFLnet/minecraft/world/entity/HumanoidArm;)V"))
  private void zl$fist(org.spongepowered.asm.mixin.injection.invoke.arg.Args args) {
    net.minecraft.world.entity.HumanoidArm arm = args.get(5);
    if (Visuals.punch(args.get(0), args.get(4), arm)) args.set(4, 0f);
  }

  // Vanilla still lowers a replaced stack. Only suppress the cooldown-dependent dip.
  @Redirect(
      method = "tick",
      at =
          @At(
              value = "INVOKE",
              target = "Lnet/minecraft/client/player/LocalPlayer;getItemSwapScale(F)F"))
  private float zl$steady(net.minecraft.client.player.LocalPlayer player, float delta) {
    return Visuals.steadyGrip() ? 1f : player.getItemSwapScale(delta);
  }

  @Redirect(
      method = "submitArmWithItem",
      at =
          @At(
              value = "INVOKE",
              target =
                  "Lnet/minecraft/client/model/effects/SpearAnimations;firstPersonAttack(FLcom/mojang/blaze3d/vertex/PoseStack;ILnet/minecraft/world/entity/HumanoidArm;)V"))
  private void zl$spear(
      float t,
      com.mojang.blaze3d.vertex.PoseStack m,
      int sign,
      net.minecraft.world.entity.HumanoidArm arm) {
    if (!Visuals.swing(m, sign, t, arm))
      net.minecraft.client.model.effects.SpearAnimations.firstPersonAttack(t, m, sign, arm);
  }

  @Inject(method = "swingArm", at = @At("HEAD"), cancellable = true)
  private void zl$attack(
      float t,
      com.mojang.blaze3d.vertex.PoseStack m,
      int sign,
      net.minecraft.world.entity.HumanoidArm arm,
      CallbackInfo ci) {
    if (Visuals.swing(m, sign, t, arm)) ci.cancel();
  }
}
