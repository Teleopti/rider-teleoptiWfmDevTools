package com.teleopti.wfm.developer.tools.config;

import java.nio.file.Path;
import java.util.List;

/**
 * A parsed config file.
 *
 * @param file  the config file
 * @param root  the repo root: the folder the config file is in
 * @param title the main menu's title
 */
public record RepoConfig(Path file, Path root, String title, List<ActionDef> menu, List<ActionDef> toolbar) {
}
