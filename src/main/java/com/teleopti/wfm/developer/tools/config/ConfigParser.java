package com.teleopti.wfm.developer.tools.config;

import com.fasterxml.jackson.core.JacksonException;
import com.fasterxml.jackson.core.JsonLocation;
import com.fasterxml.jackson.core.json.JsonReadFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Reads a config file into a {@link RepoConfig}. */
public final class ConfigParser {

    static final String LEGACY_TITLE = "Teleopti";

    private static final JsonMapper JSON = JsonMapper.builder()
            .enable(JsonReadFeature.ALLOW_UNQUOTED_FIELD_NAMES)
            .enable(JsonReadFeature.ALLOW_JAVA_COMMENTS)
            .enable(JsonReadFeature.ALLOW_TRAILING_COMMA)
            .build();

    private ConfigParser() {
    }

    public static RepoConfig parse(Path file) throws ConfigException {
        byte[] content;
        try {
            content = Files.readAllBytes(file);
        } catch (IOException e) {
            throw new ConfigException("Can't read " + file + ": " + e.getMessage(), e);
        }
        try {
            LegacyConfig legacy = JSON.readValue(content, LegacyConfig.class);
            return fromLegacy(file, legacy);
        } catch (JacksonException e) {
            throw new ConfigException(describe(file, e), e);
        } catch (IOException e) {
            throw new ConfigException("Can't read " + file + ": " + e.getMessage(), e);
        }
    }

    static RepoConfig fromLegacy(Path file, LegacyConfig legacy) {
        return new RepoConfig(
                file,
                file.toAbsolutePath().getParent(),
                LEGACY_TITLE,
                fromLegacy(legacy.teleoptiMenu),
                fromLegacy(legacy.navigationToolBar));
    }

    private static List<ActionDef> fromLegacy(List<LegacyConfig.Action> actions) {
        List<ActionDef> result = new ArrayList<>();
        if (actions == null) {
            return result;
        }
        for (LegacyConfig.Action a : actions) {
            if (a == null) {
                continue;
            }
            String text = firstNonBlank(a.text, a.id, "Action " + (result.size() + 1));
            String id = firstNonBlank(a.id, slug(text));
            String script = a.script == null ? null : String.join("\n", a.script);
            List<String> run = script != null ? null : a.run == null ? List.of() : List.copyOf(a.run);
            result.add(new ActionDef(id, text, a.description, a.icon, a.directory, run, script));
        }
        return result;
    }

    static String describe(Path file, JacksonException e) {
        JsonLocation location = e.getLocation();
        String where = location != null && location.getLineNr() > 0
                ? " (line " + location.getLineNr() + ", column " + location.getColumnNr() + ")"
                : "";
        return file.getFileName() + where + ": " + e.getOriginalMessage();
    }

    static String slug(String text) {
        String slug = text.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", "");
        return slug.isEmpty() ? "action" : slug;
    }

    private static String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return null;
    }
}
