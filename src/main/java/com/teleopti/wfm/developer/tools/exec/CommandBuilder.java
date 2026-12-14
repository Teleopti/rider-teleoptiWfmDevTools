package com.teleopti.wfm.developer.tools.exec;

import com.teleopti.wfm.developer.tools.config.ActionDef;
import com.teleopti.wfm.developer.tools.config.ConfigLocator;
import com.teleopti.wfm.developer.tools.config.RunIn;
import com.teleopti.wfm.developer.tools.config.Shell;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Turns an action into the command line that runs it. No IDE dependencies, so it can be unit tested.
 * <p>
 * Built in two layers: the "inner" command (a shell running the script, the program itself, or an interactive
 * shell), and where it runs: wrapped in {@code cmd /c start} for a new console window, in {@code wt.exe} for
 * Windows Terminal, or unwrapped for the IDE's Run window and background.
 */
public final class CommandBuilder {

    /** The machine the IDE runs on. */
    public record Host(boolean windows, String cmdExe) {
        public static Host windows(String cmdExe) {
            return new Host(true, cmdExe);
        }

        public static Host unix() {
            return new Host(false, null);
        }
    }

    private static final Pattern PLAIN_BASH_WORD = Pattern.compile("[A-Za-z0-9_./:=@%+,-]+");
    private static final Pattern CMD_SPECIAL = Pattern.compile("[\\s&|<>^(),;\"=]");

    private CommandBuilder() {
    }

    /**
     * @param root      the repo root
     * @param scriptDir where script files are written
     */
    public static LaunchPlan build(ActionDef action, Path root, Path scriptDir, Host host) {
        Path workDir = workDir(action, root);
        Map<String, String> environment = Map.of("REPO_ROOT", root.toString());
        Shell shell = action.shell() != null ? action.shell() : host.windows() ? Shell.CMD : Shell.BASH;
        RunIn runIn = runIn(action, host);
        boolean keepOpen = action.keepOpen() && (runIn == RunIn.WINDOW || runIn == RunIn.TERMINAL);

        List<String> inner;
        Path scriptFile = null;
        String scriptContent = null;

        String script = action.script();
        if (action.opensConsole()) {
            inner = interactiveShell(shell, host);
        } else if (script == null && (runIn == RunIn.IDE || runIn == RunIn.BACKGROUND)) {
            // A program, started by the IDE (which quotes the arguments): no shell needed.
            inner = resolvedRun(action, root);
        } else {
            if (script == null) {
                // A program in a console window: "cmd /c start" re-parses the whole command line, so special
                // characters like & in arguments break it. Run it from a one-line script, quoted for the shell.
                script = commandLine(shell, resolvedRun(action, root));
            }
            scriptFile = scriptDir.resolve(fileName(action.id()) + extension(shell));
            scriptContent = scriptContent(shell, script, root);
            inner = runScript(shell, host, scriptFile, keepOpen);
        }

        List<String> command = switch (runIn) {
            case WINDOW -> inWindow(host, action.text(), inner);
            case TERMINAL -> inTerminal(workDir, action.text(), inner);
            case IDE, BACKGROUND -> inner;
        };
        return new LaunchPlan(command, workDir, environment, runIn, scriptFile, scriptContent);
    }

    static RunIn runIn(ActionDef action, Host host) {
        RunIn runIn = action.runIn() == null ? RunIn.WINDOW : action.runIn();
        if (!host.windows() && (runIn == RunIn.WINDOW || runIn == RunIn.TERMINAL)) {
            return RunIn.IDE; // console windows/Windows Terminal are Windows only
        }
        if (action.opensConsole() && runIn == RunIn.BACKGROUND) {
            return host.windows() ? RunIn.WINDOW : RunIn.IDE; // a console nobody can see is pointless
        }
        return runIn;
    }

    private static List<String> interactiveShell(Shell shell, Host host) {
        return switch (shell) {
            case CMD -> List.of(host.cmdExe());
            case POWERSHELL -> List.of("powershell.exe", "-NoLogo");
            case PWSH -> List.of(exe(host, "pwsh"), "-NoLogo");
            case BASH -> List.of(exe(host, "bash"));
        };
    }

