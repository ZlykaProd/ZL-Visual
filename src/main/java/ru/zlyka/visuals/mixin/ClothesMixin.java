package ru.zlyka.visuals.mixin;

import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.zlyka.visuals.ZL;

@Mixin(PlayerEntityModel.class)
abstract class ClothesMixin {
  @Inject(
      method = "setAngles(Lnet/minecraft/client/render/entity/state/PlayerEntityRenderState;)V",
      at = @At("TAIL"))
  private void zl$clothes(PlayerEntityRenderState state, CallbackInfo ci) {
    if (!ZL.clothes() || state.spectator) return;
    PlayerEntityModel m = (PlayerEntityModel) (Object) this;
    // The game restores the original part transforms at the beginning of each pose.
    m.hat.xScale = m.hat.zScale = 1.032f;
    m.jacket.xScale = 1.035f;
    m.jacket.zScale = 1.08f;
    m.leftSleeve.xScale = m.rightSleeve.xScale = 1.055f;
    m.leftSleeve.zScale = m.rightSleeve.zScale = 1.055f;
    m.leftPants.xScale = m.rightPants.xScale = 1.025f;
    m.leftPants.zScale = m.rightPants.zScale = 1.045f;
  }
}
