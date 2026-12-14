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

/** Toolbar buttons from the config. Not a popup: the buttons are shown inline. */
public final class RepoToolbarGroup extends ActionGroup implements DumbAware {

    public RepoToolbarGroup() {
        super("FlowBar", false);
    }

    @Override
    public @NotNull ActionUpdateThread getActionUpdateThread() {
        return ActionUpdateThread.BGT;
    }

    @Override
    public void update(@NotNull AnActionEvent e) {
        Project project = e.getProject();
        ConfigCache.State state = project == null ? null : RepoConfigService.getInstance(project).state();
        e.getPresentation().setEnabledAndVisible(state instanceof ConfigCache.Loaded);
    }

    @Override
    public AnAction @NotNull [] getChildren(@Nullable AnActionEvent e) {
        Project project = e == null ? null : e.getProject();
        return project == null ? AnAction.EMPTY_ARRAY : RepoConfigService.getInstance(project).toolbarActions();
    }
}
