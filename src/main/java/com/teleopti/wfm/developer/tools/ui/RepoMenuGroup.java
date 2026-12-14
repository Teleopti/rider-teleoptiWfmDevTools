package com.teleopti.wfm.developer.tools.ui;

import com.intellij.openapi.actionSystem.ActionGroup;
import com.intellij.openapi.actionSystem.ActionUpdateThread;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.project.DumbAware;
import com.intellij.openapi.project.Project;
import com.teleopti.wfm.developer.tools.RepoConfigService;
import com.teleopti.wfm.developer.tools.config.ConfigCache;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** The plugin's main menu. Hidden in projects without a config file. */
public final class RepoMenuGroup extends ActionGroup implements DumbAware {

    public RepoMenuGroup() {
        super("Teleopti", true);
    }

    @Override
    public @NotNull ActionUpdateThread getActionUpdateThread() {
        return ActionUpdateThread.BGT;
    }

    @Override
    public void update(@NotNull AnActionEvent e) {
        Project project = e.getProject();
        ConfigCache.State state = project == null ? null : RepoConfigService.getInstance(project).state();
        e.getPresentation().setEnabledAndVisible(state instanceof ConfigCache.Loaded || state instanceof ConfigCache.Failed);
        if (state instanceof ConfigCache.Loaded loaded) {
            e.getPresentation().setText(loaded.config().title(), false);
        }
    }

    @Override
    public AnAction @NotNull [] getChildren(@Nullable AnActionEvent e) {
        Project project = e == null ? null : e.getProject();
        return project == null ? AnAction.EMPTY_ARRAY : RepoConfigService.getInstance(project).menuActions();
    }
}
