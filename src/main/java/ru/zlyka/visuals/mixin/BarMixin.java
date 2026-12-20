package ru.zlyka.visuals.mixin;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import ru.zlyka.visuals.Visuals;

@Mixin(InGameHud.class)
abstract class BarMixin {
  @Inject(method = "renderStatusEffectOverlay", at = @At("HEAD"), cancellable = true)
  private void zl$potions(
      DrawContext g,
      net.minecraft.client.render.RenderTickCounter ticks,
      org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
    if (Visuals.replacesEffects()) ci.cancel();
  }

  @Inject(method = "renderHealthBar", at = @At("HEAD"), cancellable = true)
  private void zl$health(
      DrawContext g,
      net.minecraft.entity.player.PlayerEntity p,
      int x,
      int y,
      int lines,
      int regen,
      float max,
      int last,
      int hp,
      int absorb,
      boolean blinking,
      org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
    if (!Visuals.gauges()
        || max != 20
        || absorb != 0
        || p.isFrozen()
        || p.getEntityWorld().getLevelProperties().isHardcore()
        || p.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.POISON)
        || p.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.WITHER)) return;
    Visuals.gauge(g, x, y, true, (int) Math.ceil(p.getHealth()), 20);
    ci.cancel();
  }

  @Inject(method = "renderFood", at = @At("HEAD"), cancellable = true)
  private void zl$food(
      DrawContext g,
      net.minecraft.entity.player.PlayerEntity p,
      int y,
      int right,
      org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
    if (!Visuals.gauges() || p.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.HUNGER))
      return;
    Visuals.gauge(g, right - 81, y, false, p.getHungerManager().getFoodLevel(), 20);
    ci.cancel();
  }

  @Redirect(
      method = "renderHotbar",
      at =
          @At(
              value = "INVOKE",
              target =
                  "Lnet/minecraft/client/gui/DrawContext;drawGuiTexture(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/util/Identifier;IIII)V"))
  private void zl$hotbar(
      DrawContext g, RenderPipeline pipe, Identifier id, int x, int y, int w, int h) {
    if (!Visuals.barSkin(g, id, x, y, w, h)) g.drawGuiTexture(pipe, id, x, y, w, h);
  }
}
