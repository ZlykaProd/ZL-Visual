package ru.zlyka.visuals.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(net.minecraft.client.network.ClientPlayNetworkHandler.class)
abstract class TickMixin {
  @Inject(method = "onWorldTimeUpdate", at = @At("TAIL"))
  private void zl$time(
      net.minecraft.network.packet.s2c.play.WorldTimeUpdateS2CPacket packet, CallbackInfo ci) {
    ru.zlyka.visuals.Meter.sync(packet.time());
  }
}
