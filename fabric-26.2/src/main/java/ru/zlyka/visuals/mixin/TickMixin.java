package ru.zlyka.visuals.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(net.minecraft.client.multiplayer.ClientPacketListener.class)
abstract class TickMixin {
  @Inject(method = "handleSetTime", at = @At("TAIL"))
  private void zl$time(
      net.minecraft.network.protocol.game.ClientboundSetTimePacket packet, CallbackInfo ci) {
    ru.zlyka.visuals.Meter.sync(packet.gameTime());
  }
}
