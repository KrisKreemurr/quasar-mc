package net.neoforged.neoforge.common.data.internal;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Map.Entry;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Stream;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.predicates.DamagePredicate;
import net.minecraft.advancements.predicates.DamageSourcePredicate;
import net.minecraft.advancements.predicates.ItemPredicate;
import net.minecraft.advancements.predicates.ItemPredicate.Builder;
import net.minecraft.advancements.predicates.entity.EntityEquipmentPredicate;
import net.minecraft.advancements.predicates.entity.EntityPredicate;
import net.minecraft.advancements.predicates.entity.EntitySubPredicate;
import net.minecraft.advancements.predicates.entity.EntityTypePredicate;
import net.minecraft.advancements.triggers.Criterion;
import net.minecraft.advancements.triggers.ItemUsedOnLocationTrigger;
import net.minecraft.advancements.triggers.PlayerHurtEntityTrigger;
import net.minecraft.advancements.triggers.PlayerInteractTrigger;
import net.minecraft.advancements.triggers.ItemUsedOnLocationTrigger.TriggerInstance;
import net.minecraft.advancements.triggers.SimpleCriterionTrigger.SimpleInstance;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.Holder.Reference;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.advancements.AdvancementProvider;
import net.minecraft.data.advancements.AdvancementSubProvider.Factory;
import net.minecraft.data.advancements.packs.VanillaAdvancementProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.data.worldgen.BootstrapContextAccess;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.RegistryOps.RegistryInfoLookup;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.piglin.PiglinAi;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.storage.loot.LootContext.EntityTarget;
import net.minecraft.world.level.storage.loot.predicates.AllOfCondition;
import net.minecraft.world.level.storage.loot.predicates.AnyOfCondition;
import net.minecraft.world.level.storage.loot.predicates.CompositeLootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.InvertedLootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemEntityPropertyCondition;
import net.minecraft.world.level.storage.loot.predicates.MatchTool;
import net.neoforged.fml.util.ObfuscationReflectionHelper;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;
import net.neoforged.neoforge.common.advancements.critereon.ItemAbilityPredicate;
import net.neoforged.neoforge.common.advancements.critereon.PiglinCurrencyItemPredicate;
import net.neoforged.neoforge.common.advancements.critereon.PiglinNeutralArmorEntityPredicate;
import net.neoforged.neoforge.common.advancements.critereon.SnowBootsEntityPredicate;
import net.neoforged.neoforge.common.advancements.critereon.TridentEntityPredicate;
import org.jspecify.annotations.Nullable;

public class NeoForgeAdvancementProvider extends AdvancementProvider {
   public NeoForgeAdvancementProvider() {
      super(getVanillaAdvancementProviders());
   }

