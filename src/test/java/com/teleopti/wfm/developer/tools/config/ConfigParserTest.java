package com.teleopti.wfm.developer.tools.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfigParserTest {

    @TempDir
    Path dir;

    /** Same shape as the WFM repo's config: tabs, empty Run, Directory "", escaped quotes, an ignored section. */
    static final String LEGACY_JSON = """
            {
              "TeleoptiMenu": [
                {
                  "Id": "SuperFlow",
                  "Icon": "SuperFlow-Menu.png",
                  "Text": "Super Flow",
                  "Description": "Stuff and cats!",
                  "Script": [
                    "@ECHO OFF",
                    "\\"Tools\\\\bin\\\\tool.exe\\" flow",
            \t\t"EXIT"
                  ]
                },
                {
                  "Id": "cmd_Repository",
                  "Icon": "CommandLine.png",
                  "Text": "cmd: Repository",
                  "Directory": "",
                  "Run": []
                }
              ],
              "NavigationToolBar": [
                { "Id": "SuperFlow", "Icon": "SuperFlow.png", "Text": "Super Flow", "Script": ["EXIT"] }
              ],
              "Example": [ { "Id": "x", "Text": "Ignored" } ]
            }
            """;

    @Test
    void readsLegacyJson() throws Exception {
        RepoConfig config = ConfigParser.parse(write(".com.teleopti.wfm.developer.tools.json", LEGACY_JSON));

        assertEquals(dir.toAbsolutePath(), config.root());
        assertEquals("Teleopti", config.title());
        assertEquals(2, config.menu().size());
        assertEquals(1, config.toolbar().size());

        ActionDef superFlow = config.menu().get(0);
        assertEquals("SuperFlow", superFlow.id());
        assertEquals("Super Flow", superFlow.text());
        assertEquals("SuperFlow-Menu.png", superFlow.icon());
        assertEquals("@ECHO OFF\n\"Tools\\bin\\tool.exe\" flow\nEXIT", superFlow.script());
        assertNull(superFlow.run());
        // Same as before: cmd in a new window that stays open (unless the script EXITs)
        assertEquals(Shell.CMD, superFlow.shell());
        assertEquals(RunIn.WINDOW, superFlow.runIn());
        assertTrue(superFlow.keepOpen());

        ActionDef console = config.menu().get(1);
        assertTrue(console.opensConsole());
        assertEquals("", console.directory());
    }

    @Test
    void legacyProgramWindowClosesWhenItExits() throws Exception {
        RepoConfig config = ConfigParser.parse(write("c.json", """
                { "TeleoptiMenu": [ { "Id": "b", "Text": "B", "Run": ["tools\\\\build.cmd"] } ] }
                """));
        assertFalse(config.menu().get(0).keepOpen());
    }

    @Test
    void missingSectionsGiveEmptyLists() throws Exception {
        RepoConfig config = ConfigParser.parse(write("c.json", "{}"));
        assertEquals(List.of(), config.menu());
        assertEquals(List.of(), config.toolbar());
    }

    @Test
    void legacyActionWithoutIdGetsOneFromText() throws Exception {
        RepoConfig config = ConfigParser.parse(write("c.json", """
                { "TeleoptiMenu": [ { "Text": "Build all (fast)", "Run": ["build.cmd"] } ] }
                """));
        assertEquals("build-all-fast", config.menu().get(0).id());
        assertEquals(List.of("build.cmd"), config.menu().get(0).run());
    }

    @Test
    void syntaxErrorReportsLine() throws IOException {
        Path file = write("c.json", """
                {
                  "TeleoptiMenu": [
                    { "Id": "a" "Text": "missing comma" }
                  ]
                }
                """);
        ConfigException e = assertThrows(ConfigException.class, () -> ConfigParser.parse(file));
        assertTrue(e.getMessage().startsWith("c.json (line 3,"), e.getMessage());
    }

    @Test
    void slugs() {
        assertEquals("super-flow", ConfigParser.slug("Super Flow"));
        assertEquals("action", ConfigParser.slug("!!!"));
    }

    private Path write(String name, String content) throws IOException {
        Path file = dir.resolve(name);
        Files.writeString(file, content);
        return file;
    }
}
