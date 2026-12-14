package com.teleopti.wfm.developer.tools.exec;

import com.teleopti.wfm.developer.tools.config.ActionDef;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class CommandBuilderTest {

    static final String CMD = "C:\\Windows\\System32\\cmd.exe";

    @TempDir
    Path root;

    Path scripts() {
        return root.resolve("scripts");
    }

    @Test
    void scriptRunsInNewWindowTitledAfterAction() {
        ActionDef action = new ActionDef("SuperFlow", "Super Flow", null, null, "", null, "@ECHO OFF\nEXIT");
        LaunchPlan plan = CommandBuilder.build(action, root, scripts(), CMD);

        Path script = scripts().resolve("SuperFlow.bat");
        assertEquals(List.of(CMD, "/c", "start", "\"Super Flow\"", script.toString()), plan.command());
        assertEquals(script, plan.scriptFile());
        assertEquals(root, plan.workDir());
    }

    @Test
    void scriptGetsCrlfLineEndingsAndLegacyPlaceholders() {
        ActionDef action = new ActionDef("a", "A", null, null, null, null, "cd %Repo%\necho %PluginTemp%\r\nEXIT");
        LaunchPlan plan = CommandBuilder.build(action, root, scripts(), CMD);
        assertEquals("cd " + root + "\r\necho .com.teleopti.wfm.developer.tools\r\nEXIT", plan.scriptContent());
    }

    @Test
    void emptyRunOpensConsole() {
        ActionDef action = new ActionDef("cmd", "cmd: Repository", null, null, "", List.of(), null);
        LaunchPlan plan = CommandBuilder.build(action, root, scripts(), CMD);
        assertEquals(List.of(CMD, "/c", "start", "\"cmd: Repository\""), plan.command());
        assertNull(plan.scriptFile());
    }

    @Test
    void runResolvesExecutableInRepoButLeavesPathCommands() throws IOException {
        Files.createDirectories(root.resolve("tools"));
        Files.writeString(root.resolve("tools").resolve("build.cmd"), "");

        LaunchPlan inRepo = CommandBuilder.build(
                new ActionDef("b", "B", null, null, null, List.of("tools\\build.cmd", "--fast"), null), root, scripts(), CMD);
        assertEquals(List.of(CMD, "/c", "start", "\"B\"", root.resolve("tools").resolve("build.cmd").toString(), "--fast"),
                inRepo.command());

        LaunchPlan onPath = CommandBuilder.build(
                new ActionDef("y", "Y", null, null, null, List.of("yarn", "install"), null), root, scripts(), CMD);
        assertEquals(List.of(CMD, "/c", "start", "\"Y\"", "yarn", "install"), onPath.command());
    }

    @Test
    void directoryIsRelativeToRoot() {
        ActionDef action = new ActionDef("a", "A", null, null, "web/app", List.of(), null);
        assertEquals(root.resolve("web").resolve("app"), CommandBuilder.build(action, root, scripts(), CMD).workDir());
    }

    @Test
    void repoRootIsPassedAsEnvironmentVariable() {
        ActionDef action = new ActionDef("a", "A", null, null, null, List.of(), null);
        assertEquals(root.toString(), CommandBuilder.build(action, root, scripts(), CMD).environment().get("REPO_ROOT"));
    }

    @Test
    void titleQuotesAreRemoved() {
        assertEquals("\"say hi\"", CommandBuilder.quoteTitle("say \"hi\""));
        assertEquals("\"\"", CommandBuilder.quoteTitle(null));
    }

    @Test
    void scriptFileNameIsSafe() {
        assertEquals("a_b_c", CommandBuilder.fileName("a/b:c"));
    }
}
