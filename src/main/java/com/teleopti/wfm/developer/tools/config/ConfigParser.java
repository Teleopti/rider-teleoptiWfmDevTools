package com.teleopti.wfm.developer.tools.config;

import com.fasterxml.jackson.core.JacksonException;
import com.fasterxml.jackson.core.JsonLocation;
import com.fasterxml.jackson.core.json.JsonReadFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.MapperFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.exc.InvalidFormatException;
import com.fasterxml.jackson.databind.exc.UnrecognizedPropertyException;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * Reads a config file into a {@link RepoConfig}: YAML ({@code .yaml}/{@code .yml}) or JSON, in the current
 * format ({@link ConfigFile}) or the original one ({@link LegacyConfig}, detected by its PascalCase sections).
 */
public final class ConfigParser {

    static final String DEFAULT_TITLE = "Teleopti";

    private static final JsonMapper JSON = JsonMapper.builder()
            .enable(JsonReadFeature.ALLOW_UNQUOTED_FIELD_NAMES)
            .enable(JsonReadFeature.ALLOW_JAVA_COMMENTS)
            .enable(JsonReadFeature.ALLOW_TRAILING_COMMA)
            .enable(MapperFeature.ACCEPT_CASE_INSENSITIVE_ENUMS)
            .build();

    private static final YAMLMapper YAML = YAMLMapper.builder()
            .enable(MapperFeature.ACCEPT_CASE_INSENSITIVE_ENUMS)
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
        ObjectMapper mapper = isYaml(file) ? YAML : JSON;
        try {
            JsonNode tree = mapper.readTree(content);
            if (tree == null || tree.isMissingNode() || tree.isNull()) {
                return new RepoConfig(file, root(file), DEFAULT_TITLE, List.of(), List.of());
            }
            if (!tree.isObject()) {
                throw new ConfigException(file.getFileName() + ": expected settings like 'menu:' at the top level", null);
            }
            if (tree.has("TeleoptiMenu") || tree.has("NavigationToolBar")) {
                return fromLegacy(file, mapper.treeToValue(tree, LegacyConfig.class));
            }
            // Parse the file again (not the tree) so errors point to a line.
            return fromConfigFile(file, mapper.readValue(content, ConfigFile.class));
        } catch (UnrecognizedPropertyException e) {
            String known = e.getKnownPropertyIds() == null ? "" : e.getKnownPropertyIds().stream()
                    .map(Object::toString).filter(id -> !id.startsWith("$")).sorted().collect(Collectors.joining(", "));
            throw new ConfigException(file.getFileName() + location(e) + ": unknown setting '" + e.getPropertyName()
                    + "'" + (known.isEmpty() ? "" : ". Known settings here: " + known), e);
        } catch (InvalidFormatException e) {
            if (e.getTargetType() != null && e.getTargetType().isEnum()) {
                String setting = e.getPath().isEmpty() ? "?" : e.getPath().getLast().getFieldName();
                String valid = Arrays.stream(e.getTargetType().getEnumConstants())
                        .map(c -> c.toString().toLowerCase(Locale.ROOT)).collect(Collectors.joining(", "));
                throw new ConfigException(file.getFileName() + location(e) + ": '" + e.getValue()
                        + "' is not a valid " + setting + ". Use one of: " + valid, e);
            }
            throw new ConfigException(file.getFileName() + location(e) + ": " + e.getOriginalMessage(), e);
        } catch (JacksonException e) {
            throw new ConfigException(file.getFileName() + location(e) + ": " + e.getOriginalMessage(), e);
        } catch (IOException e) {
            throw new ConfigException("Can't read " + file + ": " + e.getMessage(), e);
        }
    }

    static boolean isYaml(Path file) {
        String name = file.getFileName().toString().toLowerCase(Locale.ROOT);
        return name.endsWith(".yaml") || name.endsWith(".yml");
    }

    private static Path root(Path file) {
        return file.toAbsolutePath().getParent();
    }

    static RepoConfig fromConfigFile(Path file, ConfigFile config) throws ConfigException {
        String title = config.title == null || config.title.isBlank() ? DEFAULT_TITLE : config.title;
        return new RepoConfig(file, root(file), title,
                fromConfigFile(file, "menu", config.menu, config),
                fromConfigFile(file, "toolbar", config.toolbar, config));
    }

    private static List<ActionDef> fromConfigFile(Path file, String section, List<ConfigFile.Action> actions,
                                                  ConfigFile defaults) throws ConfigException {
        List<ActionDef> result = new ArrayList<>();
        if (actions == null) {
            return result;
        }
        for (ConfigFile.Action a : actions) {
            String where = file.getFileName() + ": " + section + " item " + (result.size() + 1);
            if (a == null || a.text == null || a.text.isBlank()) {
                throw new ConfigException(where + " needs a 'text'", null);
            }
            where += " ('" + a.text + "')";
            if (a.run != null && a.script != null) {
                throw new ConfigException(where + " has both 'run' and 'script'; use one of them", null);
            }

            List<String> run = null;
            String script = null;
            if (a.run != null && a.run.isTextual()) {
                script = a.run.textValue();       // "run: yarn install" is a one-line script
            } else if (a.run != null) {
                run = strings(a.run, where + ": 'run' must be a command, or a list of the command and its arguments");
            } else if (a.script != null && a.script.isTextual()) {
                script = a.script.textValue();
            } else if (a.script != null) {
                script = String.join("\n", strings(a.script, where + ": 'script' must be text or a list of lines"));
            } else {
                run = List.of();                  // neither: opens a console
            }

            String id = a.id == null || a.id.isBlank() ? slug(a.text) : a.id;
            Shell shell = a.shell != null ? a.shell : defaults.shell;
            RunIn runIn = a.runIn != null ? a.runIn : defaults.runIn != null ? defaults.runIn : RunIn.WINDOW;
            boolean keepOpen = a.keepOpen != null ? a.keepOpen : defaults.keepOpen == null || defaults.keepOpen;
            result.add(new ActionDef(id, a.text, a.description, a.icon, a.directory, run, script, shell, runIn, keepOpen));
        }
        return result;
    }

    private static List<String> strings(JsonNode node, String error) throws ConfigException {
        if (!node.isArray()) {
            throw new ConfigException(error, null);
        }
        List<String> result = new ArrayList<>();
        for (JsonNode item : node) {
            if (!item.isValueNode() || item.isNull()) {
                throw new ConfigException(error, null);
            }
            result.add(item.asText());
        }
        return result;
    }

    static RepoConfig fromLegacy(Path file, LegacyConfig legacy) {
        return new RepoConfig(
                file,
                root(file),
                DEFAULT_TITLE,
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
            // As before: a cmd window that stays open after scripts (start x.bat runs "cmd /k"), while a
            // started program's window closes when it exits.
            boolean keepOpen = script != null || run.isEmpty();
            result.add(new ActionDef(id, text, a.description, a.icon, a.directory, run, script,
                    Shell.CMD, RunIn.WINDOW, keepOpen));
        }
        return result;
    }

    private static String location(JacksonException e) {
        JsonLocation location = e.getLocation();
        return location != null && location.getLineNr() > 0
                ? " (line " + location.getLineNr() + ", column " + location.getColumnNr() + ")"
                : "";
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
