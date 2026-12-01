package net.neoforged.neoforge.registries;

import com.mojang.serialization.Codec;
import java.util.Objects;
import java.util.function.Consumer;
import net.minecraft.core.Registry;
import net.minecraft.resources.RegistryValidator;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.RegistryDataLoader.RegistryData;
import org.jspecify.annotations.Nullable;

public final class DatapackRegistryBuilder<T> {
   private final boolean reloadable;
   @Nullable
   private ResourceKey<Registry<T>> key;
   @Nullable
   private Codec<T> codec;
   @Nullable
   private Codec<T> networkCodec;
   private RegistryValidator<T> validator = RegistryValidator.none();
   private Consumer<RegistryBuilder<T>> configurator = var0 -> {};

   DatapackRegistryBuilder(boolean reloadable) {
      this.reloadable = reloadable;
   }

   public DatapackRegistryBuilder<T> key(ResourceKey<Registry<T>> key) {
      this.key = key;
      return this;
   }

   public DatapackRegistryBuilder<T> codec(Codec<T> codec) {
      this.codec = codec;
      return this;
   }

   public DatapackRegistryBuilder<T> networkCodec(Codec<T> networkCodec) {
      if (this.reloadable) {
         throw new IllegalArgumentException("Reloadable datapack registries cannot be synced");
      } else {
         this.networkCodec = networkCodec;
         return this;
      }
   }

   public DatapackRegistryBuilder<T> validator(RegistryValidator<T> validator) {
      this.validator = validator;
      return this;
   }

   public DatapackRegistryBuilder<T> configurator(Consumer<RegistryBuilder<T>> configurator) {
      this.configurator = configurator;
      return this;
   }

   NewDatapackRegistryEvent.RegistryData<T> build() {
      Objects.requireNonNull(this.key, "No registry key specified");
      Objects.requireNonNull(this.codec, "No loading codec specified");
      return new NewDatapackRegistryEvent.RegistryData<>(new RegistryData(this.key, this.codec, this.validator, this.configurator), this.networkCodec);
   }
}
