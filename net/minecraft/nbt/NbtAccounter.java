package net.minecraft.nbt;

import com.google.common.annotations.VisibleForTesting;
import org.jetbrains.annotations.Contract;
import org.jspecify.annotations.Nullable;

public class NbtAccounter {
   public static final int DEFAULT_NBT_QUOTA = 2097152;
   public static final int UNCOMPRESSED_NBT_QUOTA = 104857600;
   private static final int MAX_STACK_DEPTH = 512;
   private final long quota;
   private long usage;
   private final int maxDepth;
   private int depth;

   public NbtAccounter(long quota, int maxDepth) {
      this.quota = quota;
      this.maxDepth = maxDepth;
   }

   public static NbtAccounter create(long quota) {
      return new NbtAccounter(quota, 512);
   }

   public static NbtAccounter defaultQuota() {
      return new NbtAccounter(2097152L, 512);
   }

   public static NbtAccounter uncompressedQuota() {
      return new NbtAccounter(104857600L, 512);
   }

   public static NbtAccounter unlimitedHeap() {
      return new NbtAccounter(Long.MAX_VALUE, 512);
   }

   public void accountBytes(long bytesPerEntry, long count) {
      this.accountBytes(bytesPerEntry * count);
   }

   public void accountBytes(long size) {
      if (size < 0L) {
         throw new IllegalArgumentException("Tried to account NBT tag with negative size: " + size);
      } else if (this.usage + size > this.quota) {
         throw new NbtAccounterException(
            "Tried to read NBT tag that was too big; tried to allocate: " + this.usage + " + " + size + " bytes where max allowed: " + this.quota
         );
      } else {
         this.usage += size;
      }
   }

   public void pushDepth() {
      if (this.depth >= this.maxDepth) {
         throw new NbtAccounterException("Tried to read NBT tag with too high complexity, depth > " + this.maxDepth);
      } else {
         this.depth++;
      }
   }

   public void popDepth() {
      if (this.depth <= 0) {
         throw new NbtAccounterException("NBT-Accounter tried to pop stack-depth at top-level");
      } else {
         this.depth--;
      }
   }

   @Contract("!null->!null")
   @Nullable
   public String readUTF(@Nullable String data) {
      this.accountBytes(2L);
      if (data == null) {
         return null;
      } else {
         int len = data.length();
         int utflen = 0;

         for (int i = 0; i < len; i++) {
            int c = data.charAt(i);
            if (c >= 1 && c <= 127) {
               utflen++;
            } else if (c > 2047) {
               utflen += 3;
            } else {
               utflen += 2;
            }
         }

         this.accountBytes(utflen);
         return data;
      }
   }

   @VisibleForTesting
   public long getUsage() {
      return this.usage;
   }

   @VisibleForTesting
   public int getDepth() {
      return this.depth;
   }
}
