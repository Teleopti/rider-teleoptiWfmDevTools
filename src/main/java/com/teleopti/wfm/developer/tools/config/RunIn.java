package com.teleopti.wfm.developer.tools.config;

/** Where an action runs. In config files: lowercase, e.g. {@code runIn: ide}. */
public enum RunIn {
    /** A separate console window (can be moved to another screen). The default. */
    WINDOW,
    /** Windows Terminal (wt.exe). */
    TERMINAL,
    /** The IDE's Run tool window, with output, Stop and Rerun. */
    IDE,
    /** No window; a notification when it finishes, with the end of the output if it failed. */
    BACKGROUND
}