   private static List<Factory> getVanillaAdvancementProviders() {
      List<BiFunction<Criterion<?>, BootstrapContextAccess, Criterion<?>>> criteriaReplacers = new ArrayList<>();
      criteriaReplacers.add(
         replaceInteractCriteria(
            Builder.item()
               .withComponents(
                  net.minecraft.advancements.predicates.DataComponentMatchers.Builder.components()
                     .partial(ItemAbilityPredicate.TYPE, new ItemAbilityPredicate(ItemAbilities.SHEARS_REMOVE_ARMOR))
                     .build()
               )
               .build(),
            Items.SHEARS
         )
      );
      criteriaReplacers.add(
         replaceInteractCriteria(
            Builder.item()
               .withComponents(
                  net.minecraft.advancements.predicates.DataComponentMatchers.Builder.components()
                     .partial(PiglinCurrencyItemPredicate.TYPE, PiglinCurrencyItemPredicate.INSTANCE)
                     .build()
               )
               .build(),
            PiglinAi.BARTERING_ITEM
         )
      );
      criteriaReplacers.add(
         replaceLootEntityPredicate(
            helper -> {
               if (helper.clearEquipmentIfMatches(
                  predicate -> {
                     if (predicate.head().filter(item -> predicateMatches(item, ItemTags.PIGLIN_SAFE_ARMOR)).isPresent()) {
                        return true;
                     } else if (predicate.chest().filter(item -> predicateMatches(item, ItemTags.PIGLIN_SAFE_ARMOR)).isPresent()) {
                        return true;
                     } else {
                        return predicate.legs().filter(item -> predicateMatches(item, ItemTags.PIGLIN_SAFE_ARMOR)).isPresent()
                           ? true
                           : predicate.feet().filter(item -> predicateMatches(item, ItemTags.PIGLIN_SAFE_ARMOR)).isPresent();
                     }
                  }
               )) {
                  helper.addSubPredicate(PiglinNeutralArmorEntityPredicate.CODEC, PiglinNeutralArmorEntityPredicate.INSTANCE);
                  return true;
               } else {
                  return false;
               }
            }
         )
      );
      criteriaReplacers.add(replacePlayerHurtEntityCriteria(helper -> {
         if (helper.clearTypeIfMatches(EntityTypes.TRIDENT)) {
            helper.addSubPredicate(TridentEntityPredicate.CODEC, TridentEntityPredicate.INSTANCE);
            return true;
         } else {
            return false;
         }
      }));
      criteriaReplacers.add(replaceLootEntityPredicate(helper -> {
         if (helper.clearEquipmentIfMatches(predicate -> predicate.feet().filter(item -> predicateMatches(item, Items.LEATHER_BOOTS)).isPresent())) {
            helper.addSubPredicate(SnowBootsEntityPredicate.CODEC, SnowBootsEntityPredicate.INSTANCE);
            return true;
         } else {
            return false;
         }
      }));
      List<Factory> subProviders = getPrivateValue(AdvancementProvider.class, (AdvancementProvider)VanillaAdvancementProvider.create(), "subProviders");
      return subProviders.stream()
         .map(vanillaProvider -> ctx -> vanillaProvider.create(new NeoForgeAdvancementProvider.AdvancementRewriteContext(ctx, criteriaReplacers)))
         .toList();
   }

   private static BiFunction<Criterion<?>, BootstrapContextAccess, Criterion<?>> replaceMatchToolCriteria(ItemAbility itemAbility, ItemLike... targetItem) {
      Function<LootItemCondition, LootItemCondition> replacer = condition -> {
         if (condition instanceof MatchTool $b$0) {
            MatchTool var10000 = $b$0;

            try {
               var7 = var10000.predicate();
            } catch (Throwable var6) {
               throw new MatchException(var6.toString(), var6);
            }

            Optional patt1$temp = var7;
            if (patt1$temp.filter(predicate -> predicateMatches(predicate, targetItem)).isPresent()) {
               return new MatchTool(
                  Optional.of(
                     Builder.item()
                        .withComponents(
                           net.minecraft.advancements.predicates.DataComponentMatchers.Builder.components()
                              .partial(ItemAbilityPredicate.TYPE, new ItemAbilityPredicate(itemAbility))
                              .build()
                        )
                        .build()
                  )
               );
            }
         }

         return null;
      };
      return (criterion, var2x) -> {
         if (criterion.trigger() instanceof ItemUsedOnLocationTrigger trigger && criterion.triggerInstance() instanceof TriggerInstance $b$1) {
            TriggerInstance var10000 = $b$1;

            try {
               var14 = var10000.player();
            } catch (Throwable var10) {
               throw new MatchException(var10.toString(), var10);
            }

            Optional patt3$temp = var14;
            var10000 = $b$1;

            try {
               var16 = var10000.location();
            } catch (Throwable var9) {
               throw new MatchException(var9.toString(), var9);
            }

            patt3$temp = var16;
            Holder<LootItemCondition> newLocation = replaceConditions((Holder<LootItemCondition>)patt3$temp.orElse(null), replacer, var0x -> false);
            if (newLocation != null) {
               return new Criterion(trigger, new TriggerInstance(patt3$temp, Optional.of(newLocation)));
            }
         }

         return null;
      };
   }

