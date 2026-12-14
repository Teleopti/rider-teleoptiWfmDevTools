package com.teleopti.wfm.developer.tools.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The current (lowercase) format, in YAML and JSON. */
class ConfigFormatTest {

    @TempDir
    Path dir;

    @Test
    void readsYaml() throws Exception {
        RepoConfig config = parse("c.yaml", """
                title: WFM
                menu:
                  - id: SuperFlow
                    text: Super Flow
                    description: Stuff and cats!
                    icon: SuperFlow.svg
                    directory: web
                    script: |
                      @ECHO OFF
                      "Tools\\bin\\tool.exe" flow
                      EXIT
                  - text: Clear node modules
                    script:
                      - rd /s /q node_modules
                      - del package-lock.json
                toolbar:
                  - text: Build
                    icon: AllIcons.Actions.Compile
                    run: [dotnet, build, "My Solution.sln"]
                """);

        assertEquals("WFM", config.title());
        ActionDef superFlow = config.menu().get(0);
        assertEquals("SuperFlow", superFlow.id());
        assertEquals("Stuff and cats!", superFlow.description());
        assertEquals("web", superFlow.directory());
        assertEquals("@ECHO OFF\n\"Tools\\bin\\tool.exe\" flow\nEXIT\n", superFlow.script());

        ActionDef clear = config.menu().get(1);
        assertEquals("clear-node-modules", clear.id());
        assertEquals("rd /s /q node_modules\ndel package-lock.json", clear.script());

        ActionDef build = config.toolbar().get(0);
        assertEquals(List.of("dotnet", "build", "My Solution.sln"), build.run());
        assertNull(build.script());
        assertEquals("AllIcons.Actions.Compile", build.icon());
    }

    @Test
    void shellRunInAndKeepOpenWithDefaultsAtTop() throws Exception {
        RepoConfig config = parse("c.yaml", """
                shell: pwsh
                runIn: IDE
                menu:
                  - text: Uses defaults
                    script: Write-Host hi
                  - text: Overrides
                    shell: cmd
                    runIn: terminal
                    keepOpen: false
                    script: dir
                """);
        ActionDef defaults = config.menu().get(0);
        assertEquals(Shell.PWSH, defaults.shell());
        assertEquals(RunIn.IDE, defaults.runIn());
        assertTrue(defaults.keepOpen());

        ActionDef overrides = config.menu().get(1);
        assertEquals(Shell.CMD, overrides.shell());
        assertEquals(RunIn.TERMINAL, overrides.runIn());
        assertFalse(overrides.keepOpen());
    }

    @Test
    void withoutSettingsRunsInWindowWithOsDefaultShell() throws Exception {
        ActionDef action = parse("c.yaml", "menu: [ { text: A, script: dir } ]").menu().get(0);
        assertEquals(RunIn.WINDOW, action.runIn());
        assertNull(action.shell());
        assertTrue(action.keepOpen());
    }

    @Test
    void invalidValueListsValidOnes() throws IOException {
        ConfigException e = error("c.yaml", """
                menu:
                  - text: A
                    runIn: tab
                """);
        assertTrue(e.getMessage().startsWith("c.yaml (line 3,"), e.getMessage());
        assertTrue(e.getMessage().endsWith("'tab' is not a valid runIn. Use one of: window, terminal, ide, background"),
                e.getMessage());
    }

    @Test
    void readsSameFormatAsJson() throws Exception {
        RepoConfig config = parse("c.json", """
                {
                  "$schema": "https://example.com/schema.json",
                  "menu": [ { "text": "Build", "run": ["dotnet", "build"] } ]
                }
                """);
        assertEquals("Teleopti", config.title());
        assertEquals(List.of("dotnet", "build"), config.menu().get(0).run());
    }

    @Test
    void runAsTextIsOneLineScript() throws Exception {
        ActionDef action = parse("c.yaml", "menu: [ { text: Start, run: yarn run levelUpStart } ]").menu().get(0);
        assertEquals("yarn run levelUpStart", action.script());
        assertNull(action.run());
    }

    @Test
    void neitherRunNorScriptOpensConsole() throws Exception {
        assertTrue(parse("c.yaml", "menu: [ { text: Console } ]").menu().get(0).opensConsole());
    }

    @Test
    void emptyFileIsEmptyConfig() throws Exception {
        RepoConfig config = parse("c.yaml", "");
        assertEquals(List.of(), config.menu());
    }

    @Test
    void legacyFormatInYamlFileStillWorks() throws Exception {
        RepoConfig config = parse("c.yaml", """
                TeleoptiMenu:
                  - Id: a
                    Text: A
                    Run: []
                """);
        assertEquals("a", config.menu().get(0).id());
    }

    @Test
    void unknownSettingIsAnErrorWithLineAndKnownSettings() throws IOException {
        ConfigException e = error("c.yaml", """
                menu:
                  - text: Build
                    scirpt: dotnet build
                """);
        assertTrue(e.getMessage().startsWith("c.yaml (line 3,"), e.getMessage());
        assertTrue(e.getMessage().contains("unknown setting 'scirpt'"), e.getMessage());
        assertTrue(e.getMessage().contains("script"), e.getMessage());
    }

    @Test
    void missingTextIsAnError() throws IOException {
        ConfigException e = error("c.yaml", "toolbar: [ { run: [a] }, ]");
        assertEquals("c.yaml: toolbar item 1 needs a 'text'", e.getMessage());
    }

    @Test
    void runAndScriptTogetherIsAnError() throws IOException {
        ConfigException e = error("c.yaml", "menu: [ { text: X, run: [a], script: b } ]");
        assertTrue(e.getMessage().contains("has both 'run' and 'script'"), e.getMessage());
    }

    @Test
    void yamlSyntaxErrorHasLine() throws IOException {
        ConfigException e = error("c.yaml", """
                menu:
                  - text: A
                   run: [x]
                """);
        assertTrue(e.getMessage().startsWith("c.yaml (line "), e.getMessage());
    }

    @Test
    void yamlIsPreferredOverJson() throws IOException {
        Path json = Files.writeString(dir.resolve(ConfigLocator.LEGACY_NAME + ".json"), "{}");
        Path yaml = Files.writeString(dir.resolve(ConfigLocator.LEGACY_NAME + ".yaml"), "");
        assertEquals(Optional.of(yaml), ConfigLocator.find(List.of(dir)));
        Files.delete(yaml);
        assertEquals(Optional.of(json), ConfigLocator.find(List.of(dir)));
    }

    @Test
    void iconsAreLookedUpInPluginFolderThenRepoRoot() {
        assertEquals(List.of(
                        dir.resolve(ConfigLocator.LEGACY_NAME).resolve("icons/a.svg").normalize(),
                        dir.resolve("icons/a.svg").normalize()),
                ConfigLocator.iconCandidates("icons/a.svg", dir));
    }

    private RepoConfig parse(String name, String content) throws Exception {
        return ConfigParser.parse(Files.writeString(dir.resolve(name), content));
    }

    private ConfigException error(String name, String content) throws IOException {
        Path file = Files.writeString(dir.resolve(name), content);
        return assertThrows(ConfigException.class, () -> ConfigParser.parse(file));
    }
}
