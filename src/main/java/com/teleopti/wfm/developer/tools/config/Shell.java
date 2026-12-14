package com.teleopti.wfm.developer.tools.config;

/** The shell a script runs in. In config files: lowercase, e.g. {@code shell: pwsh}. */
public enum Shell {
    /** cmd.exe; scripts are .bat files. The default on Windows. */
    CMD,
    /** Windows PowerShell 5 (powershell.exe); scripts are .ps1 files. */
    POWERSHELL,
    /** PowerShell 7+ (pwsh); scripts are .ps1 files. */
    PWSH,
    /** bash (on Windows: Git Bash's bash.exe must be first on PATH); scripts are .sh files. Default elsewhere. */
    BASH
}
