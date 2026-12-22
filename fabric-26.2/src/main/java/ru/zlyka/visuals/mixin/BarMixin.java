package ru.zlyka.visuals.mixin;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import ru.zlyka.visuals.Visuals;

@Mixin(net.minecraft.client.gui.Hud.class)
abstract class BarMixin {
  @Inject(method = "extractEffects", at = @At("HEAD"), cancellable = true)
  private void zl$potions(
      net.minecraft.client.gui.GuiGraphicsExtractor g,
      net.minecraft.client.DeltaTracker ticks,
      org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
    if (Visuals.replacesEffects()) ci.cancel();
  }

  @Inject(method = "extractHearts", at = @At("HEAD"), cancellable = true)
  private void zl$health(
      net.minecraft.client.gui.GuiGraphicsExtractor g,
      net.minecraft.world.entity.player.Player p,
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
        || p.isFullyFrozen()
        || p.level().getLevelData().isHardcore()
        || p.hasEffect(net.minecraft.world.effect.MobEffects.POISON)
        || p.hasEffect(net.minecraft.world.effect.MobEffects.WITHER)) return;
    Visuals.gauge(g, x, y, true, (int) Math.ceil(p.getHealth()), 20);
    ci.cancel();
  }

  @Inject(method = "extractFood", at = @At("HEAD"), cancellable = true)
  private void zl$food(
      net.minecraft.client.gui.GuiGraphicsExtractor g,
      net.minecraft.world.entity.player.Player p,
      int y,
      int right,
      org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
    if (!Visuals.gauges() || p.hasEffect(net.minecraft.world.effect.MobEffects.HUNGER)) return;
    Visuals.gauge(g, right - 81, y, false, p.getFoodData().getFoodLevel(), 20);
    ci.cancel();
  }

  @Redirect(
      method = "extractItemHotbar",
      at =
          @At(
              value = "INVOKE",
              target =
                  "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V"))
  private void zl$hotbar(
      net.minecraft.client.gui.GuiGraphicsExtractor g,
      RenderPipeline pipe,
      net.minecraft.resources.Identifier id,
      int x,
      int y,
      int w,
      int h) {
    if (!Visuals.barSkin(g, id, x, y, w, h)) g.blitSprite(pipe, id, x, y, w, h);
  }
}