   private static BiFunction<Criterion<?>, BootstrapContextAccess, Criterion<?>> replaceInteractCriteria(ItemPredicate replacement, ItemLike... targetItem) {
      return (criterion, var3) -> {
         if (criterion.trigger() instanceof PlayerInteractTrigger trigger
            && criterion.triggerInstance() instanceof net.minecraft.advancements.triggers.PlayerInteractTrigger.TriggerInstance $b$1) {
            net.minecraft.advancements.triggers.PlayerInteractTrigger.TriggerInstance var10000 = $b$1;

            try {
               var17 = var10000.player();
            } catch (Throwable var13) {
               throw new MatchException(var13.toString(), var13);
            }

            Optional patt3$temp = var17;
            var10000 = $b$1;

            try {
               var19 = var10000.item();
            } catch (Throwable var12) {
               throw new MatchException(var12.toString(), var12);
            }

            patt3$temp = var19;
            var10000 = $b$1;

            try {
               var21 = var10000.entity();
            } catch (Throwable var11) {
               throw new MatchException(var11.toString(), var11);
            }

            patt3$temp = var21;
            if (patt3$temp.filter(predicate -> predicateMatches(predicate, targetItem)).isPresent()) {
               return new Criterion(
                  trigger, new net.minecraft.advancements.triggers.PlayerInteractTrigger.TriggerInstance(patt3$temp, Optional.of(replacement), patt3$temp)
               );
            }
         }

         return null;
      };
   }

   private static BiFunction<Criterion<?>, BootstrapContextAccess, Criterion<?>> replacePlayerHurtEntityCriteria(
      Predicate<NeoForgeAdvancementProvider.EntityPredicateReplacementHelper> predicateHelper
   ) {
      return (criterion, var2) -> {
         if (criterion.trigger() instanceof PlayerHurtEntityTrigger trigger
            && criterion.triggerInstance() instanceof net.minecraft.advancements.triggers.PlayerHurtEntityTrigger.TriggerInstance $b$1) {
            net.minecraft.advancements.triggers.PlayerHurtEntityTrigger.TriggerInstance var10000 = $b$1;

            try {
               var21 = var10000.player();
            } catch (Throwable var15) {
               throw new MatchException(var15.toString(), var15);
            }

            Optional patt3$temp = var21;
            var10000 = $b$1;

            try {
               var23 = var10000.damage();
            } catch (Throwable var14) {
               throw new MatchException(var14.toString(), var14);
            }

            patt3$temp = var23;
            var10000 = $b$1;

            try {
               var25 = var10000.entity();
            } catch (Throwable var13) {
               throw new MatchException(var13.toString(), var13);
            }

            patt3$temp = var25;
            if (patt3$temp.isPresent()) {
               DamagePredicate damagePredicate = (DamagePredicate)patt3$temp.get();
               if (damagePredicate.type().isPresent()) {
                  DamageSourcePredicate sourcePredicate = (DamageSourcePredicate)damagePredicate.type().get();
                  if (sourcePredicate.directEntity().isPresent()) {
                     NeoForgeAdvancementProvider.EntityPredicateReplacementHelper helper = new NeoForgeAdvancementProvider.EntityPredicateReplacementHelper(
                        (EntityPredicate)sourcePredicate.directEntity().get()
                     );
                     if (predicateHelper.test(helper)) {
                        DamageSourcePredicate replacementSourcePredicate = new DamageSourcePredicate(
                           sourcePredicate.tags(), Optional.of(helper.create()), sourcePredicate.sourceEntity(), sourcePredicate.isDirect()
                        );
                        DamagePredicate replacement = new DamagePredicate(
                           damagePredicate.dealtDamage(),
                           damagePredicate.takenDamage(),
                           damagePredicate.sourceEntity(),
                           damagePredicate.blocked(),
                           Optional.of(replacementSourcePredicate)
                        );
                        return new Criterion(
                           trigger,
                           new net.minecraft.advancements.triggers.PlayerHurtEntityTrigger.TriggerInstance(patt3$temp, Optional.of(replacement), patt3$temp)
                        );
                     }
                  }
               }
            }
         }

         return null;
      };
   }

