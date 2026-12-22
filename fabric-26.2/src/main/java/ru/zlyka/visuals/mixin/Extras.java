package ru.zlyka.visuals.mixin;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import ru.zlyka.visuals.Views;

@Mixin(net.minecraft.client.renderer.GameRenderer.class)
abstract class CameraFx {
  @Inject(method = "bobHurt", at = @At("HEAD"), cancellable = true)
  private void zl$hurt(CallbackInfo ci) {
    if (Views.hurt()) ci.cancel();
  }
}

@Mixin(net.minecraft.client.MouseHandler.class)
abstract class WheelFx {
  @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
  private void zl$wheel(long window, double dx, double dy, CallbackInfo ci) {
    if (Views.wheel(dy)) ci.cancel();
  }
}

@Mixin(net.minecraft.client.renderer.WeatherEffectRenderer.class)
abstract class WeatherFx {
  @Inject(method = "extractRenderState", at = @At("TAIL"))
  private void zl$weather(
      net.minecraft.client.multiplayer.ClientLevel w,
      float delta,
      net.minecraft.world.phys.Vec3 pos,
      net.minecraft.client.renderer.state.level.WeatherRenderState state,
      CallbackInfo ci) {
    Views.weather(state, w, pos, (int) w.getGameTime());
  }
}

@Mixin(net.minecraft.client.player.LocalPlayer.class)
abstract class LockFx {
  @Inject(method = "drop", at = @At("HEAD"), cancellable = true)
  private void zl$drop(CallbackInfoReturnable<Boolean> cir) {
    if (Views.lock(
        ((net.minecraft.client.player.LocalPlayer) (Object) this).getInventory().getSelectedSlot()))
      cir.setReturnValue(false);
  }
}

@Mixin(net.minecraft.client.multiplayer.MultiPlayerGameMode.class)
abstract class MiningFx {
  @Inject(method = "continueDestroyBlock", at = @At("HEAD"), cancellable = true)
  private void zl$save(CallbackInfoReturnable<Boolean> cir) {
    if (Views.protect()) cir.setReturnValue(false);
  }
}

@Mixin(net.minecraft.client.gui.screens.inventory.AbstractContainerScreen.class)
abstract class InventoryFx {
  @Shadow protected net.minecraft.world.inventory.Slot hoveredSlot;

  @Inject(method = "extractSlot", at = @At("HEAD"))
  private void zl$rarity(
      net.minecraft.client.gui.GuiGraphicsExtractor g,
      net.minecraft.world.inventory.Slot s,
      int x,
      int y,
      CallbackInfo ci) {
    Views.inventory(g, s);
  }

  @Unique private final Views.Entrance zl$intro = new Views.Entrance();

  @Inject(method = "extractContents", at = @At("HEAD"))
  private void zl$enter(
      net.minecraft.client.gui.GuiGraphicsExtractor g, int x, int y, float dt, CallbackInfo ci) {
    zl$intro.begin(g, true, 5);
  }

  @Inject(method = "extractContents", at = @At("RETURN"))
  private void zl$show(
      net.minecraft.client.gui.GuiGraphicsExtractor g, int x, int y, float dt, CallbackInfo ci) {
    g.pose().popMatrix();
    Views.shulker(g, hoveredSlot, x, y);
  }

  @Inject(method = "mouseScrolled", at = @At("HEAD"), cancellable = true)
  private void zl$scroll(
      double x, double y, double dx, double dy, CallbackInfoReturnable<Boolean> cir) {
    if (dy != 0 && Views.scroll(hoveredSlot)) cir.setReturnValue(true);
  }

  @Inject(
      method =
          "slotClicked(Lnet/minecraft/world/inventory/Slot;IILnet/minecraft/world/inventory/ContainerInput;)V",
      at = @At("HEAD"),
      cancellable = true)
  private void zl$lock(
      net.minecraft.world.inventory.Slot slot,
      int id,
      int button,
      net.minecraft.world.inventory.ContainerInput action,
      CallbackInfo ci) {
    if (action == net.minecraft.world.inventory.ContainerInput.THROW
        && slot != null
        && slot.container == net.minecraft.client.Minecraft.getInstance().player.getInventory()
        && Views.lock(slot.getContainerSlot())) ci.cancel();
  }
}

@Mixin(net.minecraft.client.gui.Hud.class)
abstract class PrivacyFx {
  @Inject(
      method = {
        "extractChat",
        "extractTabList",
        "extractScoreboardSidebar(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/DeltaTracker;)V"
      },
      at = @At("HEAD"),
      cancellable = true)
  private void zl$privacy(CallbackInfo ci) {
    if (Views.stream()) ci.cancel();
  }

  @Inject(
      method =
          "displayScoreboardSidebar(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/world/scores/Objective;)V",
      at = @At("HEAD"))
  private void zl$score(
      net.minecraft.client.gui.GuiGraphicsExtractor g,
      net.minecraft.world.scores.Objective objective,
      CallbackInfo ci) {
    var m = g.pose();
    m.pushMatrix();
    float s = Views.score();
    m.translate(g.guiWidth() * (1 - s), g.guiHeight() * .5f * (1 - s));
    m.scale(s);
  }

