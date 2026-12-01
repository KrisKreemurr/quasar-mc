package net.neoforged.neoforge.common.extensions;

import net.minecraft.data.tags.TagAppender;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagEntry;
import net.minecraft.tags.TagKey;

public interface ITagAppenderExtension<T> {
   private TagAppender<T> self() {
      return (TagAppender<T>)this;
   }

   default TagAppender<T> addTags(TagKey<T>... values) {
      TagAppender<T> appender = this.self();

      for (TagKey<T> value : values) {
         appender.addTag(value);
      }

      return appender;
   }

   default TagAppender<T> addOptionalTags(TagKey<T>... values) {
      TagAppender<T> appender = this.self();

      for (TagKey<T> value : values) {
         appender.addOptionalTag(value);
      }

      return appender;
   }

   TagAppender<T> add(TagEntry var1);

   default TagAppender<T> replace() {
      return this.replace(true);
   }

   TagAppender<T> replace(boolean var1);

   TagAppender<T> remove(ResourceKey<T> var1);

   default TagAppender<T> remove(ResourceKey<T> firstE, ResourceKey<T>... es) {
      this.remove(firstE);

      for (ResourceKey<T> e : es) {
         this.remove(e);
      }

      return this.self();
   }

   TagAppender<T> remove(TagKey<T> var1);

   default TagAppender<T> remove(TagKey<T> first, TagKey<T>... tags) {
      this.remove(first);

      for (TagKey<T> tag : tags) {
         this.remove(tag);
      }

      return this.self();
   }
}
