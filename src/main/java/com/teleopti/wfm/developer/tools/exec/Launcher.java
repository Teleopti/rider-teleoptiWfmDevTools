package com.teleopti.wfm.developer.tools.exec;

import com.intellij.execution.ExecutionException;
import com.intellij.execution.RunContentExecutor;
import com.intellij.execution.configurations.GeneralCommandLine;
import com.intellij.execution.process.CapturingProcessHandler;
import com.intellij.execution.process.KillableColoredProcessHandler;
import com.intellij.execution.process.ProcessOutput;
import com.intellij.execution.process.ProcessTerminatedListener;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.diagnostic.Logger;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.util.SystemInfo;
import com.teleopti.wfm.developer.tools.Notifier;
import com.teleopti.wfm.developer.tools.config.ActionDef;
import com.teleopti.wfm.developer.tools.config.ConfigLocator;
import com.teleopti.wfm.developer.tools.config.RepoConfig;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;

/** Starts an action's process, off the UI thread. */
public final class Launcher {

    private static final Logger LOG = Logger.getInstance(Launcher.class);
    private static final int OUTPUT_LINES_IN_NOTIFICATION = 15;

    private Launcher() {
    }

    public static void launch(Project project, ActionDef action, RepoConfig config) {
        LaunchPlan plan = CommandBuilder.build(action, config.root(), scriptDir(config.root()), host());
        ApplicationManager.getApplication().executeOnPooledThread(() -> {
            try {
                prepare(action, config, plan);
                LOG.info("Running '" + action.text() + "' (" + plan.runIn() + "): " + plan.command());
                switch (plan.runIn()) {
                    case WINDOW, TERMINAL -> startDetached(project, action, plan);
                    case IDE -> startInRunWindow(project, action, config, plan);
                    case BACKGROUND -> runInBackground(project, action, plan);
                }
            } catch (IOException | ExecutionException e) {
                LOG.warn(e);
                Notifier.error(project, "Could not run '" + action.text() + "'", message(e, plan));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
    }

    /** Script files go to the system temp folder (earlier versions wrote them into the repo). */
    static Path scriptDir(Path root) {
        Path name = root.getFileName();
        return Path.of(System.getProperty("java.io.tmpdir"), "teleopti-wfm-devtools", name == null ? "root" : name.toString());
    }

    private static CommandBuilder.Host host() {
        if (!SystemInfo.isWindows) {
            return CommandBuilder.Host.unix();
        }
        String windir = System.getenv("WINDIR");
        return CommandBuilder.Host.windows(windir == null ? "cmd.exe" : Path.of(windir, "System32", "cmd.exe").toString());
    }

    private static void prepare(ActionDef action, RepoConfig config, LaunchPlan plan) throws IOException {
        if (plan.scriptFile() != null) {
            Files.createDirectories(plan.scriptFile().getParent());
            Files.writeString(plan.scriptFile(), plan.scriptContent());
        }
        if (action.script() != null && action.script().contains("%PluginTemp%")) {
            // Old scripts may use this folder (relative to the repo root) for their own files.
            Files.createDirectories(config.root().resolve(ConfigLocator.LEGACY_NAME));
        }
    }

    /** A console window or Windows Terminal: starts it and returns, the window lives on its own. */
    private static void startDetached(Project project, ActionDef action, LaunchPlan plan)
            throws IOException, InterruptedException {
        ProcessBuilder builder = new ProcessBuilder(plan.command()).directory(plan.workDir().toFile());
        builder.environment().putAll(plan.environment());
        Process process = builder.start();
        // "cmd /c start" and wt.exe return as soon as the window is open; non-zero means it couldn't start.
        if (process.waitFor(30, TimeUnit.SECONDS) && process.exitValue() != 0) {
            Notifier.error(project, "'" + action.text() + "' failed to start", "Exit code " + process.exitValue());
        }
    }

    /** The IDE's Run tool window: output, Stop and Rerun. */
    private static void startInRunWindow(Project project, ActionDef action, RepoConfig config, LaunchPlan plan)
            throws ExecutionException {
        KillableColoredProcessHandler handler = new KillableColoredProcessHandler(commandLine(plan));
        ProcessTerminatedListener.attach(handler, project);
        ApplicationManager.getApplication().invokeLater(() -> {
            if (project.isDisposed()) {
                handler.destroyProcess();
                return;
            }
            new RunContentExecutor(project, handler)
                    .withTitle(action.text())
                    .withRerun(() -> launch(project, action, config))
                    .withActivateToolWindow(true)
                    .run();
        });
    }

    /** No window: waits for it to finish, then shows a notification. */
    private static void runInBackground(Project project, ActionDef action, LaunchPlan plan) throws ExecutionException {
        ProcessOutput output = new CapturingProcessHandler(commandLine(plan)).runProcess();
        if (output.getExitCode() == 0) {
            Notifier.info(project, "'" + action.text() + "' finished", "");
        } else {
            Notifier.error(project, "'" + action.text() + "' failed with exit code " + output.getExitCode(),
                    lastLines(output.getStderr().isBlank() ? output.getStdout() : output.getStderr()));
        }
    }

    private static GeneralCommandLine commandLine(LaunchPlan plan) {
        return new GeneralCommandLine(plan.command())
                .withWorkingDirectory(plan.workDir())
                .withEnvironment(plan.environment());
    }

    static String lastLines(String text) {
        List<String> lines = text.lines().filter(line -> !line.isBlank()).toList();
        return String.join("\n", lines.subList(Math.max(0, lines.size() - OUTPUT_LINES_IN_NOTIFICATION), lines.size()));
    }

    private static String message(Exception e, LaunchPlan plan) {
        String program = plan.command().isEmpty() ? "" : plan.command().getFirst();
        String hint = program.startsWith("wt") ? " Is Windows Terminal installed?"
                : program.startsWith("pwsh") ? " Is PowerShell 7 (pwsh) installed?"
                : program.startsWith("bash") ? " Is Git Bash on PATH?"
                : "";
        return e.getMessage() + hint;
    }
}
