package com.teleopti.wfm.developer.tools;

import com.intellij.notification.Notification;
import com.intellij.notification.NotificationAction;
import com.intellij.notification.NotificationType;
import com.intellij.openapi.actionSystem.ActionManager;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.components.Service;
import com.intellij.openapi.diagnostic.Logger;
import com.intellij.openapi.project.Project;
import com.teleopti.wfm.developer.tools.config.ActionDef;
import com.teleopti.wfm.developer.tools.config.ConfigCache;
import com.teleopti.wfm.developer.tools.config.RepoConfig;
import com.teleopti.wfm.developer.tools.ui.OpenConfigAction;
import com.teleopti.wfm.developer.tools.ui.RepoAction;

import java.nio.file.Path;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The repo config of one open project, and the menu/toolbar actions built from it.
 * Actions are only re-created when the config file changes.
 */
@Service(Service.Level.PROJECT)
public final class RepoConfigService {

    private static final Logger LOG = Logger.getInstance(RepoConfigService.class);
    private static final long RECHECK_MILLIS = 1000;

    private final Project project;
    private final ConfigCache cache = new ConfigCache(System::currentTimeMillis, RECHECK_MILLIS);

    private long builtVersion = -1;
    private AnAction[] menu = AnAction.EMPTY_ARRAY;
    private AnAction[] toolbar = AnAction.EMPTY_ARRAY;

    public RepoConfigService(Project project) {
        this.project = project;
    }

    public static RepoConfigService getInstance(Project project) {
        return project.getService(RepoConfigService.class);
    }

    public synchronized ConfigCache.State state() {
        ConfigCache.State state = cache.get(this::startDirs);
        if (state.version() != builtVersion) {
            builtVersion = state.version();
            rebuild(state);
        }
        return state;
    }

    public synchronized AnAction[] menuActions() {
        state();
        return menu;
    }

    public synchronized AnAction[] toolbarActions() {
        state();
        return toolbar;
    }

    private void rebuild(ConfigCache.State state) {
        switch (state) {
            case ConfigCache.Loaded loaded -> {
                RepoConfig config = loaded.config();
                menu = createActions(config, config.menu());
                toolbar = createActions(config, config.toolbar());
                registerIds(menu, toolbar);
                LOG.info("Loaded " + config.file() + ": " + menu.length + " menu and " + toolbar.length + " toolbar actions");
            }
            case ConfigCache.Failed failed -> {
                menu = new AnAction[]{new OpenConfigAction(failed.file())};
                toolbar = AnAction.EMPTY_ARRAY;
                LOG.warn(failed.message());
                Notification notification = Notifier.create("Menu config has an error", failed.message(), NotificationType.ERROR);
                notification.addAction(NotificationAction.createSimpleExpiring("Open config file",
                        () -> OpenConfigAction.open(project, failed.file())));
                notification.notify(project);
            }
            case ConfigCache.Missing ignored -> {
                menu = AnAction.EMPTY_ARRAY;
                toolbar = AnAction.EMPTY_ARRAY;
            }
        }
    }

    private static AnAction[] createActions(RepoConfig config, List<ActionDef> defs) {
        return defs.stream().map(def -> new RepoAction(def, config)).toArray(AnAction[]::new);
    }

    /**
     * Registers each action under its id, like earlier versions did, so users can bind keyboard shortcuts
     * (Keymap) and find them with Find Action. Never replaces actions that belong to the IDE or other plugins.
     */
    private static void registerIds(AnAction[]... groups) {
        ActionManager actionManager = ActionManager.getInstance();
        Set<String> seen = new HashSet<>();
        for (AnAction[] group : groups) {
            for (AnAction action : group) {
                String id = ((RepoAction) action).def().id();
                if (!seen.add(id)) {
                    continue;
                }
                AnAction existing = actionManager.getAction(id);
                if (existing == null) {
                    actionManager.registerAction(id, action);
                } else if (existing instanceof RepoAction) {
                    actionManager.replaceAction(id, action);
                } else {
                    LOG.info("Action id '" + id + "' is already used by the IDE or another plugin; not registering it");
                }
            }
        }
    }

    /**
     * Where to start looking for the config file: the project folder (in Rider, the solution's folder).
     * {@link com.teleopti.wfm.developer.tools.config.ConfigLocator} walks up from there to the repo root.
     */
    private Collection<Path> startDirs() {
        String basePath = project.getBasePath();
        return basePath == null ? List.of() : List.of(Path.of(basePath));
    }
}