  @Inject(
      method =
          "displayScoreboardSidebar(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/world/scores/Objective;)V",
      at = @At("RETURN"))
  private void zl$end(
      net.minecraft.client.gui.GuiGraphicsExtractor g,
      net.minecraft.world.scores.Objective objective,
      CallbackInfo ci) {
    g.pose().popMatrix();
  }
}

@Mixin(net.minecraft.client.gui.screens.PauseScreen.class)
abstract class GuardFx {
  @Shadow private net.minecraft.client.gui.components.Button disconnectButton;
  @Unique private net.minecraft.network.chat.Component zl$label;

  @Inject(
      method = {"init", "tick"},
      at = @At("TAIL"))
  private void zl$guard(CallbackInfo ci) {
    if (disconnectButton == null) return;
    if (Views.guarded() && !net.minecraft.client.Minecraft.getInstance().hasShiftDown()) {
      if (zl$label == null) zl$label = disconnectButton.getMessage();
      disconnectButton.active = false;
      disconnectButton.setMessage(
          net.minecraft.network.chat.Component.literal("ZL  •  Удерживайте Shift для выхода"));
    } else if (zl$label != null) {
      disconnectButton.active = true;
      disconnectButton.setMessage(zl$label);
      zl$label = null;
    }
  }
}

@Mixin(net.minecraft.client.renderer.entity.player.AvatarRenderer.class)
abstract class BodyFx {
  @Inject(
      method =
          "scale(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;)V",
      at = @At("TAIL"))
  private void zl$model(
      net.minecraft.client.renderer.entity.state.AvatarRenderState s,
      com.mojang.blaze3d.vertex.PoseStack m,
      CallbackInfo ci) {
    Views.model(s, m);
  }
}

@Mixin(net.minecraft.client.Camera.class)
abstract class OrbitFx {
  @Inject(method = "calculateFov", at = @At("RETURN"), cancellable = true)
  private void zl$fov(CallbackInfoReturnable<Float> cir) {
    cir.setReturnValue(Views.fov(cir.getReturnValue()));
  }

  @ModifyVariable(method = "setupPerspective", at = @At("HEAD"), ordinal = 3, argsOnly = true)
  private float zl$ratio(float width) {
    return width / Views.aspect();
  }

  @Shadow
  protected abstract void setRotation(float yaw, float pitch);

  @Shadow
  protected abstract void setPosition(net.minecraft.world.phys.Vec3 pos);

  @Inject(method = "alignWithEntity", at = @At("TAIL"))
  private void zl$follow(float dt, CallbackInfo ci) {
    var e = Views.followPearl();
    if (e == null || e.tickCount < 2) return;
    var v = e.getDeltaMovement();
    if (v.lengthSqr() < .0001) return;
    setPosition(e.getPosition(dt));
    setRotation(
        (float) Math.toDegrees(Math.atan2(-v.x, v.z)),
        (float) Math.toDegrees(Math.atan2(-v.y, v.horizontalDistance())));
  }

  @ModifyArg(
      method = "alignWithEntity",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;getMaxZoom(F)F"),
      index = 0)
  private float zl$orbit(float distance) {
    if (Views.looking()) setRotation(Views.yaw, Views.pitch);
    return Views.distance(distance);
  }
}

@Mixin(net.minecraft.client.MouseHandler.class)
abstract class LookFx {
  @Redirect(
      method = "turnPlayer",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"))
  private void zl$look(net.minecraft.client.player.LocalPlayer player, double x, double y) {
    if (!Views.looking()) {
      player.turn(x, y);
      return;
    }
    Views.turn(x, y);
  }
}

@Mixin(net.minecraft.client.gui.components.ChatComponent.class)
abstract class ChatFx {
  @Unique private final Views.Entrance zl$intro = new Views.Entrance();

  @Inject(
      method =
          "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/gui/Font;IIILnet/minecraft/client/gui/components/ChatComponent$DisplayMode;Z)V",
      at = @At("HEAD"))
  private void zl$chat(
      net.minecraft.client.gui.GuiGraphicsExtractor g,
      net.minecraft.client.gui.Font text,
      int tick,
      int x,
      int y,
      @org.spongepowered.asm.mixin.injection.Coerce Object focused,
      boolean flag,
      CallbackInfo ci) {
    zl$intro.begin(
        g,
        net.minecraft.client.Minecraft.getInstance().gui.screen()
            instanceof net.minecraft.client.gui.screens.ChatScreen,
        7);
  }

  @Inject(
      method =
          "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/gui/Font;IIILnet/minecraft/client/gui/components/ChatComponent$DisplayMode;Z)V",
      at = @At("RETURN"))
  private void zl$end(
      net.minecraft.client.gui.GuiGraphicsExtractor g,
      net.minecraft.client.gui.Font text,
      int tick,
      int x,
      int y,
      @org.spongepowered.asm.mixin.injection.Coerce Object focused,
      boolean flag,
      CallbackInfo ci) {
    g.pose().popMatrix();
  }
}

@Mixin(net.minecraft.client.gui.components.PlayerTabOverlay.class)
abstract class TabFx {
  @Unique private final Views.Entrance zl$intro = new Views.Entrance();

