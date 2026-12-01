package net.neoforged.neoforge.common.util;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

public class MemoizedFunction<T, R> implements Function<T, R> {
   protected final Function<T, R> function;
   protected final Map<T, R> cache;

   public static <T, R> MemoizedFunction<T, R> of(Function<T, R> function) {
      return new MemoizedFunction<>(function, new ConcurrentHashMap<>());
   }

   protected MemoizedFunction(Function<T, R> function, Map<T, R> cache) {
      this.function = function;
      this.cache = cache;
   }

   @Override
   public R apply(T t) {
      return this.cache.computeIfAbsent(t, this.function);
   }

   @Override
   public String toString() {
      return "memoize/1[function=" + this.function + ", size=" + this.cache.size() + "]";
   }

   public void clear() {
      this.cache.clear();
   }
}
