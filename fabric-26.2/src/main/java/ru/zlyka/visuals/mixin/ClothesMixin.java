package ru.zlyka.visuals.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.zlyka.visuals.ZL;

@Mixin(net.minecraft.client.model.player.PlayerModel.class)
abstract class ClothesMixin {
  @Inject(
      method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V",
      at = @At("TAIL"))
  private void zl$clothes(
      net.minecraft.client.renderer.entity.state.AvatarRenderState state, CallbackInfo ci) {
    ru.zlyka.visuals.Views.body(
        (net.minecraft.client.model.player.PlayerModel) (Object) this, state);
    if (!ZL.clothes() || state.isSpectator) return;
    float depth = ZL.skinDepth();
    net.minecraft.client.model.player.PlayerModel m =
        (net.minecraft.client.model.player.PlayerModel) (Object) this;
    // The game restores the original part transforms at the beginning of each pose.
    m.hat.xScale = m.hat.zScale = 1f + .032f * depth;
    m.jacket.xScale = 1f + .035f * depth;
    m.jacket.zScale = 1f + .08f * depth;
    m.leftSleeve.xScale = m.rightSleeve.xScale = 1f + .055f * depth;
    m.leftSleeve.zScale = m.rightSleeve.zScale = 1f + .055f * depth;
    m.leftPants.xScale = m.rightPants.xScale = 1f + .025f * depth;
    m.leftPants.zScale = m.rightPants.zScale = 1f + .045f * depth;
  }
}
