package net.neoforged.neoforge.common.conditions;

import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter.Provider;
import net.minecraft.core.HolderSet.Named;
import net.minecraft.core.Registry.PendingTags;
import net.minecraft.resources.RegistryOps.RegistryInfoLookup;
import net.minecraft.tags.TagKey;
import net.minecraft.world.flag.FeatureFlagSet;

public class ConditionContext implements ICondition.IContext {
   private final Map<TagKey<?>, List<? extends Holder<?>>> pendingContents = new IdentityHashMap<>();
   private final FeatureFlagSet enabledFeatures;
   private final Provider registries;

   public ConditionContext(List<PendingTags<?>> pendingTags, RegistryInfoLookup context, FeatureFlagSet enabledFeatures) {
      this(pendingTags, context::lookup, enabledFeatures);
   }

   public ConditionContext(List<PendingTags<?>> pendingTags, Provider registries, FeatureFlagSet enabledFeatures) {
      this.registries = registries;
      this.enabledFeatures = enabledFeatures;

      for (PendingTags<?> tags : pendingTags) {
         this.pendingContents.putAll(tags.contents());
      }
   }

   public void clear() {
      this.pendingContents.clear();
   }

   @Override
   public <T> boolean isTagLoaded(TagKey<T> key) {
      return this.registries.get(key).isPresent();
   }

   @Override
   public <T> Collection<Holder<T>> getTag(TagKey<T> key) {
      Optional<List<Holder<T>>> holders = this.registries.get(key).filter(Named::isBound).map(Named::contents);
      if (holders.isPresent()) {
         return holders.get();
      } else {
         List<? extends Holder<?>> contents = this.pendingContents.get(key);
         return (Collection<Holder<T>>)(contents != null ? contents : List.of());
      }
   }

   @Override
   public Provider registries() {
      return this.registries;
   }

   @Override
   public FeatureFlagSet enabledFeatures() {
      return this.enabledFeatures;
   }
}
