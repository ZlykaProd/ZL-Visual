package ru.zlyka.visuals;

import static ru.zlyka.visuals.ZL.cfg;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.component.type.PotionContentsComponent;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.potion.Potions;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import ru.zlyka.visuals.mixin.BobberAccessor;

/** Only one action may own the main hand. No inventory packets or synthetic key presses. */
final class Actions {
  private int oldSlot = -1, usingSlot = -1, elapsed, wait, nextPotion, rodDelay;
  private ClientPlayerEntity owner;
  private boolean drinking;
  private int lastBobber = -1;

  boolean using(MinecraftClient c) {
    return owner != null
        && owner == c.player
        && c.currentScreen == null
        && owner.isUsingItem()
        && owner.getInventory().getSelectedSlot() == usingSlot
        && owner.getActiveHand() == Hand.MAIN_HAND;
  }

  private void finish(MinecraftClient c, boolean cancel) {
    if (owner != null && owner == c.player) {
      var inv = owner.getInventory();
      if (cancel
          && owner.isUsingItem()
          && owner.getActiveHand() == Hand.MAIN_HAND
          && c.interactionManager != null) c.interactionManager.stopUsingItem(owner);
      if (inv.getSelectedSlot() == usingSlot) inv.setSelectedSlot(oldSlot);
    }
    owner = null;
    elapsed = 0;
    wait = 8;
  }

  void reset(MinecraftClient c) {
    finish(c, true);
    nextPotion = rodDelay = 0;
    lastBobber = -1;
  }

  void tick(MinecraftClient c) {
    var p = c.player;
    if (wait > 0) wait--;
    if (nextPotion > 0) nextPotion--;
    if (rodDelay > 0) rodDelay--;
    if (p == null
        || !p.isAlive()
        || p.isSpectator()
        || c.interactionManager == null
        || c.currentScreen != null
        || c.isPaused()
        || !c.isWindowFocused()
        || c.options.attackKey.isPressed()) {
      if (owner != null) finish(c, true);
      return;
    }
    if (owner != null) {
      if (!using(c) || ++elapsed > 85 || !(drinking ? cfg.potion : cfg.eat)) finish(c, true);
      return;
    }
    if (wait > 0
        || c.options.useKey.isPressed()
        || p.isUsingItem()
        || c.interactionManager.isBreakingBlock()) return;
    if (cfg.potion
        && nextPotion == 0
        && p.getHealth() <= cfg.heal
        && p.getHealth() < p.getMaxHealth()) {
      int slot = findPotion(p);
      if (slot >= 0) {
        start(c, slot, true);
        nextPotion = 95;
        return;
      }
    }
    if (cfg.eat && p.canConsume(false) && p.getHungerManager().getFoodLevel() <= cfg.hunger) {
      int slot = findMeal(p);
      if (slot >= 0) {
        start(c, slot, false);
        return;
      }
    }
    if (cfg.fish && rodDelay == 0 && p.getMainHandStack().isOf(Items.FISHING_ROD)) {
      ItemStack rod = p.getMainHandStack();
      if (rod.getMaxDamage() - rod.getDamage() <= 2
          || p.getItemCooldownManager().isCoolingDown(rod)) return;
      var bob = p.fishHook;
      // Only cast with a clear view of water. Do not reel in hooked entities.
      if (bob == null) {
        if (c.crosshairTarget instanceof EntityHitResult
            || !(p.raycast(32, 1, true) instanceof BlockHitResult hit)
            || hit.getType() != HitResult.Type.BLOCK
            || !c.world.getFluidState(hit.getBlockPos()).isIn(FluidTags.WATER)) {
          rodDelay = 5;
          return;
        }
      } else if (bob.getHookedEntity() != null) return;
      if (bob == null || (bob.getId() != lastBobber && ((BobberAccessor) bob).zl$caught())) {
        if (c.interactionManager.interactItem(p, Hand.MAIN_HAND).isAccepted()) {
          p.swingHand(Hand.MAIN_HAND);
          lastBobber = bob == null ? -1 : bob.getId();
        }
        rodDelay = bob == null ? 24 : cfg.rodPause;
      }
    }
  }

  private void start(MinecraftClient c, int slot, boolean potion) {
    var p = c.player;
    var inv = p.getInventory();
    oldSlot = inv.getSelectedSlot();
    usingSlot = slot;
    drinking = potion;
    owner = p;
    inv.setSelectedSlot(slot);
    if (!c.interactionManager.interactItem(p, Hand.MAIN_HAND).isAccepted() || !p.isUsingItem())
      finish(c, true);
  }

  private static int findPotion(ClientPlayerEntity p) {
    int fallback = -1;
    for (int i = 0; i < 9; i++) {
      ItemStack stack = p.getInventory().getStack(i);
      if (!stack.isOf(Items.POTION) || p.getItemCooldownManager().isCoolingDown(stack)) continue;
      PotionContentsComponent brew = stack.get(DataComponentTypes.POTION_CONTENTS);
      if (brew == null || !brew.customEffects().isEmpty()) continue;
      if (brew.matches(Potions.HEALING) || brew.matches(Potions.STRONG_HEALING)) return i;
      if (!p.hasStatusEffect(StatusEffects.REGENERATION)
          && (brew.matches(Potions.REGENERATION)
              || brew.matches(Potions.LONG_REGENERATION)
              || brew.matches(Potions.STRONG_REGENERATION))) fallback = i;
    }
    return fallback;
  }

  private static int findMeal(ClientPlayerEntity p) {
    int choice = -1;
    float best = 0;
    for (int i = 0; i < 9; i++) {
      ItemStack s = p.getInventory().getStack(i);
      FoodComponent food = s.get(DataComponentTypes.FOOD);
      if (food == null
          || p.getItemCooldownManager().isCoolingDown(s)
          || s.isOf(Items.GOLDEN_APPLE)
          || s.isOf(Items.ENCHANTED_GOLDEN_APPLE)
          || s.isOf(Items.CHORUS_FRUIT)
          || s.isOf(Items.SUSPICIOUS_STEW)
          || s.isOf(Items.SPIDER_EYE)
          || s.isOf(Items.PUFFERFISH)
          || s.isOf(Items.ROTTEN_FLESH)
          || s.isOf(Items.POISONOUS_POTATO)
          || s.isOf(Items.CHICKEN)) continue;
      float score =
          Math.min(food.nutrition(), 20 - p.getHungerManager().getFoodLevel())
              + .35f * food.saturation();
      if (score > best) {
        best = score;
        choice = i;
      }
    }
    return choice;
  }

  static boolean shift(MinecraftClient c) {
    var p = c.player;
    return cfg.shift
        && p != null
        && c.currentScreen == null
        && c.isWindowFocused()
        && !p.isSpectator()
        && p.fallDistance > 0
        && !p.isOnGround()
        && !p.isClimbing()
        && !p.isTouchingWater()
        && !p.hasBlindnessEffect()
        && !p.hasVehicle()
        && !p.isGliding()
        && !p.getAbilities().flying
        && p.getAttackCooldownProgress(.5f) >= cfg.shiftCharge * .01f
        && c.crosshairTarget instanceof EntityHitResult hit
        && hit.getEntity() instanceof LivingEntity living
        && living.isAlive();
  }
}
