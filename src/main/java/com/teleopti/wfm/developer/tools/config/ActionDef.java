package com.teleopti.wfm.developer.tools.config;

import java.util.List;

/**
 * One menu or toolbar entry, normalized from whichever config format it came from.
 *
 * @param id        stable id; also the action id in the IDE (so it can get a keyboard shortcut)
 * @param directory working directory relative to the repo root; null or empty means the repo root
 * @param run       command and arguments to run; an empty list opens a console in {@code directory};
 *                  null when the action has a {@code script} instead
 * @param script    script text (lines separated by newlines), or null
 * @param shell     shell for the script/console; null means the OS default
 * @param runIn     where it runs
 * @param keepOpen  whether a console window stays open after the command finished
 */
public record ActionDef(
        String id,
        String text,
        String description,
        String icon,
        String directory,
        List<String> run,
        String script,
        Shell shell,
        RunIn runIn,
        boolean keepOpen
) {
    public boolean opensConsole() {
        return script == null && run != null && run.isEmpty();
    }
}
