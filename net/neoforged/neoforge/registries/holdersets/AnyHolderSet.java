package net.neoforged.neoforge.registries.holdersets;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderOwner;
import net.minecraft.core.Registry;
import net.minecraft.core.HolderLookup.RegistryLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;
import net.neoforged.neoforge.common.NeoForgeMod;

public record AnyHolderSet<T>(ResourceKey<? extends Registry<T>> registryKey, HolderLookup<T> registryLookup) implements ICustomHolderSet<T> {
   public AnyHolderSet(RegistryLookup<T> registryLookup) {
      this(registryLookup.key(), registryLookup);
   }

   @Override
   public HolderSetType type() {
      return (HolderSetType)NeoForgeMod.ANY_HOLDER_SET.value();
   }

   public Iterator<Holder<T>> iterator() {
      return this.stream().iterator();
   }

   public Stream<Holder<T>> stream() {
      return this.registryLookup.listElements().map(Function.identity());
   }

   public int size() {
      return (int)this.stream().count();
   }

   public Either<TagKey<T>, List<Holder<T>>> unwrap() {
      return Either.right(this.stream().toList());
   }

   public Optional<Holder<T>> getRandomElement(RandomSource random) {
      return Util.getRandomSafe(this.stream().toList(), random);
   }

   public Holder<T> get(int i) {
      List<Holder<T>> holders = this.stream().toList();
      Holder<T> holder = i >= holders.size() ? null : holders.get(i);
      if (holder == null) {
         throw new NoSuchElementException("No element " + i + " in registry " + this.registryKey);
      } else {
         return holder;
      }
   }

   public boolean contains(Holder<T> holder) {
      ResourceKey<T> key = holder.keyOrNull();
      return key != null && this.registryLookup().get(key).isPresent();
   }

   public boolean canSerializeIn(HolderOwner<T> holderOwner) {
      return true;
   }

   public Optional<TagKey<T>> unwrapKey() {
      return Optional.empty();
   }

   public boolean isBound() {
      return true;
   }

   @Override
   public String toString() {
      return "AnySet(" + this.registryKey + ")";
   }

   public static class Type implements HolderSetType {
      @Override
      public <T> MapCodec<? extends ICustomHolderSet<T>> makeCodec(
         ResourceKey<? extends Registry<T>> registryKey, Codec<Holder<T>> holderCodec, boolean forceList
      ) {
         return RegistryOps.retrieveRegistryLookup(registryKey).xmap(lookup -> new AnyHolderSet(registryKey, lookup), set -> null);
      }

      @Override
      public <T> StreamCodec<RegistryFriendlyByteBuf, ? extends ICustomHolderSet<T>> makeStreamCodec(final ResourceKey<? extends Registry<T>> registryKey) {
         return new StreamCodec<RegistryFriendlyByteBuf, AnyHolderSet<T>>() {
            {
               Objects.requireNonNull(Type.this);
            }

            public AnyHolderSet<T> decode(RegistryFriendlyByteBuf buf) {
               return new AnyHolderSet<>(registryKey, buf.registryAccess().lookupOrThrow(registryKey));
            }

            public void encode(RegistryFriendlyByteBuf buf, AnyHolderSet<T> holderSet) {
               ResourceKey<? extends Registry<T>> registryKeyIn = holderSet.registryKey;
               if (!registryKey.equals(registryKeyIn)) {
                  throw new IllegalStateException(
                     "Can not encode " + holderSet + ", expected registry: " + registryKey.registry() + "/" + registryKey.identifier()
                  );
               }
            }
         };
      }
   }
}
