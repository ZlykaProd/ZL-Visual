package ru.zlyka.visuals;

import static ru.zlyka.visuals.ZL.cfg;

import ru.zlyka.visuals.mixin.BobberAccessor;

/** Only one action may own the main hand. No inventory packets or synthetic key presses. */
final class Actions {
  private int oldSlot = -1, usingSlot = -1, elapsed, wait, nextPotion, rodDelay;
  private net.minecraft.client.player.LocalPlayer owner;
  private boolean drinking;
  private int lastBobber = -1;

  boolean using(net.minecraft.client.Minecraft c) {
    return owner != null
        && owner == c.player
        && c.gui.screen() == null
        && owner.isUsingItem()
        && owner.getInventory().getSelectedSlot() == usingSlot
        && owner.getUsedItemHand() == net.minecraft.world.InteractionHand.MAIN_HAND;
  }

  private void finish(net.minecraft.client.Minecraft c, boolean cancel) {
    if (owner != null && owner == c.player) {
      var inv = owner.getInventory();
      if (cancel
          && owner.isUsingItem()
          && owner.getUsedItemHand() == net.minecraft.world.InteractionHand.MAIN_HAND
          && c.gameMode != null) c.gameMode.releaseUsingItem(owner);
      if (inv.getSelectedSlot() == usingSlot) inv.setSelectedSlot(oldSlot);
    }
    owner = null;
    elapsed = 0;
    wait = 8;
  }

  void reset(net.minecraft.client.Minecraft c) {
    finish(c, true);
    nextPotion = rodDelay = 0;
    lastBobber = -1;
  }

  void tick(net.minecraft.client.Minecraft c) {
    var p = c.player;
    if (wait > 0) wait--;
    if (nextPotion > 0) nextPotion--;
    if (rodDelay > 0) rodDelay--;
    if (p == null
        || !p.isAlive()
        || p.isSpectator()
        || c.gameMode == null
        || c.gui.screen() != null
        || c.isPaused()
        || !c.isWindowActive()
        || c.options.keyAttack.isDown()) {
      if (owner != null) finish(c, true);
      return;
    }
    if (owner != null) {
      if (!using(c) || ++elapsed > 85 || !(drinking ? cfg.potion : cfg.eat)) finish(c, true);
      return;
    }
    if (wait > 0 || c.options.keyUse.isDown() || p.isUsingItem() || c.gameMode.isDestroying())
      return;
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
    if (cfg.eat && p.canEat(false) && p.getFoodData().getFoodLevel() <= cfg.hunger) {
      int slot = findMeal(p);
      if (slot >= 0) {
        start(c, slot, false);
        return;
      }
    }
    if (cfg.fish
        && rodDelay == 0
        && p.getMainHandItem().is(net.minecraft.world.item.Items.FISHING_ROD)) {
      net.minecraft.world.item.ItemStack rod = p.getMainHandItem();
      if (rod.getMaxDamage() - rod.getDamageValue() <= 2 || p.getCooldowns().isOnCooldown(rod))
        return;
      var bob = p.fishing;
      // Only cast with a clear view of water. Do not reel in hooked entities.
      if (bob == null) {
        if (c.hitResult instanceof net.minecraft.world.phys.EntityHitResult
            || !(p.pick(32, 1, true) instanceof net.minecraft.world.phys.BlockHitResult hit)
            || hit.getType() != net.minecraft.world.phys.HitResult.Type.BLOCK
            || !c.level.getFluidState(hit.getBlockPos()).is(net.minecraft.tags.FluidTags.WATER)) {
          rodDelay = 5;
          return;
        }
      } else if (bob.getHookedIn() != null) return;
      if (bob == null || (bob.getId() != lastBobber && ((BobberAccessor) bob).zl$caught())) {
        if (c.gameMode.useItem(p, net.minecraft.world.InteractionHand.MAIN_HAND).consumesAction()) {
          p.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
          lastBobber = bob == null ? -1 : bob.getId();
        }
        rodDelay = bob == null ? 24 : cfg.rodPause;
      }
    }
  }

