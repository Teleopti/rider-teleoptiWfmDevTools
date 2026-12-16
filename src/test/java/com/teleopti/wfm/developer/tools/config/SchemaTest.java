package com.teleopti.wfm.developer.tools.config;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The JSON Schema used for editor completion must match what the parser accepts. */
class SchemaTest {

    static JsonNode schema() throws Exception {
        try (InputStream in = SchemaTest.class.getResourceAsStream("/schema/menu-config.schema.json")) {
            assertNotNull(in, "schema resource");
            return new ObjectMapper().readTree(in);
        }
    }

    @Test
    void topLevelSettingsMatchConfigFile() throws Exception {
        // Only the YAML layout. Describing the original JSON layout too (oneOf, if/then/else or one merged
        // object) made Rider suggest adding TeleoptiMenu when the YAML had an unknown key.
        JsonNode schema = schema();
        assertEquals(settings(ConfigFile.class), names(schema.at("/definitions/config/properties")));
        assertEquals("#/definitions/config", schema.at("/$ref").asText());
        for (String split : List.of("oneOf", "anyOf", "if", "then", "else")) {
            assertTrue(schema.at("/" + split).isMissingNode(), split);
        }
        assertTrue(schema.at("/definitions/config/required").isMissingNode());
    }

    @Test
    void actionSettingsMatchConfigFileAction() throws Exception {
        assertEquals(settings(ConfigFile.Action.class), names(schema().at("/definitions/action/properties")));
    }

    @Test
    void unknownKeysAreFlagged() throws Exception {
        JsonNode definitions = schema().at("/definitions");
        for (String object : List.of("config", "action")) {
            assertFalse(definitions.at("/" + object + "/additionalProperties").asBoolean(true), object);
        }
    }

    @Test
    void shellValuesMatchEnum() throws Exception {
        assertEquals(values(Shell.class), strings(schema().at("/definitions/shell/enum")));
    }

    @Test
    void runInValuesMatchEnum() throws Exception {
        assertEquals(values(RunIn.class), strings(schema().at("/definitions/runIn/enum")));
    }

    private static Set<String> settings(Class<?> type) {
        return Arrays.stream(type.getDeclaredFields())
                .filter(f -> Modifier.isPublic(f.getModifiers()) && !Modifier.isStatic(f.getModifiers()))
                .map(SchemaTest::jsonName)
                .collect(Collectors.toCollection(TreeSet::new));
    }

    private static String jsonName(Field field) {
        JsonProperty property = field.getAnnotation(JsonProperty.class);
        return property != null ? property.value() : field.getName();
    }

    private static Set<String> names(JsonNode node) {
        Set<String> names = new TreeSet<>();
        node.fieldNames().forEachRemaining(names::add);
        return names;
    }

    private static Set<String> strings(JsonNode array) {
        return StreamSupport.stream(array.spliterator(), false).map(JsonNode::asText)
                .collect(Collectors.toCollection(TreeSet::new));
    }

    private static Set<String> values(Class<? extends Enum<?>> type) {
        return Arrays.stream(type.getEnumConstants()).map(e -> e.name().toLowerCase(Locale.ROOT))
                .collect(Collectors.toCollection(TreeSet::new));
    }
}
