package com.teleopti.wfm.developer.tools.exec;

import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.diagnostic.Logger;
import com.intellij.openapi.project.Project;
import com.teleopti.wfm.developer.tools.Notifier;
import com.teleopti.wfm.developer.tools.config.ActionDef;
import com.teleopti.wfm.developer.tools.config.ConfigLocator;
import com.teleopti.wfm.developer.tools.config.RepoConfig;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;

/** Starts an action's process, off the UI thread. */
public final class Launcher {

    private static final Logger LOG = Logger.getInstance(Launcher.class);

    private Launcher() {
    }

    public static void launch(Project project, ActionDef action, RepoConfig config) {
        Path scriptDir = config.root().resolve(ConfigLocator.LEGACY_NAME);
        LaunchPlan plan = CommandBuilder.build(action, config.root(), scriptDir, cmdExe());
        ApplicationManager.getApplication().executeOnPooledThread(() -> start(project, action, plan));
    }

    private static void start(Project project, ActionDef action, LaunchPlan plan) {
        try {
            if (plan.scriptFile() != null) {
                Files.createDirectories(plan.scriptFile().getParent());
                Files.writeString(plan.scriptFile(), plan.scriptContent());
            }
            ProcessBuilder builder = new ProcessBuilder(plan.command()).directory(plan.workDir().toFile());
            builder.environment().putAll(plan.environment());
            LOG.info("Running '" + action.text() + "': " + plan.command());
            Process process = builder.start();
            // "cmd /c start" returns as soon as the new window is open; a non-zero exit means it couldn't start.
            if (process.waitFor(30, TimeUnit.SECONDS) && process.exitValue() != 0) {
                Notifier.error(project, "'" + action.text() + "' failed to start", "Exit code " + process.exitValue());
            }
        } catch (IOException e) {
            LOG.warn(e);
            Notifier.error(project, "Could not run '" + action.text() + "'", e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    static String cmdExe() {
        String windir = System.getenv("WINDIR");
        return windir == null ? "cmd.exe" : Path.of(windir, "System32", "cmd.exe").toString();
    }
}
