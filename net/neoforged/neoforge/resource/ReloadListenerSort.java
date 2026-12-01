package net.neoforged.neoforge.resource;

import com.google.common.graph.Graph;
import com.google.common.graph.Graphs;
import com.google.common.graph.MutableGraph;
import com.google.common.graph.Traverser;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.event.SortedReloadListenerEvent;
import org.jetbrains.annotations.ApiStatus.Internal;

@Internal
public class ReloadListenerSort {
   public static List<PreparableReloadListener> sort(SortedReloadListenerEvent event) {
      return sortListeners(event.getNameLookup(), (MutableGraph<PreparableReloadListener>)event.getGraph(), event.getRegistry(), event.getLastVanillaListener());
   }

   public static List<PreparableReloadListener> sortListeners(
      SortedReloadListenerEvent.NameLookup lookup,
      MutableGraph<PreparableReloadListener> graph,
      Map<Identifier, PreparableReloadListener> registry,
      PreparableReloadListener lastVanilla
   ) {
      for (Entry<Identifier, PreparableReloadListener> entry : registry.entrySet()) {
         if (needsToBeLinkedToVanilla(lookup, graph, entry.getValue())) {
            graph.putEdge(lastVanilla, entry.getValue());
         }
      }

      return CommonHooks.sortGraphChecked(graph, registry.values(), "reload listener", lookup);
   }

   private static boolean needsToBeLinkedToVanilla(
      SortedReloadListenerEvent.NameLookup lookup, Graph<PreparableReloadListener> graph, PreparableReloadListener listener
   ) {
      if (isVanilla(lookup, listener)) {
         return false;
      } else {
         for (PreparableReloadListener node : Traverser.forGraph(graph).depthFirstPreOrder(listener)) {
            if (isVanilla(lookup, node)) {
               return false;
            }
         }

         for (PreparableReloadListener nodex : Traverser.forGraph(Graphs.transpose(graph)).depthFirstPreOrder(listener)) {
            if (isVanilla(lookup, nodex)) {
               return false;
            }
         }

         return true;
      }
   }

   private static boolean isVanilla(SortedReloadListenerEvent.NameLookup lookup, PreparableReloadListener listener) {
      return "minecraft".equals(lookup.apply(listener).getNamespace());
   }
}
