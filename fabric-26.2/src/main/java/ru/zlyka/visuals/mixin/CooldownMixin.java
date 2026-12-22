package ru.zlyka.visuals.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.zlyka.visuals.ZL;

@Mixin(net.minecraft.world.item.ItemCooldowns.class)
abstract class CooldownMixin {
  @Inject(method = "addCooldown(Lnet/minecraft/resources/Identifier;I)V", at = @At("TAIL"))
  private void zl$timer(net.minecraft.resources.Identifier id, int ticks, CallbackInfo ci) {
    ZL.cooldown((net.minecraft.world.item.ItemCooldowns) (Object) this, id, ticks);
  }

  @Inject(method = "removeCooldown", at = @At("TAIL"))
  private void zl$clear(net.minecraft.resources.Identifier id, CallbackInfo ci) {
    ZL.cooldown((net.minecraft.world.item.ItemCooldowns) (Object) this, id, 0);
  }
}
