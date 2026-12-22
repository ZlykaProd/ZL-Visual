package ru.zlyka.visuals;

import static ru.zlyka.visuals.Feature.*;
import static ru.zlyka.visuals.ZL.*;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.fabricmc.fabric.api.event.player.*;

final class Helpers {
  static net.minecraft.client.player.RemotePlayer dummy;
  static int combat, worldAge, crouch, timer;
  static String killer = "";
  private static int respawn, refillSlot = -1, delay;
  private static net.minecraft.world.item.ItemStack refill =
      net.minecraft.world.item.ItemStack.EMPTY;
  private static float lastHp = -1;

  static void register() {
    AttackEntityCallback.EVENT.register(
        (p, w, hand, entity, hit) -> {
          if (!w.isClientSide() || p != net.minecraft.client.Minecraft.getInstance().player)
            return net.minecraft.world.InteractionResult.PASS;
          if (entity != dummy) return net.minecraft.world.InteractionResult.PASS;
          Feedback.watch(dummy);
          float damage = Math.max(1, p.getAttackStrengthScale(.5f) * 5);
          dummy.setHealth(Math.max(0, dummy.getHealth() - damage));
          dummy.hurtTime = 9;
          p.swing(hand);
          return net.minecraft.world.InteractionResult.FAIL;
        });
    UseEntityCallback.EVENT.register(
        (p, w, h, e, hit) ->
            w.isClientSide() && e == dummy
                ? net.minecraft.world.InteractionResult.FAIL
                : net.minecraft.world.InteractionResult.PASS);
    UseBlockCallback.EVENT.register(
        (p, w, h, hit) -> {
          if (w.isClientSide()
              && p == net.minecraft.client.Minecraft.getInstance().player
              && p.getItemInHand(h).getItem() instanceof net.minecraft.world.item.BlockItem) {
            if (PLACE.on()) Scene.placement(w, hit);
            if (REFILL.on()
                && h == net.minecraft.world.InteractionHand.MAIN_HAND
                && p.getItemInHand(h).getCount() == 1) {
              refillSlot = p.getInventory().getSelectedSlot();
              refill = p.getItemInHand(h).copy();
              delay = 6;
            }
          }
          return net.minecraft.world.InteractionResult.PASS;
        });
    AttackBlockCallback.EVENT.register(
        (p, w, hand, pos, face) -> {
          if (!w.isClientSide()
              || p != net.minecraft.client.Minecraft.getInstance().player
              || p.isCreative()
              || p.isSpectator()) return net.minecraft.world.InteractionResult.PASS;
          if (AUTO_TOOL.on() && !p.isUsingItem()) {
            var block = w.getBlockState(pos);
            float best = 1;
            int slot = -1;
            for (int i = 0; i < 9; i++) {
              var it = p.getInventory().getItem(i);
              if (protectedTool(it)) continue;
              float speed = it.getDestroySpeed(block);
              if (speed > best) {
                best = speed;
                slot = i;
              }
            }
            if (slot >= 0) p.getInventory().setSelectedSlot(slot);
          }
          return protectedTool(p.getMainHandItem())
              ? net.minecraft.world.InteractionResult.FAIL
              : net.minecraft.world.InteractionResult.PASS;
        });
    net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents.COLLECT_SUBMITS.register(
        Scene::draw);
  }

  static boolean protectedTool(net.minecraft.world.item.ItemStack it) {
    return SAVE.on()
        && it.isDamageableItem()
        && it.getMaxDamage() - it.getDamageValue() <= cfg.saveLimit;
  }

