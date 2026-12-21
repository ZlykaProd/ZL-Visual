package ru.zlyka.visuals;

import static ru.zlyka.visuals.Feature.*;
import static ru.zlyka.visuals.ZL.*;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.fabricmc.fabric.api.event.player.*;
import net.minecraft.client.*;
import net.minecraft.client.network.*;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.*;
import net.minecraft.item.*;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.*;
import net.minecraft.util.hit.*;
import net.minecraft.util.math.*;

final class Helpers {
  static OtherClientPlayerEntity dummy;
  static int combat, worldAge, crouch, timer;
  static String killer = "";
  private static int respawn, refillSlot = -1, delay;
  private static ItemStack refill = ItemStack.EMPTY;
  private static float lastHp = -1;

  static void register() {
    AttackEntityCallback.EVENT.register(
        (p, w, hand, entity, hit) -> {
          if (!w.isClient() || p != MinecraftClient.getInstance().player) return ActionResult.PASS;
          if (entity != dummy) return ActionResult.PASS;
          Feedback.watch(dummy);
          float damage = Math.max(1, p.getAttackCooldownProgress(.5f) * 5);
          dummy.setHealth(Math.max(0, dummy.getHealth() - damage));
          dummy.hurtTime = 9;
          p.swingHand(hand);
          return ActionResult.FAIL;
        });
    UseEntityCallback.EVENT.register(
        (p, w, h, e, hit) -> w.isClient() && e == dummy ? ActionResult.FAIL : ActionResult.PASS);
    UseBlockCallback.EVENT.register(
        (p, w, h, hit) -> {
          if (w.isClient()
              && p == MinecraftClient.getInstance().player
              && p.getStackInHand(h).getItem() instanceof BlockItem) {
            if (PLACE.on()) Scene.placement(w, hit);
            if (REFILL.on() && h == Hand.MAIN_HAND && p.getStackInHand(h).getCount() == 1) {
              refillSlot = p.getInventory().getSelectedSlot();
              refill = p.getStackInHand(h).copy();
              delay = 6;
            }
          }
          return ActionResult.PASS;
        });
    AttackBlockCallback.EVENT.register(
        (p, w, hand, pos, face) -> {
          if (!w.isClient()
              || p != MinecraftClient.getInstance().player
              || p.isCreative()
              || p.isSpectator()) return ActionResult.PASS;
          if (AUTO_TOOL.on() && !p.isUsingItem()) {
            var block = w.getBlockState(pos);
            float best = 1;
            int slot = -1;
            for (int i = 0; i < 9; i++) {
              var it = p.getInventory().getStack(i);
              if (protectedTool(it)) continue;
              float speed = it.getMiningSpeedMultiplier(block);
              if (speed > best) {
                best = speed;
                slot = i;
              }
            }
            if (slot >= 0) p.getInventory().setSelectedSlot(slot);
          }
          return protectedTool(p.getMainHandStack()) ? ActionResult.FAIL : ActionResult.PASS;
        });
    net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents.BEFORE_TRANSLUCENT.register(
        Scene::draw);
  }

  static boolean protectedTool(ItemStack it) {
    return SAVE.on() && it.isDamageable() && it.getMaxDamage() - it.getDamage() <= cfg.saveLimit;
  }

  static void reset() {
    if (dummy != null
        && dummy.getEntityWorld() instanceof net.minecraft.client.world.ClientWorld w
        && w.getEntityById(dummy.getId()) == dummy)
      w.removeEntity(dummy.getId(), Entity.RemovalReason.DISCARDED);
    dummy = null;
    respawn = combat = worldAge = delay = 0;
    lastHp = -1;
    killer = "";
    refill = ItemStack.EMPTY;
    Scene.reset();
  }

  static boolean ready(MinecraftClient c) {
    var p = c.player;
    return p != null
        && p.isAlive()
        && !p.isSpectator()
        && c.currentScreen == null
        && c.isWindowFocused()
        && c.interactionManager != null
        && !p.isUsingItem()
        && p.currentScreenHandler == p.playerScreenHandler
        && p.currentScreenHandler.getCursorStack().isEmpty();
  }

  private static void swap(MinecraftClient c, int slot, int hotbar) {
    c.interactionManager.clickSlot(
        c.player.playerScreenHandler.syncId, slot, hotbar, SlotActionType.SWAP, c.player);
  }

