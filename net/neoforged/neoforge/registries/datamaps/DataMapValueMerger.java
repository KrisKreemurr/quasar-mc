package net.neoforged.neoforge.registries.datamaps;

import com.mojang.datafixers.util.Either;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;

@FunctionalInterface
public interface DataMapValueMerger<R, T> {
   T merge(Registry<R> var1, Either<TagKey<R>, ResourceKey<R>> var2, T var3, Either<TagKey<R>, ResourceKey<R>> var4, T var5);

   static <T, R> DataMapValueMerger<R, T> defaultMerger() {
      return (var0, var1, var2, var3, secondValue) -> secondValue;
   }

   static <T, R> DataMapValueMerger<R, List<T>> listMerger() {
      return (var0, var1, firstValue, var3, secondValue) -> {
         List<T> list = new ArrayList<>(firstValue);
         list.addAll(secondValue);
         return list;
      };
   }

   static <T, R, E> DataMapValueMerger<R, T> wrappedListMerger(Function<T, List<E>> unpacker, Function<List<E>, T> packer) {
      return (var2, var3, firstValue, var5, secondValue) -> {
         List<E> list = new ArrayList<>(unpacker.apply(firstValue));
         list.addAll(unpacker.apply(secondValue));
         return packer.apply(list);
      };
   }

   static <T, R> DataMapValueMerger<R, Set<T>> setMerger() {
      return (var0, var1, firstValue, var3, secondValue) -> {
         Set<T> set = new HashSet<>(firstValue);
         set.addAll(secondValue);
         return set;
      };
   }

   static <T, R, E> DataMapValueMerger<R, T> wrappedSetMerger(Function<T, Set<E>> unpacker, Function<Set<E>, T> packer) {
      return (var2, var3, firstValue, var5, secondValue) -> {
         Set<E> set = new HashSet<>(unpacker.apply(firstValue));
         set.addAll(unpacker.apply(secondValue));
         return packer.apply(set);
      };
   }

   static <K, V, R> DataMapValueMerger<R, Map<K, V>> mapMerger() {
      return (var0, var1, firstValue, var3, secondValue) -> {
         Map<K, V> map = new HashMap<>(firstValue);
         map.putAll(secondValue);
         return map;
      };
   }

   static <T, K, V, R> DataMapValueMerger<R, T> wrappedMapMerger(Function<T, Map<K, V>> unpacker, Function<Map<K, V>, T> packer) {
      return (var2, var3, firstValue, var5, secondValue) -> {
         Map<K, V> map = new HashMap<>(unpacker.apply(firstValue));
         map.putAll(unpacker.apply(secondValue));
         return packer.apply(map);
      };
   }
}