  @Inject(method = "extractRenderState", at = @At("HEAD"))
  private void zl$tab(
      net.minecraft.client.gui.GuiGraphicsExtractor g,
      int width,
      net.minecraft.world.scores.Scoreboard board,
      net.minecraft.world.scores.Objective objective,
      CallbackInfo ci) {
    zl$intro.begin(g, true, -10);
  }

  @Inject(method = "extractRenderState", at = @At("RETURN"))
  private void zl$end(
      net.minecraft.client.gui.GuiGraphicsExtractor g,
      int width,
      net.minecraft.world.scores.Scoreboard board,
      net.minecraft.world.scores.Objective objective,
      CallbackInfo ci) {
    g.pose().popMatrix();
  }
}

@Mixin(net.minecraft.client.renderer.entity.ItemEntityRenderer.class)
abstract class DropFx {
  @Unique
  private final java.util.Map<
          net.minecraft.client.renderer.entity.state.ItemEntityRenderState, Boolean>
      zl$ground = new java.util.WeakHashMap<>();

  @Inject(
      method =
          "extractRenderState(Lnet/minecraft/world/entity/item/ItemEntity;Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;F)V",
      at = @At("TAIL"))
  private void zl$grounded(
      net.minecraft.world.entity.item.ItemEntity it,
      net.minecraft.client.renderer.entity.state.ItemEntityRenderState state,
      float dt,
      CallbackInfo ci) {
    if (Views.drops()) zl$ground.put(state, it.onGround());
  }

  @Inject(
      method =
          "submit(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
      at =
          @At(
              value = "INVOKE",
              target = "Lcom/mojang/blaze3d/vertex/PoseStack;mulPose(Lorg/joml/Quaternionfc;)V",
              shift = At.Shift.AFTER))
  private void zl$drop(
      net.minecraft.client.renderer.entity.state.ItemEntityRenderState state,
      com.mojang.blaze3d.vertex.PoseStack m,
      net.minecraft.client.renderer.SubmitNodeCollector queue,
      net.minecraft.client.renderer.state.level.CameraRenderState cam,
      CallbackInfo ci) {
    if (!Views.drops()) return;
    var box = state.item.getModelBoundingBox();
    if (zl$ground.getOrDefault(state, false)) {
      float bob = net.minecraft.util.Mth.sin(state.ageInTicks / 10 + state.bobOffset) * .1f + .1f;
      m.translate(0, box.minY - bob - box.minZ - .035, 0);
      m.mulPose(
          com.mojang.math.Axis.YP.rotation(
              state.bobOffset
                  - net.minecraft.world.entity.item.ItemEntity.getSpin(
                      state.ageInTicks, state.bobOffset)));
      m.mulPose(com.mojang.math.Axis.XP.rotationDegrees(-90));
    } else m.mulPose(com.mojang.math.Axis.XP.rotation(state.ageInTicks * .24f));
  }
}

@Mixin(net.minecraft.client.renderer.entity.LivingEntityRenderer.class)
abstract class HitTintFx {
  @Inject(method = "getModelTint", at = @At("RETURN"), cancellable = true)
  private void zl$damage(
      net.minecraft.client.renderer.entity.state.LivingEntityRenderState state,
      CallbackInfoReturnable<Integer> cir) {
    if (state.hasRedOverlay && Views.flash()) cir.setReturnValue(Views.flashColor());
  }

  @Inject(method = "getOverlayCoords", at = @At("HEAD"), cancellable = true)
  private static void zl$flash(
      net.minecraft.client.renderer.entity.state.LivingEntityRenderState state,
      float u,
      CallbackInfoReturnable<Integer> cir) {
    if (state.hasRedOverlay && Views.flash())
      cir.setReturnValue(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY);
  }
}

@Mixin(net.minecraft.client.renderer.BiomeColors.class)
abstract class BiomeFx {
  @Inject(method = "getAverageColor", at = @At("RETURN"), cancellable = true)
  private static void zl$biome(
      net.minecraft.client.renderer.block.BlockAndTintGetter world,
      net.minecraft.core.BlockPos pos,
      net.minecraft.world.level.ColorResolver resolver,
      CallbackInfoReturnable<Integer> cir) {
    cir.setReturnValue(ru.zlyka.visuals.Visuals.biome(cir.getReturnValue(), resolver));
  }
}

@Mixin(net.minecraft.client.renderer.CloudRenderer.class)
abstract class CloudFx {
  @ModifyVariable(method = "render", at = @At("HEAD"), ordinal = 0, argsOnly = true)
  private int zl$cloud(int color) {
    return ru.zlyka.visuals.Visuals.clouds(color);
  }
}

@Mixin(net.minecraft.client.renderer.GameRenderer.class)
abstract class ChunkFx {
  @Redirect(
      method = "extractOptions",
      at =
          @At(
              value = "INVOKE",
              target = "Ljava/lang/Double;doubleValue()D",
              remap = false,
              ordinal = 4))
  private double zl$duration(Double value) {
    return Views.chunkFade(value);
  }
}
