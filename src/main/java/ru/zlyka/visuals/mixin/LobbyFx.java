package ru.zlyka.visuals.mixin;

import net.minecraft.client.gui.*;
import net.minecraft.client.gui.screen.*;
import net.minecraft.client.gui.widget.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.zlyka.visuals.Lobby;

@Mixin(TitleScreen.class)
abstract class LobbyFx {
  @Inject(method = "init", at = @At("TAIL"))
  private void zl$layout(CallbackInfo ci) {
    Lobby.layout((TitleScreen) (Object) this);
  }

  @Inject(method = "render", at = @At("HEAD"), cancellable = true)
  private void zl$home(DrawContext g, int x, int y, float dt, CallbackInfo ci) {
    Lobby.title((TitleScreen) (Object) this, g, x, y, dt);
    ci.cancel();
  }
}

@Mixin(Screen.class)
abstract class LibraryFx {
  @Inject(method = "renderBackground", at = @At("HEAD"), cancellable = true)
  private void zl$library(DrawContext g, int x, int y, float dt, CallbackInfo ci) {
    var s = (Screen) (Object) this;
    if (Lobby.list(s)) {
      Lobby.backdrop(s, g);
      ci.cancel();
    }
  }
}

@Mixin(PressableWidget.class)
abstract class MenuButtonFx {
  @Inject(method = "renderWidget", at = @At("HEAD"), cancellable = true)
  private void zl$button(DrawContext g, int x, int y, float dt, CallbackInfo ci) {
    if (Lobby.button((PressableWidget) (Object) this, g)) ci.cancel();
  }
}

@Mixin(EntryListWidget.class)
abstract class EntriesFx {
  @Inject(
      method = {
        "drawMenuListBackground",
        "drawHeaderAndFooterSeparators",
        "drawSelectionHighlight"
      },
      at = @At("HEAD"),
      cancellable = true)
  private void zl$border(CallbackInfo ci) {
    if (Lobby.browsing()) ci.cancel();
  }

  @Inject(method = "renderEntry", at = @At("HEAD"))
  private void zl$entry(
      DrawContext g, int x, int y, float dt, @Coerce Object entry, CallbackInfo ci) {
    if (Lobby.browsing())
      Lobby.entry(
          g, (Widget) entry, ((EntryListWidget<?>) (Object) this).getSelectedOrNull() == entry);
  }
}

@Mixin(net.minecraft.client.network.ClientPlayerEntity.class)
abstract class CritFx {
  @Inject(method = "addCritParticles", at = @At("HEAD"))
  private void zl$crit(net.minecraft.entity.Entity target, CallbackInfo ci) {
    ru.zlyka.visuals.Feedback.critical(target);
  }
}

@Mixin(AbstractTextWidget.class)
abstract class LibraryHeading {
  @Inject(method = "renderWidget", at = @At("HEAD"), cancellable = true)
  private void zl$header(DrawContext g, int x, int y, float dt, CallbackInfo ci) {
    if (Lobby.heading((AbstractTextWidget) (Object) this, g)) ci.cancel();
  }
}

@Mixin(net.minecraft.client.gui.screen.ingame.InventoryScreen.class)
abstract class FriendWindow {
  @Inject(method = "render", at = @At("RETURN"))
  private void zl$friends(DrawContext g, int x, int y, float dt, CallbackInfo ci) {
    ru.zlyka.visuals.Friends.render(g);
  }
}

@Mixin(net.minecraft.client.network.ClientPlayNetworkHandler.class)
abstract class ServerCritFx {
  @Inject(method = "onEntityAnimation", at = @At("TAIL"))
  private void zl$confirmed(
      net.minecraft.network.packet.s2c.play.EntityAnimationS2CPacket packet, CallbackInfo ci) {
    if (packet.getAnimationId()
        == net.minecraft.network.packet.s2c.play.EntityAnimationS2CPacket.CRIT)
      ru.zlyka.visuals.Feedback.critical(packet.getEntityId());
  }
}
