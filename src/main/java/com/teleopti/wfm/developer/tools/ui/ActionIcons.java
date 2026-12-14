package com.teleopti.wfm.developer.tools.ui;

import com.intellij.icons.AllIcons;
import com.intellij.openapi.diagnostic.Logger;
import com.intellij.openapi.util.IconLoader;
import com.teleopti.wfm.developer.tools.config.ConfigLocator;

import javax.swing.Icon;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Loads action icons. The {@code icon} setting can be:
 * <ul>
 *     <li>a built-in IDE icon: {@code AllIcons.Actions.Execute} (browse them with the "Icons" tool, or
 *     https://intellij-icons.jetbrains.design)</li>
 *     <li>an image file (svg/png) in the plugin's folder in the repo, or a path relative to the repo root</li>
 *     <li>one of the icons bundled with the plugin (the original WFM set), until v1.0</li>
 * </ul>
 */
public final class ActionIcons {

    private static final Logger LOG = Logger.getInstance(ActionIcons.class);
    private static final String BUILT_IN_PREFIX = "AllIcons.";

    private ActionIcons() {
    }

    public static Icon load(String icon, Path root) {
        if (icon == null || icon.isBlank()) {
            return null;
        }
        if (icon.startsWith(BUILT_IN_PREFIX)) {
            Icon builtIn = builtIn(icon);
            if (builtIn == null) {
                LOG.warn("Built-in icon not found: " + icon);
            }
            return builtIn;
        }
        for (Path candidate : ConfigLocator.iconCandidates(icon, root)) {
            if (Files.isRegularFile(candidate)) {
                try {
                    Icon fromFile = IconLoader.findIcon(candidate.toUri().toURL(), false);
                    if (fromFile != null) {
                        return fromFile;
                    }
                } catch (MalformedURLException e) {
                    LOG.warn("Can't load icon " + candidate, e);
                }
            }
        }
        Icon bundled = IconLoader.findIcon("/" + icon, ActionIcons.class);
        if (bundled == null) {
            LOG.warn("Icon not found: " + icon + " (looked in " + ConfigLocator.iconCandidates(icon, root) + ")");
        }
        return bundled;
    }

    /** "AllIcons.Actions.Execute" -> the field Execute of the nested class AllIcons.Actions. */
    static Icon builtIn(String name) {
        String[] parts = name.split("\\.");
        if (parts.length < 2) {
            return null;
        }
        try {
            Class<?> owner = AllIcons.class;
            for (int i = 1; i < parts.length - 1; i++) {
                owner = nested(owner, parts[i]);
                if (owner == null) {
                    return null;
                }
            }
            Object value = owner.getField(parts[parts.length - 1]).get(null);
            return value instanceof Icon icon ? icon : null;
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    private static Class<?> nested(Class<?> owner, String name) {
        for (Class<?> c : owner.getClasses()) {
            if (c.getSimpleName().equals(name)) {
                return c;
            }
        }
        return null;
    }
}
