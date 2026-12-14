package com.teleopti.wfm.developer.tools.exec;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/**
 * Everything needed to start an action's process: computed by {@link CommandBuilder}, executed by {@link Launcher}.
 *
 * @param scriptFile    file to write {@code scriptContent} to before starting, or null when there's no script
 * @param scriptContent the script, or null
 */
public record LaunchPlan(
        List<String> command,
        Path workDir,
        Map<String, String> environment,
        Path scriptFile,
        String scriptContent
) {
}