    private static List<String> runScript(Shell shell, Host host, Path scriptFile, boolean keepOpen) {
        String file = scriptFile.toString();
        return switch (shell) {
            case CMD -> List.of(host.cmdExe(), keepOpen ? "/k" : "/c", file);
            case POWERSHELL, PWSH -> {
                List<String> command = new ArrayList<>(List.of(
                        shell == Shell.PWSH ? exe(host, "pwsh") : "powershell.exe",
                        "-NoLogo", "-ExecutionPolicy", "Bypass"));
                if (keepOpen) {
                    command.add("-NoExit");
                }
                command.addAll(List.of("-File", file));
                yield command;
            }
            // --init-file: run the script, then stay in an interactive shell
            case BASH -> keepOpen ? List.of(exe(host, "bash"), "--init-file", file) : List.of(exe(host, "bash"), file);
        };
    }

    private static List<String> inWindow(Host host, String title, List<String> inner) {
        // "start" opens a new console window. Its first quoted argument is the window title.
        List<String> command = new ArrayList<>(List.of(host.cmdExe(), "/c", "start", quoteTitle(title)));
        command.addAll(inner);
        return command;
    }

    private static List<String> inTerminal(Path workDir, String title, List<String> inner) {
        List<String> command = new ArrayList<>(List.of("wt.exe", "-d", workDir.toString(),
                "--title", title == null ? "" : title, "--suppressApplicationTitle"));
        command.addAll(inner);
        // wt.exe treats ';' as a separator between its own commands
        return command.stream().map(arg -> arg.replace(";", "\\;")).toList();
    }

    private static List<String> resolvedRun(ActionDef action, Path root) {
        List<String> run = new ArrayList<>(action.run());
        run.set(0, resolveExecutable(run.get(0), root));
        return run;
    }

    /** One command line, quoted for the given shell. */
    static String commandLine(Shell shell, List<String> command) {
        return switch (shell) {
            case CMD -> command.stream().map(CommandBuilder::quoteCmd).collect(Collectors.joining(" "));
            case POWERSHELL, PWSH -> "& " + command.stream()
                    .map(arg -> "'" + arg.replace("'", "''") + "'").collect(Collectors.joining(" "));
            case BASH -> command.stream().map(CommandBuilder::quoteBash).collect(Collectors.joining(" "));
        };
    }

    private static String quoteCmd(String arg) {
        return !arg.isEmpty() && !CMD_SPECIAL.matcher(arg).find() ? arg : "\"" + arg.replace("\"", "\"\"") + "\"";
    }

    private static String quoteBash(String arg) {
        return PLAIN_BASH_WORD.matcher(arg).matches() ? arg : "'" + arg.replace("'", "'\\''") + "'";
    }

    static String scriptContent(Shell shell, String script, Path root) {
        String lf = script.replace("\r\n", "\n");
        return switch (shell) {
            case CMD -> lf
                    .replace("%Repo%", root.toString())
                    .replace("%PluginTemp%", ConfigLocator.LEGACY_NAME)
                    .replace("\n", "\r\n"); // cmd misreads labels/GOTO in files without CRLF line endings
            // Windows PowerShell 5 reads files without a BOM as ANSI, so add one for non-ASCII text.
            case POWERSHELL, PWSH -> "﻿" + lf.replace("\n", "\r\n");
            case BASH -> lf;
        };
    }

    static String extension(Shell shell) {
        return switch (shell) {
            case CMD -> ".bat";
            case POWERSHELL, PWSH -> ".ps1";
            case BASH -> ".sh";
        };
    }

    private static String exe(Host host, String name) {
        return host.windows() ? name + ".exe" : name;
    }

    static Path workDir(ActionDef action, Path root) {
        String dir = action.directory();
        return dir == null || dir.isBlank() ? root : root.resolve(dir).normalize();
    }

    /** A relative path that exists in the repo is made absolute; anything else (like "yarn") is left for PATH lookup. */
    static String resolveExecutable(String executable, Path root) {
        try {
            Path path = Path.of(executable);
            if (!path.isAbsolute() && Files.exists(root.resolve(path))) {
                return root.resolve(path).toString();
            }
        } catch (RuntimeException ignored) {
            // not a valid path, e.g. contains characters like '<'
        }
        return executable;
    }

    /** "start" treats its first argument as the title only if it is quoted, so always quote it. */
    static String quoteTitle(String title) {
        return "\"" + (title == null ? "" : title.replace("\"", "")) + "\"";
    }

    static String fileName(String id) {
        String name = id.replaceAll("[^A-Za-z0-9._-]", "_");
        return name.isEmpty() ? "action" : name;
    }
}