   private static boolean predicateMatches(ItemPredicate predicate, ItemLike... targets) {
      Optional<HolderSet<Item>> items = predicate.items();
      if (items.isEmpty()) {
         return false;
      } else {
         HolderSet<Item> holders = items.get();

         for (ItemLike target : targets) {
            if (!holders.contains(target.asItem().builtInRegistryHolder())) {
               return false;
            }
         }

         return true;
      }
   }

   private static boolean predicateMatches(ItemPredicate predicate, TagKey<Item> tagKey) {
      return predicate.items().orElse(HolderSet.empty()).unwrapKey().map(k -> k == tagKey).orElse(false);
   }

   private static BiFunction<Criterion<?>, BootstrapContextAccess, Criterion<?>> replaceLootEntityPredicate(
      Predicate<NeoForgeAdvancementProvider.EntityPredicateReplacementHelper> predicateHelper
   ) {
      return replacePlayerPredicate(
         condition -> {
            boolean invert = false;
            if (condition instanceof InvertedLootItemCondition $b$0) {
               InvertedLootItemCondition var10000 = $b$0;

               try {
                  var15 = var10000.term();
               } catch (Throwable var10) {
                  throw new MatchException(var10.toString(), var10);
               }

               Holder patt1$temp = var15;
               condition = (LootItemCondition)patt1$temp.value();
               invert = true;
            }

            if (condition instanceof LootItemEntityPropertyCondition $b$2) {
               LootItemEntityPropertyCondition var16 = $b$2;

               try {
                  var17 = var16.predicate();
               } catch (Throwable var9) {
                  throw new MatchException(var9.toString(), var9);
               }

               Optional patt3$temp = var17;
               var16 = $b$2;

               try {
                  var19 = var16.entityTarget();
               } catch (Throwable var8) {
                  throw new MatchException(var8.toString(), var8);
               }

               EntityTarget patt4$temp = var19;
               if (patt3$temp.isPresent()) {
                  NeoForgeAdvancementProvider.EntityPredicateReplacementHelper helper = new NeoForgeAdvancementProvider.EntityPredicateReplacementHelper(
                     (EntityPredicate)patt3$temp.get()
                  );
                  if (predicateHelper.test(helper)) {
                     net.minecraft.world.level.storage.loot.predicates.LootItemCondition.Builder conditionBuilder = LootItemEntityPropertyCondition.hasProperties(
                        patt4$temp, helper.create()
                     );
                     if (invert) {
                        return conditionBuilder.invert().build();
                     }

                     return conditionBuilder.build();
                  }
               }
            }

            return null;
         },
         var0x -> true
      );
   }

   private static BiFunction<Criterion<?>, BootstrapContextAccess, Criterion<?>> replacePlayerPredicate(
      Function<LootItemCondition, LootItemCondition> replacer, Predicate<LootItemCondition> shouldSkipReplacement
   ) {
      return (criterion, registries) -> {
         if (criterion.triggerInstance() instanceof SimpleInstance simpleInstance) {
            Holder<LootItemCondition> newPlayer = replaceConditions(
               (Holder<LootItemCondition>)simpleInstance.player().orElse(null), replacer, shouldSkipReplacement
            );
            if (newPlayer != null) {
               return replacePlayerPredicate(criterion, newPlayer, registries);
            }
         }

         return null;
      };
   }

