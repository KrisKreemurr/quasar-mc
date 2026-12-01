package net.neoforged.neoforge.registries;

import io.netty.buffer.Unpooled;
import it.unimi.dsi.fastutil.ints.Int2ObjectRBTreeMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectSortedMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectSortedMaps;
import java.util.Collections;
import java.util.Comparator;
import java.util.Map;
import java.util.TreeMap;
import java.util.Map.Entry;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.RegistrationInfo;
import net.minecraft.core.Registry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import org.jspecify.annotations.Nullable;

public class RegistrySnapshot {
   private static final Comparator<Identifier> SORTER = Identifier::compareNamespaced;
   private static final StreamCodec<FriendlyByteBuf, RegistrySnapshot> UNCACHED_STREAM_CODEC = StreamCodec.composite(
      ByteBufCodecs.map(var0 -> new Int2ObjectRBTreeMap(), ByteBufCodecs.VAR_INT, Identifier.STREAM_CODEC),
      registrySnapshot -> registrySnapshot.ids,
      ByteBufCodecs.map(var0 -> new TreeMap<>(SORTER), Identifier.STREAM_CODEC, Identifier.STREAM_CODEC),
      registrySnapshot -> registrySnapshot.aliases,
      RegistrySnapshot::new
   );
   public static final StreamCodec<FriendlyByteBuf, RegistrySnapshot> STREAM_CODEC = new StreamCodec<FriendlyByteBuf, RegistrySnapshot>() {
      public RegistrySnapshot decode(FriendlyByteBuf buf) {
         return (RegistrySnapshot)RegistrySnapshot.UNCACHED_STREAM_CODEC.decode(buf);
      }

      public synchronized void encode(FriendlyByteBuf buf, RegistrySnapshot snapshot) {
         if (snapshot.binary == null) {
            FriendlyByteBuf pkt = new FriendlyByteBuf(Unpooled.buffer());

            try {
               RegistrySnapshot.UNCACHED_STREAM_CODEC.encode(pkt, snapshot);
               snapshot.binary = new byte[pkt.readableBytes()];
               pkt.readBytes(snapshot.binary);
            } finally {
               pkt.release();
            }
         }

         buf.writeBytes(snapshot.binary);
      }
   };
   private final Int2ObjectSortedMap<Identifier> ids;
   private final Int2ObjectSortedMap<Identifier> idsView;
   private final Map<Identifier, Identifier> aliases;
   private final Map<Identifier, Identifier> aliasesView;
   @Nullable
   private final Registry<?> fullBackup;
   @Nullable
   private byte[] binary;

   private RegistrySnapshot(Int2ObjectSortedMap<Identifier> ids, Map<Identifier, Identifier> aliases) {
      this.ids = ids;
      this.aliases = aliases;
      this.idsView = Int2ObjectSortedMaps.unmodifiable(this.ids);
      this.aliasesView = Collections.unmodifiableMap(this.aliases);
      this.binary = null;
      this.fullBackup = null;
   }

   public <T> RegistrySnapshot(Registry<T> registry, boolean full) {
      this.ids = new Int2ObjectRBTreeMap();
      this.aliases = new TreeMap<>(SORTER);
      super();
      this.idsView = Int2ObjectSortedMaps.unmodifiable(this.ids);
      this.aliasesView = Collections.unmodifiableMap(this.aliases);
      this.binary = null;
      registry.keySet().forEach(keyx -> this.ids.put(registry.getId(keyx), keyx));
      this.aliases.putAll(((BaseMappedRegistry)registry).aliases);
      if (full) {
         MappedRegistry<T> backup = new MappedRegistry(registry.key(), registry.registryLifecycle());

         for (Entry<ResourceKey<T>, T> entry : registry.entrySet()) {
            ResourceKey<T> key = entry.getKey();
            T value = entry.getValue();
            backup.register(registry.getId(key), key, value, registry.registrationInfo(key).orElse(RegistrationInfo.BUILT_IN));
         }

         backup.freeze();
         this.fullBackup = backup;
      } else {
         this.fullBackup = null;
      }
   }

   public Int2ObjectSortedMap<Identifier> getIds() {
      return this.idsView;
   }

   public Map<Identifier, Identifier> getAliases() {
      return this.aliasesView;
   }

   @Nullable
   public <T> Registry<T> getFullBackup() {
      return (Registry<T>)this.fullBackup;
   }
}
