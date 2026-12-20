package ru.zlyka.visuals.mixin;

import net.minecraft.client.render.fog.FogRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import ru.zlyka.visuals.ZL;

@Mixin(FogRenderer.class)
abstract class FogMixin {
  @ModifyVariable(method = "getFogBuffer", at = @At("HEAD"), argsOnly = true)
  private FogRenderer.FogType zl$clearAir(FogRenderer.FogType type) {
    return type == FogRenderer.FogType.WORLD && ZL.clearAir() ? FogRenderer.FogType.NONE : type;
  }
}
