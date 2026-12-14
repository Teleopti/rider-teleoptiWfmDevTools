package com.teleopti.wfm.developer.tools.ui;

import com.intellij.openapi.diagnostic.Logger;
import com.intellij.openapi.util.IconLoader;

import javax.swing.Icon;
import java.nio.file.Path;

/** Loads action icons. */
public final class ActionIcons {

    private static final Logger LOG = Logger.getInstance(ActionIcons.class);

    private ActionIcons() {
    }

    public static Icon load(String icon, Path root) {
        if (icon == null || icon.isBlank()) {
            return null;
        }
        // Icons bundled with the plugin (the original set used by the WFM repo).
        Icon bundled = IconLoader.findIcon("/" + icon, ActionIcons.class);
        if (bundled == null) {
            LOG.warn("Icon not found: " + icon);
        }
        return bundled;
    }
}
