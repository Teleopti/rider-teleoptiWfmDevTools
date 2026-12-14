package com.teleopti.wfm.developer.tools.exec;

import com.teleopti.wfm.developer.tools.config.ActionDef;
import com.teleopti.wfm.developer.tools.config.RunIn;
import com.teleopti.wfm.developer.tools.config.Shell;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CommandBuilderTest {

    static final String CMD = "C:\\Windows\\System32\\cmd.exe";
    static final CommandBuilder.Host WINDOWS = CommandBuilder.Host.windows(CMD);

    @TempDir
    Path root;

    Path scripts() {
        return root.resolve("scripts");
    }

    static ActionDef script(String script, Shell shell, RunIn runIn, boolean keepOpen) {
        return new ActionDef("SuperFlow", "Super Flow", null, null, null, null, script, shell, runIn, keepOpen);
    }

    static ActionDef run(List<String> run, Shell shell, RunIn runIn, boolean keepOpen) {
        return new ActionDef("b", "B", null, null, null, run, null, shell, runIn, keepOpen);
    }

    LaunchPlan build(ActionDef action) {
        return CommandBuilder.build(action, root, scripts(), WINDOWS);
    }

    // --- How the original JSON config behaves: cmd, new window ---

    @Test
    void cmdScriptInWindowStaysOpen() {
        LaunchPlan plan = build(script("@ECHO OFF\nEXIT", Shell.CMD, RunIn.WINDOW, true));
        Path file = scripts().resolve("SuperFlow.bat");
        assertEquals(List.of(CMD, "/c", "start", "\"Super Flow\"", CMD, "/k", file.toString()), plan.command());
        assertEquals(file, plan.scriptFile());
        assertEquals(root, plan.workDir());
        assertEquals(RunIn.WINDOW, plan.runIn());
    }

    @Test
    void cmdScriptGetsCrlfAndLegacyPlaceholders() {
        LaunchPlan plan = build(script("cd %Repo%\necho %PluginTemp%\r\nEXIT", Shell.CMD, RunIn.WINDOW, true));
        assertEquals("cd " + root + "\r\necho .com.teleopti.wfm.developer.tools\r\nEXIT", plan.scriptContent());
    }

    @Test
    void consoleOpensShellInWindow() {
        ActionDef console = new ActionDef("c", "cmd: Repository", null, null, "", List.of(), null, Shell.CMD, RunIn.WINDOW, true);
        assertEquals(List.of(CMD, "/c", "start", "\"cmd: Repository\"", CMD), build(console).command());
        assertNull(build(console).scriptFile());
    }

    @Test
    void programInWindowRunsFromScriptSoSpecialCharactersSurvive() {
        LaunchPlan plan = build(run(List.of("yarn", "add", "a&b"), Shell.CMD, RunIn.WINDOW, false));
        assertEquals(List.of(CMD, "/c", "start", "\"B\"", CMD, "/c", scripts().resolve("b.bat").toString()), plan.command());
        assertEquals("yarn add \"a&b\"", plan.scriptContent());
    }

    @Test
    void programWithKeepOpenRunsFromQuotedOneLineScript() throws IOException {
        Files.createDirectories(root.resolve("my tools"));
        Files.writeString(root.resolve("my tools").resolve("build.cmd"), "");
        LaunchPlan plan = build(run(List.of("my tools\\build.cmd", "--name", "a&b"), Shell.CMD, RunIn.WINDOW, true));

        assertEquals("\"" + root.resolve("my tools").resolve("build.cmd") + "\" --name \"a&b\"", plan.scriptContent());
        assertEquals(List.of(CMD, "/c", "start", "\"B\"", CMD, "/k", scripts().resolve("b.bat").toString()), plan.command());
    }

    // --- Shells ---

    @Test
    void pwshScriptKeepsWindowOpenWithNoExit() {
        LaunchPlan plan = build(script("Write-Host hi", Shell.PWSH, RunIn.WINDOW, true));
        Path file = scripts().resolve("SuperFlow.ps1");
        assertEquals(List.of(CMD, "/c", "start", "\"Super Flow\"",
                "pwsh.exe", "-NoLogo", "-ExecutionPolicy", "Bypass", "-NoExit", "-File", file.toString()), plan.command());
        assertEquals("\uFEFFWrite-Host hi", plan.scriptContent());
    }

    @Test
    void windowsPowerShellScript() {
        LaunchPlan plan = build(script("a\nb", Shell.POWERSHELL, RunIn.IDE, true));
        assertEquals(List.of("powershell.exe", "-NoLogo", "-ExecutionPolicy", "Bypass", "-File",
                scripts().resolve("SuperFlow.ps1").toString()), plan.command());
        assertEquals("\uFEFFa\r\nb", plan.scriptContent());
    }

    @Test
    void bashScriptKeepsWindowOpenWithInitFile() {
        LaunchPlan plan = build(script("echo hi\r\necho there", Shell.BASH, RunIn.WINDOW, true));
        Path file = scripts().resolve("SuperFlow.sh");
        assertEquals(List.of(CMD, "/c", "start", "\"Super Flow\"", "bash.exe", "--init-file", file.toString()), plan.command());
        assertEquals("echo hi\necho there", plan.scriptContent()); // LF only
    }

    @Test
    void commandLinesAreQuotedPerShell() {
        List<String> command = List.of("C:\\My Tools\\x.exe", "it's", "plain");
        assertEquals("\"C:\\My Tools\\x.exe\" it's plain", CommandBuilder.commandLine(Shell.CMD, command));
        assertEquals("& 'C:\\My Tools\\x.exe' 'it''s' 'plain'", CommandBuilder.commandLine(Shell.PWSH, command));
        assertEquals("'C:\\My Tools\\x.exe' 'it'\\''s' plain", CommandBuilder.commandLine(Shell.BASH, command));
    }

    @Test
    void consoleInEachShell() {
        for (var expected : List.of(
                List.of(Shell.CMD, List.of(CMD)),
                List.of(Shell.POWERSHELL, List.of("powershell.exe", "-NoLogo")),
                List.of(Shell.PWSH, List.of("pwsh.exe", "-NoLogo")),
                List.of(Shell.BASH, List.of("bash.exe")))) {
            ActionDef console = new ActionDef("c", "C", null, null, null, List.of(), null, (Shell) expected.get(0), RunIn.IDE, true);
            assertEquals(expected.get(1), build(console).command(), expected.get(0).toString());
        }
    }

    // --- Where it runs ---

    @Test
    void terminalUsesWindowsTerminalAndEscapesSemicolons() {
        LaunchPlan plan = build(new ActionDef("t", "Build; test", null, null, "web", null, "dir", Shell.CMD, RunIn.TERMINAL, true));
        assertEquals(List.of("wt.exe", "-d", root.resolve("web").toString(), "--title", "Build\\; test",
                "--suppressApplicationTitle", CMD, "/k", scripts().resolve("t.bat").toString()), plan.command());
    }

    @Test
    void ideAndBackgroundRunUnwrappedAndNeverKeepOpen() {
        for (RunIn runIn : List.of(RunIn.IDE, RunIn.BACKGROUND)) {
            LaunchPlan plan = build(script("dir", Shell.CMD, runIn, true));
            assertEquals(List.of(CMD, "/c", scripts().resolve("SuperFlow.bat").toString()), plan.command());
            assertEquals(runIn, plan.runIn());
        }
        LaunchPlan program = build(run(List.of("dotnet", "build"), Shell.CMD, RunIn.IDE, true));
        assertEquals(List.of("dotnet", "build"), program.command());
        assertNull(program.scriptFile());
    }

    @Test
    void consoleInBackgroundOpensWindowInstead() {
        ActionDef console = new ActionDef("c", "C", null, null, null, List.of(), null, Shell.CMD, RunIn.BACKGROUND, true);
        assertEquals(RunIn.WINDOW, build(console).runIn());
    }

    @Test
    void notOnWindowsWindowsBecomeIdeAndShellDefaultsToBash() {
        ActionDef action = script("echo hi", null, RunIn.WINDOW, true);
        LaunchPlan plan = CommandBuilder.build(action, root, scripts(), CommandBuilder.Host.unix());
        assertEquals(RunIn.IDE, plan.runIn());
        assertEquals(List.of("bash", scripts().resolve("SuperFlow.sh").toString()), plan.command());
    }

    @Test
    void shellDefaultsToCmdOnWindows() {
        assertTrue(build(script("dir", null, RunIn.IDE, false)).command().contains(CMD));
    }

    // --- Shared ---

    @Test
    void runResolvesExecutableInRepoButLeavesPathCommands() throws IOException {
        Files.createDirectories(root.resolve("tools"));
        Files.writeString(root.resolve("tools").resolve("build.cmd"), "");
        assertEquals(List.of(root.resolve("tools").resolve("build.cmd").toString(), "--fast"),
                build(run(List.of("tools\\build.cmd", "--fast"), Shell.CMD, RunIn.IDE, false)).command());
        assertEquals(List.of("yarn", "install"), build(run(List.of("yarn", "install"), Shell.CMD, RunIn.IDE, false)).command());
    }

    @Test
    void directoryIsRelativeToRoot() {
        ActionDef action = new ActionDef("a", "A", null, null, "web/app", List.of(), null, Shell.CMD, RunIn.WINDOW, true);
        assertEquals(root.resolve("web").resolve("app"), build(action).workDir());
    }

    @Test
    void repoRootIsPassedAsEnvironmentVariable() {
        assertEquals(root.toString(), build(script("dir", Shell.CMD, RunIn.IDE, false)).environment().get("REPO_ROOT"));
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
