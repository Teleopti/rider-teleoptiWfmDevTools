package com.teleopti.wfm.developer.tools.schema;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfigSchemaProviderFactoryTest {

    @Test
    void schemaIsForTheYamlConfigOnly() {
        assertTrue(ConfigSchemaProviderFactory.appliesTo(".com.teleopti.wfm.developer.tools.yaml"));
        assertTrue(ConfigSchemaProviderFactory.appliesTo(".com.teleopti.wfm.developer.tools.yml"));
        assertFalse(ConfigSchemaProviderFactory.appliesTo(".com.teleopti.wfm.developer.tools.json"));
        assertFalse(ConfigSchemaProviderFactory.appliesTo("docker-compose.yaml"));
    }
}
