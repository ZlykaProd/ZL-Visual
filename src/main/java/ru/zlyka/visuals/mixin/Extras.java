package ru.zlyka.visuals.mixin;

import net.minecraft.client.*;
import net.minecraft.client.gui.*;
import net.minecraft.client.gui.hud.*;
import net.minecraft.client.gui.screen.*;
import net.minecraft.client.gui.screen.ingame.*;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.network.*;
import net.minecraft.client.render.*;
import net.minecraft.client.util.math.*;
import net.minecraft.screen.slot.Slot;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import ru.zlyka.visuals.Views;

@Mixin(GameRenderer.class)
abstract class CameraFx {
  @Inject(method = "tiltViewWhenHurt", at = @At("HEAD"), cancellable = true)
  private void zl$hurt(CallbackInfo ci) {
    if (Views.hurt()) ci.cancel();
  }

  @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
  private void zl$fov(Camera cam, float delta, boolean world, CallbackInfoReturnable<Float> cir) {
    if (world) cir.setReturnValue(Views.fov(cir.getReturnValue()));
  }

  @Inject(method = "getBasicProjectionMatrix", at = @At("RETURN"))
  private void zl$ratio(CallbackInfoReturnable<org.joml.Matrix4f> cir) {
    var m = cir.getReturnValue();
    m.m00(m.m00() * Views.aspect());
  }
}

@Mixin(Mouse.class)
abstract class WheelFx {
  @Inject(method = "onMouseScroll", at = @At("HEAD"), cancellable = true)
  private void zl$wheel(long window, double dx, double dy, CallbackInfo ci) {
    if (Views.wheel(dy)) ci.cancel();
  }
}

@Mixin(WeatherRendering.class)
abstract class WeatherFx {
  @Inject(method = "buildPrecipitationPieces", at = @At("TAIL"))
  private void zl$weather(
      net.minecraft.world.World w,
      int ticks,
      float delta,
      net.minecraft.util.math.Vec3d pos,
      net.minecraft.client.render.state.WeatherRenderState state,
      CallbackInfo ci) {
    Views.weather(state, w, pos, ticks);
  }
}

@Mixin(ClientPlayerEntity.class)
abstract class LockFx {
  @Inject(method = "dropSelectedItem", at = @At("HEAD"), cancellable = true)
  private void zl$drop(CallbackInfoReturnable<Boolean> cir) {
    if (Views.lock(((ClientPlayerEntity) (Object) this).getInventory().getSelectedSlot()))
      cir.setReturnValue(false);
  }
}

@Mixin(ClientPlayerInteractionManager.class)
abstract class MiningFx {
  @Inject(method = "updateBlockBreakingProgress", at = @At("HEAD"), cancellable = true)
  private void zl$save(CallbackInfoReturnable<Boolean> cir) {
    if (Views.protect()) cir.setReturnValue(false);
  }
}

@Mixin(HandledScreen.class)
abstract class InventoryFx {
  @Shadow protected Slot focusedSlot;

  @Inject(method = "drawSlot", at = @At("HEAD"))
  private void zl$rarity(DrawContext g, Slot s, int x, int y, CallbackInfo ci) {
    Views.inventory(g, s);
  }

  @Unique private final Views.Entrance zl$intro = new Views.Entrance();

  @Inject(method = "renderMain", at = @At("HEAD"))
  private void zl$enter(DrawContext g, int x, int y, float dt, CallbackInfo ci) {
    zl$intro.begin(g, true, 5);
  }

  @Inject(method = "renderMain", at = @At("RETURN"))
  private void zl$show(DrawContext g, int x, int y, float dt, CallbackInfo ci) {
    g.getMatrices().popMatrix();
    Views.shulker(g, focusedSlot, x, y);
  }

  @Inject(method = "mouseScrolled", at = @At("HEAD"), cancellable = true)
  private void zl$scroll(
      double x, double y, double dx, double dy, CallbackInfoReturnable<Boolean> cir) {
    if (dy != 0 && Views.scroll(focusedSlot)) cir.setReturnValue(true);
  }

  @Inject(
      method =
          "onMouseClick(Lnet/minecraft/screen/slot/Slot;IILnet/minecraft/screen/slot/SlotActionType;)V",
      at = @At("HEAD"),
      cancellable = true)
  private void zl$lock(
      Slot slot,
      int id,
      int button,
      net.minecraft.screen.slot.SlotActionType action,
      CallbackInfo ci) {
    if (action == net.minecraft.screen.slot.SlotActionType.THROW
        && slot != null
        && slot.inventory == MinecraftClient.getInstance().player.getInventory()
        && Views.lock(slot.getIndex())) ci.cancel();
  }
}

@Mixin(InGameHud.class)
abstract class PrivacyFx {
  @Inject(
      method = {
        "renderChat",
        "renderPlayerList",
        "renderScoreboardSidebar(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/client/render/RenderTickCounter;)V"
      },
      at = @At("HEAD"),
      cancellable = true)
  private void zl$privacy(CallbackInfo ci) {
    if (Views.stream()) ci.cancel();
  }

