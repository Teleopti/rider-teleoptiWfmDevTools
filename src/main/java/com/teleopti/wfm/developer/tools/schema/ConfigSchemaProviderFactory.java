package com.teleopti.wfm.developer.tools.schema;

import com.intellij.openapi.project.Project;
import com.intellij.openapi.vfs.VirtualFile;
import com.jetbrains.jsonSchema.extension.JsonSchemaFileProvider;
import com.jetbrains.jsonSchema.extension.JsonSchemaProviderFactory;
import com.jetbrains.jsonSchema.extension.SchemaType;
import com.teleopti.wfm.developer.tools.config.ConfigLocator;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Gives the IDE's JSON/YAML editor a schema for the config file: completion, descriptions and error
 * highlighting while editing it. Registered in with-json.xml, only when the IDE has JSON support.
 */
public final class ConfigSchemaProviderFactory implements JsonSchemaProviderFactory {

    static final String SCHEMA_RESOURCE = "/schema/menu-config.schema.json";

    /**
     * Only the YAML config. The original JSON format gets no schema: it's removed at v1, and describing both
     * formats in one schema made the editor suggest the old keys when a new-format file had a mistake.
     */
    static boolean appliesTo(String fileName) {
        return ConfigLocator.FILE_NAMES.contains(fileName) && !fileName.endsWith(".json");
    }

    @Override
    public @NotNull List<JsonSchemaFileProvider> getProviders(@NotNull Project project) {
        return List.of(new Provider());
    }

    private static final class Provider implements JsonSchemaFileProvider {
        @Override
        public boolean isAvailable(@NotNull VirtualFile file) {
            return appliesTo(file.getName());
        }

        @Override
        public @NotNull String getName() {
            return "Teleopti Wfm Developer Tools config";
        }

        @Override
        public VirtualFile getSchemaFile() {
            return JsonSchemaProviderFactory.getResourceFile(ConfigSchemaProviderFactory.class, SCHEMA_RESOURCE);
        }

        @Override
        public @NotNull SchemaType getSchemaType() {
            return SchemaType.embeddedSchema;
        }
    }
}
