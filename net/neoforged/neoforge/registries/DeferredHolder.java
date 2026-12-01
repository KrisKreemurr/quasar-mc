package net.neoforged.neoforge.registries;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderOwner;
import net.minecraft.core.Registry;
import net.minecraft.core.Holder.Reference;
import net.minecraft.core.Holder.Reference.Type;
import net.minecraft.core.HolderLookup.RegistryLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import org.jspecify.annotations.Nullable;

public class DeferredHolder<R, T extends R> extends Reference<R> implements Supplier<T> {
   @Nullable
   private Holder<R> holder;

   public static <R, T extends R> DeferredHolder<R, T> create(ResourceKey<? extends Registry<R>> registryKey, Identifier valueName) {
      return create(ResourceKey.create(registryKey, valueName));
   }

   public static <R, T extends R> DeferredHolder<R, T> create(Identifier registryName, Identifier valueName) {
      return create(ResourceKey.createRegistryKey(registryName), valueName);
   }

   public static <R, T extends R> DeferredHolder<R, T> create(ResourceKey<R> key) {
      return new DeferredHolder<>(key);
   }

   protected DeferredHolder(ResourceKey<R> key) {
      Objects.requireNonNull(key);
      Registry<R> registry = (Registry<R>)BuiltInRegistries.REGISTRY.getValue(key.registry());
      super(Type.STAND_ALONE, registry, key, null);
      this.holder = null;
      this.bind(false);
   }

   public T value() {
      this.bind(true);
      if (this.holder == null) {
         throw new NullPointerException("Trying to access unbound value: " + this.key());
      } else {
         return (T)this.holder.value();
      }
   }

   @Override
   public T get() {
      return this.value();
   }

   public Optional<T> asOptional() {
      return this.isBound() ? Optional.of(this.value()) : Optional.empty();
   }

   @Nullable
   public RegistryLookup<R> unwrapLookup() {
      return (Registry)BuiltInRegistries.REGISTRY.getValue(this.key().registry());
   }

   protected final void bind(boolean throwOnMissingRegistry) {
      if (this.holder == null) {
         RegistryLookup<R> registry = this.unwrapLookup();
         if (registry != null) {
            this.holder = (Holder<R>)registry.get(this.key()).orElse(null);
         } else if (throwOnMissingRegistry) {
            throw new IllegalStateException("Registry not present for " + this + ": " + this.key().registry());
         }
      }
   }

   public Identifier getId() {
      return this.key().identifier();
   }

   @Override
   public String toString() {
      return String.format(Locale.ENGLISH, "DeferredHolder{%s}", this.key());
   }

   public boolean isBound() {
      this.bind(false);
      return this.holder != null && this.holder.isBound();
   }

   public boolean areComponentsBound() {
      this.bind(false);
      return this.holder != null && this.holder.areComponentsBound();
   }

   public DataComponentMap components() {
      this.bind(true);
      return this.holder != null ? this.holder.components() : DataComponentMap.EMPTY;
   }

   public boolean is(TagKey<R> tag) {
      this.bind(false);
      return this.holder != null && this.holder.is(tag);
   }

   @Deprecated
   public boolean is(Holder<R> holder) {
      this.bind(false);
      return this.holder != null && this.holder.is(holder);
   }

   public Stream<TagKey<R>> tags() {
      this.bind(false);
      return this.holder != null ? this.holder.tags() : Stream.empty();
   }

   public boolean canSerializeIn(HolderOwner<R> owner) {
      this.bind(false);
      return this.holder != null && this.holder.canSerializeIn(owner);
   }

   public Holder<R> getDelegate() {
      this.bind(false);
      return (Holder<R>)(this.holder != null ? this.holder.getDelegate() : this);
   }
}
