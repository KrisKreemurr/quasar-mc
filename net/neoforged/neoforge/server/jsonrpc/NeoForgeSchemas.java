package net.neoforged.neoforge.server.jsonrpc;

import net.minecraft.resources.Identifier;
import net.minecraft.server.jsonrpc.api.Schema;
import net.minecraft.server.jsonrpc.api.SchemaComponent;
import net.neoforged.neoforge.event.server.RegisterRpcSchemaEvent;

public final class NeoForgeSchemas {
   static final SchemaComponent<RegistryInfo> REGISTRY_SCHEMA = new SchemaComponent(
      Identifier.fromNamespaceAndPath("neoforge", "registry"),
      Schema.record(RegistryInfo.CODEC)
         .withField("registryName", Schema.STRING_SCHEMA)
         .withField("synced", Schema.BOOL_SCHEMA)
         .withField("entries", Schema.STRING_SCHEMA.asArray())
   );
   static final SchemaComponent<ModRecord> MOD_SCHEMA = new SchemaComponent(
      Identifier.fromNamespaceAndPath("neoforge", "mod"),
      Schema.record(ModRecord.CODEC)
         .withField("modId", Schema.STRING_SCHEMA)
         .withField("version", Schema.STRING_SCHEMA)
         .withField("displayName", Schema.STRING_SCHEMA)
         .withField("description", Schema.STRING_SCHEMA)
   );

   private NeoForgeSchemas() {
   }

   public static void registerSchemas(RegisterRpcSchemaEvent event) {
      event.register(MOD_SCHEMA);
      event.register(REGISTRY_SCHEMA);
   }
}