  @Inject(
      method =
          "renderScoreboardSidebar(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/scoreboard/ScoreboardObjective;)V",
      at = @At("HEAD"))
  private void zl$score(
      DrawContext g, net.minecraft.scoreboard.ScoreboardObjective objective, CallbackInfo ci) {
    var m = g.getMatrices();
    m.pushMatrix();
    float s = Views.score();
    m.translate(g.getScaledWindowWidth() * (1 - s), g.getScaledWindowHeight() * .5f * (1 - s));
    m.scale(s);
  }

  @Inject(
      method =
          "renderScoreboardSidebar(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/scoreboard/ScoreboardObjective;)V",
      at = @At("RETURN"))
  private void zl$end(
      DrawContext g, net.minecraft.scoreboard.ScoreboardObjective objective, CallbackInfo ci) {
    g.getMatrices().popMatrix();
  }
}

@Mixin(GameMenuScreen.class)
abstract class GuardFx {
  @Shadow private ButtonWidget exitButton;
  @Unique private net.minecraft.text.Text zl$label;

  @Inject(
      method = {"init", "tick"},
      at = @At("TAIL"))
  private void zl$guard(CallbackInfo ci) {
    if (exitButton == null) return;
    if (Views.guarded() && !MinecraftClient.getInstance().isShiftPressed()) {
      if (zl$label == null) zl$label = exitButton.getMessage();
      exitButton.active = false;
      exitButton.setMessage(net.minecraft.text.Text.literal("ZL  •  Удерживайте Shift для выхода"));
    } else if (zl$label != null) {
      exitButton.active = true;
      exitButton.setMessage(zl$label);
      zl$label = null;
    }
  }
}

@Mixin(net.minecraft.client.render.entity.PlayerEntityRenderer.class)
abstract class BodyFx {
  @Inject(
      method =
          "scale(Lnet/minecraft/client/render/entity/state/PlayerEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;)V",
      at = @At("TAIL"))
  private void zl$model(
      net.minecraft.client.render.entity.state.PlayerEntityRenderState s,
      MatrixStack m,
      CallbackInfo ci) {
    Views.model(s, m);
  }
}

@Mixin(Camera.class)
abstract class OrbitFx {
  @Shadow
  protected abstract void setRotation(float yaw, float pitch);

  @Shadow
  protected abstract void setPos(net.minecraft.util.math.Vec3d pos);

  @Inject(method = "update", at = @At("TAIL"))
  private void zl$follow(
      net.minecraft.world.World w,
      net.minecraft.entity.Entity entity,
      boolean third,
      boolean inverse,
      float dt,
      CallbackInfo ci) {
    var e = Views.followPearl();
    if (e == null || e.age < 2) return;
    var v = e.getVelocity();
    if (v.lengthSquared() < .0001) return;
    setPos(e.getLerpedPos(dt));
    setRotation(
        (float) Math.toDegrees(Math.atan2(-v.x, v.z)),
        (float) Math.toDegrees(Math.atan2(-v.y, v.horizontalLength())));
  }

  @ModifyArg(
      method = "update",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/Camera;clipToSpace(F)F"),
      index = 0)
  private float zl$orbit(float distance) {
    if (Views.looking()) setRotation(Views.yaw, Views.pitch);
    return Views.distance(distance);
  }
}

@Mixin(Mouse.class)
abstract class LookFx {
  @Redirect(
      method = "updateMouse",
      at =
          @At(
              value = "INVOKE",
              target = "Lnet/minecraft/client/network/ClientPlayerEntity;changeLookDirection(DD)V"))
  private void zl$look(ClientPlayerEntity player, double x, double y) {
    if (!Views.looking()) {
      player.changeLookDirection(x, y);
      return;
    }
    Views.turn(x, y);
  }
}

@Mixin(ChatHud.class)
abstract class ChatFx {
  @Unique private final Views.Entrance zl$intro = new Views.Entrance();

  @Inject(
      method =
          "render(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/client/font/TextRenderer;IIIZZ)V",
      at = @At("HEAD"))
  private void zl$chat(
      DrawContext g,
      net.minecraft.client.font.TextRenderer text,
      int tick,
      int x,
      int y,
      boolean focused,
      boolean flag,
      CallbackInfo ci) {
    zl$intro.begin(g, MinecraftClient.getInstance().currentScreen instanceof ChatScreen, 7);
  }

  @Inject(
      method =
          "render(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/client/font/TextRenderer;IIIZZ)V",
      at = @At("RETURN"))
  private void zl$end(
      DrawContext g,
      net.minecraft.client.font.TextRenderer text,
      int tick,
      int x,
      int y,
      boolean focused,
      boolean flag,
      CallbackInfo ci) {
    g.getMatrices().popMatrix();
  }
}

@Mixin(PlayerListHud.class)
abstract class TabFx {
  @Unique private final Views.Entrance zl$intro = new Views.Entrance();