  private void start(net.minecraft.client.Minecraft c, int slot, boolean potion) {
    var p = c.player;
    var inv = p.getInventory();
    oldSlot = inv.getSelectedSlot();
    usingSlot = slot;
    drinking = potion;
    owner = p;
    inv.setSelectedSlot(slot);
    if (!c.gameMode.useItem(p, net.minecraft.world.InteractionHand.MAIN_HAND).consumesAction()
        || !p.isUsingItem()) finish(c, true);
  }

  private static int findPotion(net.minecraft.client.player.LocalPlayer p) {
    int fallback = -1;
    for (int i = 0; i < 9; i++) {
      net.minecraft.world.item.ItemStack stack = p.getInventory().getItem(i);
      if (!stack.is(net.minecraft.world.item.Items.POTION) || p.getCooldowns().isOnCooldown(stack))
        continue;
      net.minecraft.world.item.alchemy.PotionContents brew =
          stack.get(net.minecraft.core.component.DataComponents.POTION_CONTENTS);
      if (brew == null || !brew.customEffects().isEmpty()) continue;
      if (brew.is(net.minecraft.world.item.alchemy.Potions.HEALING)
          || brew.is(net.minecraft.world.item.alchemy.Potions.STRONG_HEALING)) return i;
      if (!p.hasEffect(net.minecraft.world.effect.MobEffects.REGENERATION)
          && (brew.is(net.minecraft.world.item.alchemy.Potions.REGENERATION)
              || brew.is(net.minecraft.world.item.alchemy.Potions.LONG_REGENERATION)
              || brew.is(net.minecraft.world.item.alchemy.Potions.STRONG_REGENERATION)))
        fallback = i;
    }
    return fallback;
  }

  private static int findMeal(net.minecraft.client.player.LocalPlayer p) {
    int choice = -1;
    float best = 0;
    for (int i = 0; i < 9; i++) {
      net.minecraft.world.item.ItemStack s = p.getInventory().getItem(i);
      net.minecraft.world.food.FoodProperties food =
          s.get(net.minecraft.core.component.DataComponents.FOOD);
      if (food == null
          || p.getCooldowns().isOnCooldown(s)
          || s.is(net.minecraft.world.item.Items.GOLDEN_APPLE)
          || s.is(net.minecraft.world.item.Items.ENCHANTED_GOLDEN_APPLE)
          || s.is(net.minecraft.world.item.Items.CHORUS_FRUIT)
          || s.is(net.minecraft.world.item.Items.SUSPICIOUS_STEW)
          || s.is(net.minecraft.world.item.Items.SPIDER_EYE)
          || s.is(net.minecraft.world.item.Items.PUFFERFISH)
          || s.is(net.minecraft.world.item.Items.ROTTEN_FLESH)
          || s.is(net.minecraft.world.item.Items.POISONOUS_POTATO)
          || s.is(net.minecraft.world.item.Items.CHICKEN)) continue;
      float score =
          Math.min(food.nutrition(), 20 - p.getFoodData().getFoodLevel())
              + .35f * food.saturation();
      if (score > best) {
        best = score;
        choice = i;
      }
    }
    return choice;
  }

  static boolean shift(net.minecraft.client.Minecraft c) {
    var p = c.player;
    return cfg.shift
        && p != null
        && c.gui.screen() == null
        && c.isWindowActive()
        && !p.isSpectator()
        && p.fallDistance > 0
        && !p.onGround()
        && !p.onClimbable()
        && !p.isInWater()
        && !p.isMobilityRestricted()
        && !p.isPassenger()
        && !p.isFallFlying()
        && !p.getAbilities().flying
        && p.getAttackStrengthScale(.5f) >= cfg.shiftCharge * .01f
        && c.hitResult instanceof net.minecraft.world.phys.EntityHitResult hit
        && hit.getEntity() instanceof net.minecraft.world.entity.LivingEntity living
        && living.isAlive();
  }
}
