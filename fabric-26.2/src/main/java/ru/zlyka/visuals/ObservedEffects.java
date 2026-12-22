package ru.zlyka.visuals;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Estimates for visible item use only. Actual effect data from the server takes priority. */
final class ObservedEffects {
  private record Key(
      UUID player, net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> effect) {}

  private record Estimate(int until, int amplifier) {}

  private final Map<Key, Estimate> estimates = new LinkedHashMap<>();
  private int clock;

  void clear() {
    estimates.clear();
    clock = 0;
  }

  void tick() {
    if (++clock % 20 == 0) estimates.values().removeIf(t -> t.until <= clock);
  }

  void observe(net.minecraft.world.entity.player.Player player) {
    net.minecraft.world.item.ItemStack item = player.getUseItem();
    if (item.isEmpty() || player.getUseItemRemainingTicks() > 2 || !player.isUsingItem()) return;
    if (item.is(net.minecraft.world.item.Items.MILK_BUCKET)) {
      estimates.keySet().removeIf(k -> k.player.equals(player.getUUID()));
      return;
    }
    var contents = item.get(net.minecraft.core.component.DataComponents.POTION_CONTENTS);
    if (item.is(net.minecraft.world.item.Items.POTION) && contents != null) {
      float scale =
          item.getOrDefault(net.minecraft.core.component.DataComponents.POTION_DURATION_SCALE, 1f);
      contents.forEachEffect(s -> remember(player, s), scale);
    }
    var meal = item.get(net.minecraft.core.component.DataComponents.CONSUMABLE);
    if (meal != null)
      for (var action : meal.onConsumeEffects()) {
        if (action
                instanceof
                net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect effects
            && effects.probability() >= 1) for (var s : effects.effects()) remember(player, s);
      }
  }

  private void remember(
      net.minecraft.world.entity.player.Player p,
      net.minecraft.world.effect.MobEffectInstance effect) {
    if (effect.getEffect().value().isInstantaneous() || effect.getDuration() <= 0) return;
    var key = new Key(p.getUUID(), effect.getEffect());
    if (estimates.size() >= 128 && !estimates.containsKey(key))
      estimates.remove(estimates.keySet().iterator().next());
    int duration = Math.min(72000, effect.getDuration());
    estimates.put(key, new Estimate(clock + duration, effect.getAmplifier()));
  }

  void append(net.minecraft.world.entity.LivingEntity target, List<String> lines) {
    for (var effect : target.getActiveEffects()) {
      estimates.remove(new Key(target.getUUID(), effect.getEffect()));
      if (lines.size() < 4)
        lines.add(
            label(effect.getEffect(), effect.getAmplifier())
                + "   "
                + Logic.duration(effect.isInfiniteDuration() ? -1 : effect.getDuration()));
    }
    for (var entry : estimates.entrySet()) {
      if (lines.size() >= 4) break;
      Key key = entry.getKey();
      Estimate timer = entry.getValue();
      if (key.player.equals(target.getUUID()) && timer.until > clock)
        lines.add(label(key.effect, timer.amplifier) + "  ≈" + Logic.duration(timer.until - clock));
    }
  }

  private static String label(
      net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> type, int amplifier) {
    return Ink.fit(type.value().getDisplayName().getString(), 90)
        + (amplifier > 0 ? " " + (amplifier + 1) : "");
  }
}
