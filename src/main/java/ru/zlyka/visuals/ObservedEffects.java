package ru.zlyka.visuals;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.consume.ApplyEffectsConsumeEffect;
import net.minecraft.registry.entry.RegistryEntry;

/** Estimates for visible item use only. Actual effect data from the server takes priority. */
final class ObservedEffects {
  private record Key(UUID player, RegistryEntry<StatusEffect> effect) {}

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

  void observe(PlayerEntity player) {
    ItemStack item = player.getActiveItem();
    if (item.isEmpty() || player.getItemUseTimeLeft() > 2 || !player.isUsingItem()) return;
    if (item.isOf(Items.MILK_BUCKET)) {
      estimates.keySet().removeIf(k -> k.player.equals(player.getUuid()));
      return;
    }
    var contents = item.get(DataComponentTypes.POTION_CONTENTS);
    if (item.isOf(Items.POTION) && contents != null) {
      float scale = item.getOrDefault(DataComponentTypes.POTION_DURATION_SCALE, 1f);
      contents.forEachEffect(s -> remember(player, s), scale);
    }
    var meal = item.get(DataComponentTypes.CONSUMABLE);
    if (meal != null)
      for (var action : meal.onConsumeEffects()) {
        if (action instanceof ApplyEffectsConsumeEffect effects && effects.probability() >= 1)
          for (var s : effects.effects()) remember(player, s);
      }
  }

  private void remember(PlayerEntity p, StatusEffectInstance effect) {
    if (effect.getEffectType().value().isInstant() || effect.getDuration() <= 0) return;
    var key = new Key(p.getUuid(), effect.getEffectType());
    if (estimates.size() >= 128 && !estimates.containsKey(key))
      estimates.remove(estimates.keySet().iterator().next());
    int duration = Math.min(72000, effect.getDuration());
    estimates.put(key, new Estimate(clock + duration, effect.getAmplifier()));
  }

  void append(LivingEntity target, List<String> lines) {
    for (var effect : target.getStatusEffects()) {
      estimates.remove(new Key(target.getUuid(), effect.getEffectType()));
      if (lines.size() < 4)
        lines.add(
            label(effect.getEffectType(), effect.getAmplifier())
                + "   "
                + Logic.duration(effect.isInfinite() ? -1 : effect.getDuration()));
    }
    for (var entry : estimates.entrySet()) {
      if (lines.size() >= 4) break;
      Key key = entry.getKey();
      Estimate timer = entry.getValue();
      if (key.player.equals(target.getUuid()) && timer.until > clock)
        lines.add(label(key.effect, timer.amplifier) + "  ≈" + Logic.duration(timer.until - clock));
    }
  }

  private static String label(RegistryEntry<StatusEffect> type, int amplifier) {
    return Ink.fit(type.value().getName().getString(), 90)
        + (amplifier > 0 ? " " + (amplifier + 1) : "");
  }
}
