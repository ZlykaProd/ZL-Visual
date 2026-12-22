package ru.zlyka.visuals.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.zlyka.visuals.Lobby;

@Mixin(net.minecraft.client.gui.screens.TitleScreen.class)
abstract class LobbyFx {
  @Inject(method = "init", at = @At("TAIL"))
  private void zl$layout(CallbackInfo ci) {
    Lobby.layout((net.minecraft.client.gui.screens.TitleScreen) (Object) this);
  }

  @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
  private void zl$home(
      net.minecraft.client.gui.GuiGraphicsExtractor g, int x, int y, float dt, CallbackInfo ci) {
    Lobby.title((net.minecraft.client.gui.screens.TitleScreen) (Object) this, g, x, y, dt);
    ci.cancel();
  }
}

@Mixin(net.minecraft.client.gui.screens.Screen.class)
abstract class LibraryFx {
  @Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true)
  private void zl$library(
      net.minecraft.client.gui.GuiGraphicsExtractor g, int x, int y, float dt, CallbackInfo ci) {
    var s = (net.minecraft.client.gui.screens.Screen) (Object) this;
    if (Lobby.list(s)) {
      Lobby.backdrop(s, g);
      ci.cancel();
    }
  }
}

@Mixin(net.minecraft.client.gui.components.AbstractButton.class)
abstract class MenuButtonFx {
  @Inject(method = "extractWidgetRenderState", at = @At("HEAD"), cancellable = true)
  private void zl$button(
      net.minecraft.client.gui.GuiGraphicsExtractor g, int x, int y, float dt, CallbackInfo ci) {
    if (Lobby.button((net.minecraft.client.gui.components.AbstractButton) (Object) this, g))
      ci.cancel();
  }
}

@Mixin(net.minecraft.client.gui.components.AbstractSelectionList.class)
abstract class EntriesFx {
  @Inject(
      method = {"extractListBackground", "extractListSeparators", "extractSelection"},
      at = @At("HEAD"),
      cancellable = true)
  private void zl$border(CallbackInfo ci) {
    if (Lobby.browsing()) ci.cancel();
  }

  @Inject(method = "extractItem", at = @At("HEAD"))
  private void zl$entry(
      net.minecraft.client.gui.GuiGraphicsExtractor g,
      int x,
      int y,
      float dt,
      @Coerce Object entry,
      CallbackInfo ci) {
    if (Lobby.browsing())
      Lobby.entry(
          g,
          (net.minecraft.client.gui.layouts.LayoutElement) entry,
          ((net.minecraft.client.gui.components.AbstractSelectionList<?>) (Object) this)
                  .getSelected()
              == entry);
  }
}

@Mixin(net.minecraft.client.player.LocalPlayer.class)
abstract class CritFx {
  @Inject(method = "crit", at = @At("HEAD"))
  private void zl$crit(net.minecraft.world.entity.Entity target, CallbackInfo ci) {
    ru.zlyka.visuals.Feedback.critical(target);
  }
}

@Mixin(net.minecraft.client.gui.components.AbstractStringWidget.class)
abstract class LibraryHeading {
  @Inject(method = "extractWidgetRenderState", at = @At("HEAD"), cancellable = true)
  private void zl$header(
      net.minecraft.client.gui.GuiGraphicsExtractor g, int x, int y, float dt, CallbackInfo ci) {
    if (Lobby.heading((net.minecraft.client.gui.components.AbstractStringWidget) (Object) this, g))
      ci.cancel();
  }
}

@Mixin(net.minecraft.client.gui.screens.inventory.InventoryScreen.class)
abstract class FriendWindow {
  @Inject(method = "extractRenderState", at = @At("RETURN"))
  private void zl$friends(
      net.minecraft.client.gui.GuiGraphicsExtractor g, int x, int y, float dt, CallbackInfo ci) {
    ru.zlyka.visuals.Friends.render(g);
  }
}

@Mixin(net.minecraft.client.multiplayer.ClientPacketListener.class)
abstract class ServerCritFx {
  @Inject(method = "handleAnimate", at = @At("TAIL"))
  private void zl$confirmed(
      net.minecraft.network.protocol.game.ClientboundAnimatePacket packet, CallbackInfo ci) {
    if (packet.getAction()
        == net.minecraft.network.protocol.game.ClientboundAnimatePacket.CRITICAL_HIT)
      ru.zlyka.visuals.Feedback.critical(packet.getId());
  }
}
