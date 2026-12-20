package ru.zlyka.visuals.mixin;

import net.minecraft.entity.player.ItemCooldownManager;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.zlyka.visuals.ZL;

@Mixin(ItemCooldownManager.class)
abstract class CooldownMixin {
  @Inject(method = "set(Lnet/minecraft/util/Identifier;I)V", at = @At("TAIL"))
  private void zl$timer(Identifier id, int ticks, CallbackInfo ci) {
    ZL.cooldown((ItemCooldownManager) (Object) this, id, ticks);
  }

  @Inject(method = "remove", at = @At("TAIL"))
  private void zl$clear(Identifier id, CallbackInfo ci) {
    ZL.cooldown((ItemCooldownManager) (Object) this, id, 0);
  }
}
