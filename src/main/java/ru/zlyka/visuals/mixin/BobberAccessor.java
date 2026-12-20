package ru.zlyka.visuals.mixin;

import net.minecraft.entity.projectile.FishingBobberEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(FishingBobberEntity.class)
public interface BobberAccessor {
  @Accessor("caughtFish")
  boolean zl$caught();
}
