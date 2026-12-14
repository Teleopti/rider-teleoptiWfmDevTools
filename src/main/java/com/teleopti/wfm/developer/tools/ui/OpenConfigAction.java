package com.teleopti.wfm.developer.tools.ui;

import com.intellij.openapi.actionSystem.ActionUpdateThread;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.fileEditor.OpenFileDescriptor;
import com.intellij.openapi.project.DumbAware;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vfs.LocalFileSystem;
import com.intellij.openapi.vfs.VirtualFile;
import org.jetbrains.annotations.NotNull;

import java.nio.file.Path;

/** Shown in the menu instead of the actions when the config file has an error. */
public final class OpenConfigAction extends AnAction implements DumbAware {

    private final Path file;

    public OpenConfigAction(Path file) {
        super("Config error: open " + file.getFileName());
        this.file = file;
    }

    @Override
    public @NotNull ActionUpdateThread getActionUpdateThread() {
        return ActionUpdateThread.BGT;
    }

    @Override
    public void actionPerformed(@NotNull AnActionEvent e) {
        if (e.getProject() != null) {
            open(e.getProject(), file);
        }
    }

    public static void open(Project project, Path file) {
        VirtualFile virtualFile = LocalFileSystem.getInstance().refreshAndFindFileByNioFile(file);
        if (virtualFile != null) {
            new OpenFileDescriptor(project, virtualFile).navigate(true);
        }
    }
}