  static void run(Feature f) {
    var c = MinecraftClient.getInstance();
    if (f == TIMER) {
      timer = timer > 0 ? 0 : cfg.timerSeconds * 20;
      note(timer == 0 ? "Таймер остановлен" : "Отсчёт " + cfg.timerSeconds + " с");
      return;
    }
    if (f == COMMAND) {
      if (c.currentScreen == null && !Views.stream())
        c.setScreen(new net.minecraft.client.gui.screen.ChatScreen(cfg.draft, false));
      return;
    }
    if (f == MUSIC) {
      var tracker = c.getMusicTracker();
      var music = c.getMusicInstance();
      if (tracker.getCurrentMusicTranslationKey() != null) tracker.stop();
      else if (music != null) tracker.play(music);
      else note("Сейчас нет музыки");
      return;
    }
    if (f == CLIP) {
      Recall.save(c);
      return;
    }
    if (f == SOUND) {
      c.setScreen(
          new net.minecraft.client.gui.screen.option.SoundOptionsScreen(
              c.currentScreen, c.options));
      return;
    }
    if (f == CLOSET) {
      var screen = new Panel();
      c.setScreen(screen);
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
    boolean wantWings = !p.getEquippedStack(EquipmentSlot.CHEST).isOf(Items.ELYTRA);
    var chest = p.playerScreenHandler.getSlot(6);
    if (!chest.canTakeItems(p)) {
      note("Нагрудник заблокирован");
      return;
    }
    for (int i = 0; i < 36; i++) {
      var it = inv.getStack(i);
      if (it.isEmpty()
          || it.isOf(Items.ELYTRA) != wantWings
          || p.getPreferredEquipmentSlot(it) != EquipmentSlot.CHEST
          || !chest.canInsert(it)) continue;
      int bar = i < 9 ? i : inv.getSelectedSlot();
      if (i >= 9) swap(c, i, bar);
      swap(c, 6, bar);
      if (i >= 9) swap(c, i, bar);
      return;
    }
    note(wantWings ? "Нет элитр" : "Нет нагрудника");
  }

  static void tick(MinecraftClient c) {
    var p = c.player;
    var w = c.world;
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
      var src = p.getRecentDamageSource();
      var a = src == null ? null : src.getAttacker();
      if (a == null) a = p.getAttacker();
      killer = a == null ? "" : a.getName().getString();
      if (now <= 0 && KILLER.on() && !STREAM.on() && !killer.isEmpty())
        p.sendMessage(net.minecraft.text.Text.literal("ZL  •  " + killer), false);
    }
    lastHp = now;
    if (dummy != null && (!DUMMY.on() || !dummy.isAlive() || dummy.isRemoved())) {
      if (w.getEntityById(dummy.getId()) == dummy)
        w.removeEntity(dummy.getId(), Entity.RemovalReason.DISCARDED);
      dummy = null;
      respawn = cfg.dummyDelay * 20;
    }
    if (c.isInSingleplayer() && DUMMY.on() && dummy == null && p.isAlive() && respawn-- <= 0) {
      var pos = p.getEntityPos().add(Vec3d.fromPolar(0, p.getYaw()).multiply(2.5));
      dummy = new OtherClientPlayerEntity(w, new GameProfile(UUID.randomUUID(), "ZL_Training"));
      dummy.refreshPositionAndAngles(pos.x, pos.y, pos.z, p.getYaw() + 180, 0);
      dummy.setHealth(20);
      w.addEntity(dummy);
    }
    Scene.tick(c);
    if (delay > 0
        && --delay == 0
        && REFILL.on()
        && ready(c)
        && p.getInventory().getStack(refillSlot).isEmpty()) {
      for (int i = 9; i < 36; i++)
        if (ItemStack.areItemsAndComponentsEqual(refill, p.getInventory().getStack(i))) {
          swap(c, i, refillSlot);
          break;
        }
    }
    if (!ready(c)) return;
    if (EXP.on()
        && p.getMainHandStack().isOf(Items.EXPERIENCE_BOTTLE)
        && c.options.useKey.isPressed()
        && worldAge % 2 == 0) c.interactionManager.interactItem(p, Hand.MAIN_HAND);
    if (CLICK.on()
        && c.options.attackKey.isPressed()
        && worldAge % cfg.repeatDelay == 0
        && c.crosshairTarget instanceof EntityHitResult)
      KeyBinding.onKeyPressed(
          InputUtil.fromTranslationKey(c.options.attackKey.getBoundKeyTranslationKey()));
  }

  static boolean edge() {
    var c = MinecraftClient.getInstance();
    var p = c.player;
    if (!SAFE.on()
        || p == null
        || !p.isOnGround()
        || p.isSpectator()
        || p.hasVehicle()
        || p.getAbilities().flying
        || c.currentScreen != null
        || c.options.jumpKey.isPressed()) return false;
    var v = p.getVelocity();
    var box = p.getBoundingBox().contract(.13, 0, .13).offset(v.x * 1.6, -.52, v.z * 1.6);
    return c.world.isSpaceEmpty(p, box);
  }
}