   private static <T extends SimpleInstance> Criterion<T> replacePlayerPredicate(
      Criterion<T> old, Holder<LootItemCondition> newPlayer, final BootstrapContextAccess registries
   ) {
      Codec<T> codec = old.trigger().codec();
      RegistryOps<JsonElement> registryops = RegistryOps.create(JsonOps.INSTANCE, new RegistryInfoLookup() {
         public <E> Optional<HolderGetter<E>> lookup(ResourceKey<? extends Registry<? extends E>> registry) {
            return Optional.of(registries.lookup(registry));
         }
      });
      return (Criterion<T>)codec.encodeStart(registryops, (SimpleInstance)old.triggerInstance())
         .flatMap(
            element -> {
               if (element instanceof JsonObject object && object.has("player")) {
                  object.add(
                     "player",
                     (JsonElement)LootItemCondition.CODEC
                        .encodeStart(registryops, newPlayer)
                        .getOrThrow(var0x -> new IllegalStateException("Unable to serialize new player predicate"))
                  );
                  return codec.parse(registryops, object);
               } else {
                  return DataResult.error(() -> "Serialized instance does not contain a 'player' element");
               }
            }
         )
         .map(old.trigger()::createCriterion)
         .getOrThrow(error -> new IllegalStateException("Unable to convert criterion serialization and replacement: " + error));
   }

   @Nullable
   private static Holder<LootItemCondition> replaceConditions(
      @Nullable Holder<LootItemCondition> basePredicate,
      Function<LootItemCondition, LootItemCondition> replacer,
      Predicate<LootItemCondition> shouldSkipReplacement
   ) {
      if (basePredicate == null) {
         return null;
      } else {
         boolean invert = false;
         if (basePredicate.value() instanceof InvertedLootItemCondition conditions) {
            InvertedLootItemCondition var10000 = conditions;

            try {
               var24 = var10000.term();
            } catch (Throwable var13) {
               throw new MatchException(var13.toString(), var13);
            }

            Holder finalCondition = var24;
            basePredicate = finalCondition;
            invert = true;
         }
         List<LootItemCondition> conditions = (switch ((LootItemCondition)basePredicate.value()) {
            case AnyOfCondition any -> (List)getPrivateValue(CompositeLootItemCondition.class, any, "terms").unwrap().right().orElseThrow();
            case AllOfCondition all -> (List)getPrivateValue(CompositeLootItemCondition.class, all, "terms").unwrap().right().orElseThrow();
            default -> List.of(basePredicate);
         }).stream().<LootItemCondition>map(Holder::value).toList();
         if (!conditions.isEmpty()) {
            boolean shouldReplace = false;
            List<LootItemCondition> clonedConditions = new ArrayList<>(conditions.size());

            for (LootItemCondition condition : conditions) {
               LootItemCondition replacement = replacer.apply(condition);
               if (replacement != null) {
                  if (shouldReplace && shouldSkipReplacement.test(replacement)) {
                     continue;
                  }

                  shouldReplace = true;
                  condition = replacement;
               }

               clonedConditions.add(condition);
            }

            if (shouldReplace) {
               LootItemCondition finalCondition = (LootItemCondition)(switch ((LootItemCondition)basePredicate.value()) {
                  case AnyOfCondition var29 -> {
                     net.minecraft.world.level.storage.loot.predicates.AnyOfCondition.Builder builder = AnyOfCondition.anyOf(
                        new net.minecraft.world.level.storage.loot.predicates.LootItemCondition.Builder[0]
                     );

                     for (LootItemCondition condition : clonedConditions) {
                        builder.or(Holder.direct(condition));
                     }

                     yield builder.build();
                  }
                  case AllOfCondition var30 -> AllOfCondition.allOf(HolderSet.direct(clonedConditions.stream().map(Holder::direct).toList()));
                  default -> (LootItemCondition)clonedConditions.getFirst();
               });
               if (invert) {
                  finalCondition = new InvertedLootItemCondition(Holder.direct(finalCondition));
               }

               return Holder.direct(finalCondition);
            }
         }

         return null;
      }
   }

   private static <T, C> T getPrivateValue(Class<C> clazz, @Nullable C inst, String name) {
      T value = (T)ObfuscationReflectionHelper.getPrivateValue(clazz, inst, name);
      if (value == null) {
         throw new IllegalStateException(clazz.getName() + " is missing field " + name);
      } else {
         return value;
      }
   }