  static void reset() {
    if (dummy != null
        && dummy.level() instanceof net.minecraft.client.multiplayer.ClientLevel w
        && w.getEntity(dummy.getId()) == dummy)
      w.removeEntity(dummy.getId(), net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
    dummy = null;
    respawn = combat = worldAge = delay = 0;
    lastHp = -1;
    killer = "";
    refill = net.minecraft.world.item.ItemStack.EMPTY;
    Scene.reset();
  }

  static boolean ready(net.minecraft.client.Minecraft c) {
    var p = c.player;
    return p != null
        && p.isAlive()
        && !p.isSpectator()
        && c.gui.screen() == null
        && c.isWindowActive()
        && c.gameMode != null
        && !p.isUsingItem()
        && p.containerMenu == p.inventoryMenu
        && p.containerMenu.getCarried().isEmpty();
  }

  private static void swap(net.minecraft.client.Minecraft c, int slot, int hotbar) {
    c.gameMode.handleContainerInput(
        c.player.inventoryMenu.containerId,
        slot,
        hotbar,
        net.minecraft.world.inventory.ContainerInput.SWAP,
        c.player);
  }

  static void run(Feature f) {
    var c = net.minecraft.client.Minecraft.getInstance();
    if (f == TIMER) {
      timer = timer > 0 ? 0 : cfg.timerSeconds * 20;
      note(timer == 0 ? "Таймер остановлен" : "Отсчёт " + cfg.timerSeconds + " с");
      return;
    }
    if (f == COMMAND) {
      if (c.gui.screen() == null && !Views.stream())
        c.gui.setScreen(new net.minecraft.client.gui.screens.ChatScreen(cfg.draft, false));
      return;
    }
    if (f == MUSIC) {
      var tracker = c.getMusicManager();
      var music = c.getSituationalMusic();
      if (tracker.getCurrentMusicTranslationKey() != null) tracker.stopPlaying();
      else if (music != null) tracker.startPlaying(music);
      else note("Сейчас нет музыки");
      return;
    }
    if (f == CLIP) {
      Recall.save(c);
      return;
    }
    if (f == SOUND) {
      c.gui.setScreen(
          new net.minecraft.client.gui.screens.options.SoundOptionsScreen(
              c.gui.screen(), c.options));
      return;
    }
    if (f == CLOSET) {
      var screen = new Panel();
      c.gui.setScreen(screen);
      screen.tab(16);
      return;
    }
    if (!ready(c)) return;
    var p = c.player;
    var inv = p.getInventory();
    if (f == FAST) {
      inv.setSelectedSlot(cfg.fastSlot - 1);
      return;
    }
    if (f == SLOTS) {
      if (cfg.swapA != cfg.swapB) swap(c, 35 + cfg.swapA, cfg.swapB - 1);
      return;
    }
    boolean wantWings =
        !p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST)
            .is(net.minecraft.world.item.Items.ELYTRA);
    var chest = p.inventoryMenu.getSlot(6);
    if (!chest.mayPickup(p)) {
      note("Нагрудник заблокирован");
      return;
    }
    for (int i = 0; i < 36; i++) {
      var it = inv.getItem(i);
      if (it.isEmpty()
          || it.is(net.minecraft.world.item.Items.ELYTRA) != wantWings
          || p.getEquipmentSlotForItem(it) != net.minecraft.world.entity.EquipmentSlot.CHEST
          || !chest.mayPlace(it)) continue;
      int bar = i < 9 ? i : inv.getSelectedSlot();
      if (i >= 9) swap(c, i, bar);
      swap(c, 6, bar);
      if (i >= 9) swap(c, i, bar);
      return;
    }
    note(wantWings ? "Нет элитр" : "Нет нагрудника");
  }

  static void tick(net.minecraft.client.Minecraft c) {
    var p = c.player;
    var w = c.level;
    worldAge++;
    if (timer > 0 && --timer == 0) {
      note("Время вышло");
      Feedback.play(c);
    }
    if (crouch > 0) crouch--;
    Visuals.season(c);
    if (combat > 0) combat--;
    float now = p.getHealth();
    if (now < lastHp) {
      combat = cfg.guardTime * 20;
      var src = p.getLastDamageSource();
      var a = src == null ? null : src.getEntity();
      if (a == null) a = p.getLastHurtByMob();
      killer = a == null ? "" : a.getName().getString();
      if (now <= 0 && KILLER.on() && !STREAM.on() && !killer.isEmpty())
        p.sendSystemMessage(net.minecraft.network.chat.Component.literal("ZL  •  " + killer));
    }
    lastHp = now;
    if (dummy != null && (!DUMMY.on() || !dummy.isAlive() || dummy.isRemoved())) {
      if (w.getEntity(dummy.getId()) == dummy)
        w.removeEntity(dummy.getId(), net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
      dummy = null;
      respawn = cfg.dummyDelay * 20;
    }
    if (c.isLocalServer() && DUMMY.on() && dummy == null && p.isAlive() && respawn-- <= 0) {
      var pos =
          p.position()
              .add(net.minecraft.world.phys.Vec3.directionFromRotation(0, p.getYRot()).scale(2.5));
      dummy =
          new net.minecraft.client.player.RemotePlayer(
              w, new GameProfile(UUID.randomUUID(), "ZL_Training"));
      dummy.snapTo(pos.x, pos.y, pos.z, p.getYRot() + 180, 0);
      dummy.setHealth(20);
      w.addEntity(dummy);
    }
    Scene.tick(c);
    if (delay > 0
        && --delay == 0
        && REFILL.on()
        && ready(c)
        && p.getInventory().getItem(refillSlot).isEmpty()) {
      for (int i = 9; i < 36; i++)
        if (net.minecraft.world.item.ItemStack.isSameItemSameComponents(
            refill, p.getInventory().getItem(i))) {
          swap(c, i, refillSlot);
          break;
        }
    }
    if (!ready(c)) return;
    if (EXP.on()
        && p.getMainHandItem().is(net.minecraft.world.item.Items.EXPERIENCE_BOTTLE)
        && c.options.keyUse.isDown()
        && worldAge % 2 == 0) c.gameMode.useItem(p, net.minecraft.world.InteractionHand.MAIN_HAND);
    if (CLICK.on()
        && c.options.keyAttack.isDown()
        && worldAge % cfg.repeatDelay == 0
        && c.hitResult instanceof net.minecraft.world.phys.EntityHitResult)
      net.minecraft.client.KeyMapping.click(
          com.mojang.blaze3d.platform.InputConstants.getKey(c.options.keyAttack.saveString()));
  }

  static boolean edge() {
    var c = net.minecraft.client.Minecraft.getInstance();
    var p = c.player;
    if (!SAFE.on()
        || p == null
        || !p.onGround()
        || p.isSpectator()
        || p.isPassenger()
        || p.getAbilities().flying
        || c.gui.screen() != null
        || c.options.keyJump.isDown()) return false;
    var v = p.getDeltaMovement();
    var box = p.getBoundingBox().deflate(.13, 0, .13).move(v.x * 1.6, -.52, v.z * 1.6);
    return c.level.noCollision(p, box);
  }
}
