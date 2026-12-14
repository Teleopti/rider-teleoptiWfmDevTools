package com.teleopti.wfm.developer.tools.config;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Finds the config file for an open project.
 * <p>
 * Starting from each given folder (the project/solution folder, then VCS roots), walks up towards the drive
 * root and returns the first config file found. The folder containing it is the repo root. This works for
 * solutions in sub folders, repos without a solution file, and any JetBrains IDE.
 */
public final class ConfigLocator {

    /** Name of the plugin's config file (without extension) and of its folder in the repo. */
    public static final String LEGACY_NAME = ".com.teleopti.wfm.developer.tools";

    /** Config file names, most preferred first. */
    public static final List<String> FILE_NAMES = List.of(
            LEGACY_NAME + ".json"
    );

    private ConfigLocator() {
    }

    public static Optional<Path> find(Collection<Path> startDirs) {
        for (Path start : startDirs) {
            if (start == null) {
                continue;
            }
            for (Path dir = start.toAbsolutePath().normalize(); dir != null; dir = dir.getParent()) {
                for (String name : FILE_NAMES) {
                    Path candidate = dir.resolve(name);
                    if (Files.isRegularFile(candidate)) {
                        return Optional.of(candidate);
                    }
                }
            }
        }
        return Optional.empty();
    }
}
