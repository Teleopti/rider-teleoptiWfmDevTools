package com.teleopti.wfm.developer.tools.config;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * The original JSON config format ({@code TeleoptiMenu} / {@code NavigationToolBar} with PascalCase keys).
 * Still supported until v1.0. Unknown keys (like the "Example" section in the WFM repo) are ignored.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class LegacyConfig {

    @JsonProperty("TeleoptiMenu")
    public List<Action> teleoptiMenu;

    @JsonProperty("NavigationToolBar")
    public List<Action> navigationToolBar;

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Action {
        @JsonProperty("Id")
        public String id;
        @JsonProperty("Icon")
        public String icon;
        @JsonProperty("Text")
        public String text;
        @JsonProperty("Description")
        public String description;
        @JsonProperty("Directory")
        public String directory;
        @JsonProperty("Run")
        public List<String> run;
        @JsonProperty("Script")
        public List<String> script;
    }
}
