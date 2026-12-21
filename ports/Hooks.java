package ru.zlyka.visuals.hooks;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.*;
import net.minecraft.client.gui.*;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.screens.*;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.multiplayer.*;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.level.*;
import net.minecraft.network.protocol.game.ClientboundAnimatePacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.zlyka.visuals.Port;

@Mixin(KeyboardHandler.class)
abstract class KeysFx {
  @Inject(method="keyPress",at=@At("HEAD"),cancellable=true)
  private void zl$key(long window,int action,KeyEvent e,CallbackInfo ci){
    if(Port.key(e.key(),action))ci.cancel();
  }
}

@Mixin(net.minecraft.client.gui.Hud.class)
abstract class HudFx {
  @Inject(method="extractRenderState",at=@At("TAIL"))
  private void zl$hud(GuiGraphicsExtractor g,DeltaTracker t,CallbackInfo ci){Port.hud(g);}
  @Inject(method="extractCrosshair",at=@At("HEAD"),cancellable=true)
  private void zl$cross(GuiGraphicsExtractor g,DeltaTracker t,CallbackInfo ci){if(Port.cross(g))ci.cancel();}
}

@Mixin(ChatScreen.class)
abstract class ChatFx {
  @Inject(method="handleChatInput",at=@At("HEAD"),cancellable=true)
  private void zl$chat(String text,boolean history,CallbackInfo ci){if(Port.command(text))ci.cancel();}
}

@Mixin(InventoryScreen.class)
abstract class InventoryFx {
  @Inject(method="extractRenderState",at=@At("TAIL"))
  private void zl$inventory(GuiGraphicsExtractor g,int x,int y,float dt,CallbackInfo ci){Port.inventory(g);}
}

@Mixin(SkyRenderer.class)
abstract class SkyFx {
  @Inject(method="SKY_EXTRACT",at=@At("TAIL"))
  private void zl$sky(ClientLevel level,float dt,Camera cam,SkyRenderState state,CallbackInfo ci){Port.sky(state);}
}

@Mixin(TitleScreen.class)
abstract class TitleFx {
  @Inject(method="init()V",at=@At("TAIL"))
  private void zl$init(CallbackInfo ci){Port.layout((TitleScreen)(Object)this);}
  @Inject(method="extractRenderState",at=@At("HEAD"),cancellable=true)
  private void zl$home(GuiGraphicsExtractor g,int x,int y,float dt,CallbackInfo ci){
    if(Port.home((TitleScreen)(Object)this,g,x,y,dt))ci.cancel();
  }
}

@Mixin(Screen.class)
abstract class LibraryFx {
  @Inject(method="extractBackground",at=@At("HEAD"),cancellable=true)
  private void zl$bg(GuiGraphicsExtractor g,int x,int y,float dt,CallbackInfo ci){
    if(Port.backdrop((Screen)(Object)this,g))ci.cancel();
  }
}

@Mixin(AbstractButton.class)
abstract class ButtonFx {
  @Inject(method="extractWidgetRenderState",at=@At("HEAD"),cancellable=true)
  private void zl$draw(GuiGraphicsExtractor g,int x,int y,float dt,CallbackInfo ci){
    if(Port.button((AbstractButton)(Object)this,g))ci.cancel();
  }
}

@Mixin(LivingEntityRenderer.class)
abstract class WingsFx {
  @Inject(method="submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",at=@At("HEAD"))
  private void zl$cosmetics(LivingEntityRenderState s,PoseStack pose,SubmitNodeCollector out,CameraRenderState cam,CallbackInfo ci){
    Port.cosmetics(s,pose,out);
  }
}

@Mixin(FirstPersonHandsAndItemsRenderer.class)
abstract class HandsFx {
  @Inject(method="submitArmWithItem",at=@At("HEAD"))
  private void zl$move(
      PlayerRenderState p,FirstPersonHandsAndItemsRenderState hands, // MC263
      net.minecraft.client.player.AbstractClientPlayer p, // PRE263
      float dt,float pitch,InteractionHand hand,float swing,ItemStack item,float equip,
      PoseStack pose,SubmitNodeCollector out,int light,CallbackInfo ci){ Port.hand(pose,hand); }

  @Inject(method="submitArmWithItem",at=@At("RETURN"))
  private void zl$restore(
      PlayerRenderState p,FirstPersonHandsAndItemsRenderState hands, // MC263
      net.minecraft.client.player.AbstractClientPlayer p, // PRE263
      float dt,float pitch,InteractionHand hand,float swing,ItemStack item,float equip,
      PoseStack pose,SubmitNodeCollector out,int light,CallbackInfo ci){ pose.popPose(); }
}

@Mixin(MultiPlayerGameMode.class)
abstract class AttackFx {
  @Inject(method="attack",at=@At("HEAD"))
  private void zl$hit(Player player,Entity target,CallbackInfo ci){Port.attack(target);}
}

@Mixin(LocalPlayer.class)
abstract class CritFx {
  @Inject(method="crit",at=@At("HEAD"))
  private void zl$crit(Entity target,CallbackInfo ci){Port.crit(target.getId());}
}

@Mixin(ClientPacketListener.class)
abstract class PacketFx {
  @Inject(method="handleAnimate",at=@At("TAIL"))
  private void zl$confirm(ClientboundAnimatePacket p,CallbackInfo ci){
    if(p.getAction()==ClientboundAnimatePacket.CRITICAL_HIT)Port.crit(p.getId());
  }
}
