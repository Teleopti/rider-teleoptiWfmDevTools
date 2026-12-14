package com.teleopti.wfm.developer.tools.config;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;

import java.util.List;

/**
 * The config file format (YAML preferred, JSON also works). Unknown keys are errors, to catch typos.
 * <pre>
 * title: WFM
 * menu:
 *   - text: Super Flow
 *     icon: SuperFlow.svg
 *     script: |
 *       yarn
 *       yarn run levelUpStart
 * toolbar:
 *   - text: Build
 *     icon: AllIcons.Actions.Compile
 *     run: [dotnet, build]
 * </pre>
 */
public class ConfigFile {

    /** Lets JSON files point to a JSON Schema for completion in the editor. */
    @JsonProperty("$schema")
    public String schema;

    public String title;
    public List<Action> menu;
    public List<Action> toolbar;

    /** Defaults for all actions. */
    public Shell shell;
    public RunIn runIn;
    public Boolean keepOpen;

    public static class Action {
        public String id;
        public String text;
        public String description;
        public String icon;
        public String directory;
        /** A list: command and arguments. A string: a one-line script. */
        public JsonNode run;
        /** A string (multi-line in YAML with |) or a list of lines. */
        public JsonNode script;
        public Shell shell;
        public RunIn runIn;
        public Boolean keepOpen;
    }
}
