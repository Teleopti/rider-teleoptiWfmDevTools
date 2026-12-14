package com.teleopti.wfm.developer.tools.ui;

import com.intellij.ide.trustedProjects.TrustedProjects;
import com.intellij.openapi.actionSystem.ActionUpdateThread;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.project.DumbAware;
import com.intellij.openapi.project.Project;
import com.intellij.util.ThreeState;
import com.teleopti.wfm.developer.tools.Notifier;
import com.teleopti.wfm.developer.tools.config.ActionDef;
import com.teleopti.wfm.developer.tools.config.RepoConfig;
import com.teleopti.wfm.developer.tools.exec.Launcher;
import org.jetbrains.annotations.NotNull;

/**
 * One menu/toolbar entry from the config. DumbAware: usable while the IDE is indexing.
 */
public final class RepoAction extends AnAction implements DumbAware {

    private final ActionDef def;
    private final RepoConfig config;

    public RepoAction(ActionDef def, RepoConfig config) {
        super(def.text(), description(def), ActionIcons.load(def.icon(), config.root()));
        this.def = def;
        this.config = config;
    }

    public ActionDef def() {
        return def;
    }

    @Override
    public @NotNull ActionUpdateThread getActionUpdateThread() {
        return ActionUpdateThread.BGT;
    }

    @Override
    public void actionPerformed(@NotNull AnActionEvent e) {
        Project project = e.getProject();
        if (project == null) {
            return;
        }
        // Commands come from a file in the repo, so they're effectively code: don't run them from a repo the
        // user explicitly chose not to trust. ("Not decided" is allowed, as earlier versions always ran.)
        if (TrustedProjects.INSTANCE.getProjectTrustedState(project) == ThreeState.NO) {
            Notifier.warning(project, "'" + def.text() + "' was not run",
                    "This project is not trusted, so commands from its menu config are not run.");
            return;
        }
        Launcher.launch(project, def, config);
    }

    private static String description(ActionDef def) {
        if (def.description() != null && !def.description().isBlank()) {
            return def.description();
        }
        if (def.run() != null && !def.run().isEmpty()) {
            return String.join(" ", def.run());
        }
        return null;
    }
}