   private record AdvancementRewriteContext(
      BootstrapContext<Advancement> baseContext, List<BiFunction<Criterion<?>, BootstrapContextAccess, Criterion<?>>> criteriaReplacers
   ) implements BootstrapContext<Advancement> {
      public Reference<Advancement> register(ResourceKey<Advancement> key, Advancement value) {
         net.minecraft.advancements.Advancement.Builder replaced = this.findAndReplace(value, this.baseContext);
         return replaced != null
            ? this.baseContext.register(key, replaced.build(key.identifier()).value())
            : Reference.createStandAlone(this.lookup(Registries.ADVANCEMENT), key);
      }

      public <S> HolderGetter<S> lookup(ResourceKey<? extends Registry<? extends S>> key) {
         return this.baseContext.lookup(key);
      }

      @Deprecated
      public <S> Stream<Reference<S>> listContextElements(ResourceKey<? extends Registry<? extends S>> key) {
         return this.baseContext.listContextElements(key);
      }

      @Nullable
      private net.minecraft.advancements.Advancement.Builder findAndReplace(Advancement advancement, BootstrapContextAccess registries) {
         net.minecraft.advancements.Advancement.Builder builder = net.minecraft.advancements.Advancement.Builder.advancement();
         boolean hasReplaced = false;

         for (Entry<String, Criterion<?>> entry : advancement.criteria().entrySet()) {
            Criterion<?> criterion = entry.getValue();

            for (BiFunction<Criterion<?>, BootstrapContextAccess, Criterion<?>> criteriaReplacer : this.criteriaReplacers) {
               Criterion<?> replacedCriterion = criteriaReplacer.apply(criterion, registries);
               if (replacedCriterion != null) {
                  hasReplaced = true;
                  criterion = replacedCriterion;
               }
            }

            builder.addCriterion(entry.getKey(), criterion);
         }

         if (!hasReplaced) {
            return null;
         } else {
            advancement.parent().ifPresent(builder::parent);
            advancement.display().ifPresent(builder::display);
            builder.rewards(advancement.rewards());
            builder.requirements(advancement.requirements());
            if (advancement.sendsTelemetryEvent()) {
               builder.sendsTelemetryEvent();
            }

            return builder;
         }
      }
   }

   private static class EntityPredicateReplacementHelper {
      private final EntityPredicate source;
      private final Map<Codec<? extends EntitySubPredicate>, EntitySubPredicate> extra = new HashMap<>();
      private Optional<EntityTypePredicate> entityType;
      private Optional<EntityEquipmentPredicate> equipment;

      public EntityPredicateReplacementHelper(EntityPredicate source) {
         this.source = source;
         this.entityType = Optional.ofNullable((EntityTypePredicate)this.source.getPartIfExists(EntityTypePredicate.CODEC));
         this.equipment = Optional.ofNullable((EntityEquipmentPredicate)this.source.getPartIfExists(EntityEquipmentPredicate.CODEC));
      }

      public boolean clearTypeIfMatches(EntityType<?> type) {
         if (this.entityType.isPresent() && this.entityType.get().matches(type.builtInRegistryHolder())) {
            this.entityType = Optional.empty();
            return true;
         } else {
            return false;
         }
      }

      public boolean clearEquipmentIfMatches(Predicate<EntityEquipmentPredicate> shouldReplace) {
         if (this.equipment.isPresent() && shouldReplace.test(this.equipment.get())) {
            this.equipment = Optional.empty();
            return true;
         } else {
            return false;
         }
      }

      public <T extends EntitySubPredicate> void addSubPredicate(Codec<T> key, T predicate) {
         this.extra.put(key, predicate);
      }

      public EntityPredicate create() {
         net.minecraft.advancements.predicates.entity.EntityPredicate.Builder builder = net.minecraft.advancements.predicates.entity.EntityPredicate.Builder.from(
            this.source, c -> c != EntityEquipmentPredicate.CODEC && c != EntityTypePredicate.CODEC
         );
         if (this.entityType.isPresent()) {
            builder.entityType(this.entityType.orElseThrow());
         }

         if (this.equipment.isPresent()) {
            builder.equipment(this.equipment.orElseThrow());
         }

         this.extra.forEach((k, v) -> builder.put(k, v));
         return builder.build();
      }
   }
}