  @Inject(method = "render", at = @At("HEAD"))
  private void zl$tab(
      DrawContext g,
      int width,
      net.minecraft.scoreboard.Scoreboard board,
      net.minecraft.scoreboard.ScoreboardObjective objective,
      CallbackInfo ci) {
    zl$intro.begin(g, true, -10);
  }

  @Inject(method = "render", at = @At("RETURN"))
  private void zl$end(
      DrawContext g,
      int width,
      net.minecraft.scoreboard.Scoreboard board,
      net.minecraft.scoreboard.ScoreboardObjective objective,
      CallbackInfo ci) {
    g.getMatrices().popMatrix();
  }
}

@Mixin(net.minecraft.client.render.entity.ItemEntityRenderer.class)
abstract class DropFx {
  @Unique
  private final java.util.Map<
          net.minecraft.client.render.entity.state.ItemEntityRenderState, Boolean>
      zl$ground = new java.util.WeakHashMap<>();

  @Inject(
      method =
          "updateRenderState(Lnet/minecraft/entity/ItemEntity;Lnet/minecraft/client/render/entity/state/ItemEntityRenderState;F)V",
      at = @At("TAIL"))
  private void zl$grounded(
      net.minecraft.entity.ItemEntity it,
      net.minecraft.client.render.entity.state.ItemEntityRenderState state,
      float dt,
      CallbackInfo ci) {
    if (Views.drops()) zl$ground.put(state, it.isOnGround());
  }

  @Inject(
      method =
          "render(Lnet/minecraft/client/render/entity/state/ItemEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;Lnet/minecraft/client/render/state/CameraRenderState;)V",
      at =
          @At(
              value = "INVOKE",
              target =
                  "Lnet/minecraft/client/util/math/MatrixStack;multiply(Lorg/joml/Quaternionfc;)V",
              shift = At.Shift.AFTER))
  private void zl$drop(
      net.minecraft.client.render.entity.state.ItemEntityRenderState state,
      MatrixStack m,
      net.minecraft.client.render.command.OrderedRenderCommandQueue queue,
      net.minecraft.client.render.state.CameraRenderState cam,
      CallbackInfo ci) {
    if (!Views.drops()) return;
    var box = state.itemRenderState.getModelBoundingBox();
    if (zl$ground.getOrDefault(state, false)) {
      float bob =
          net.minecraft.util.math.MathHelper.sin(state.age / 10 + state.uniqueOffset) * .1f + .1f;
      m.translate(0, box.minY - bob - box.minZ - .035, 0);
      m.multiply(
          net.minecraft.util.math.RotationAxis.POSITIVE_Y.rotation(
              state.uniqueOffset
                  - net.minecraft.entity.ItemEntity.getRotation(state.age, state.uniqueOffset)));
      m.multiply(net.minecraft.util.math.RotationAxis.POSITIVE_X.rotationDegrees(-90));
    } else m.multiply(net.minecraft.util.math.RotationAxis.POSITIVE_X.rotation(state.age * .24f));
  }
}

@Mixin(net.minecraft.client.render.entity.LivingEntityRenderer.class)
abstract class HitTintFx {
  @Inject(method = "getMixColor", at = @At("RETURN"), cancellable = true)
  private void zl$damage(
      net.minecraft.client.render.entity.state.LivingEntityRenderState state,
      CallbackInfoReturnable<Integer> cir) {
    if (state.hurt && Views.flash()) cir.setReturnValue(Views.flashColor());
  }

  @Inject(method = "getOverlay", at = @At("HEAD"), cancellable = true)
  private static void zl$flash(
      net.minecraft.client.render.entity.state.LivingEntityRenderState state,
      float u,
      CallbackInfoReturnable<Integer> cir) {
    if (state.hurt && Views.flash()) cir.setReturnValue(OverlayTexture.DEFAULT_UV);
  }
}

@Mixin(net.minecraft.client.color.world.BiomeColors.class)
abstract class BiomeFx {
  @Inject(method = "getColor", at = @At("RETURN"), cancellable = true)
  private static void zl$biome(
      net.minecraft.world.BlockRenderView world,
      net.minecraft.util.math.BlockPos pos,
      net.minecraft.world.biome.ColorResolver resolver,
      CallbackInfoReturnable<Integer> cir) {
    cir.setReturnValue(ru.zlyka.visuals.Visuals.biome(cir.getReturnValue(), resolver));
  }
}

@Mixin(CloudRenderer.class)
abstract class CloudFx {
  @ModifyVariable(method = "renderClouds", at = @At("HEAD"), ordinal = 0, argsOnly = true)
  private int zl$cloud(int color) {
    return ru.zlyka.visuals.Visuals.clouds(color);
  }
}

@Mixin(WorldRenderer.class)
abstract class ChunkFx {
  @Redirect(
      method = "updateChunks",
      at =
          @At(
              value = "INVOKE",
              target = "Ljava/lang/Double;doubleValue()D",
              remap = false,
              ordinal = 0))
  private double zl$duration(Double value) {
    return Views.chunkFade(value);
  }
}
