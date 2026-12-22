package ru.zlyka.visuals.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(net.minecraft.world.entity.projectile.FishingHook.class)
public interface BobberAccessor {
  @Accessor("biting")
  boolean zl$caught();
}
