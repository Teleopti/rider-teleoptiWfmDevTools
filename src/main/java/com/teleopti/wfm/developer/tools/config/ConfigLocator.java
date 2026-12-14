package com.teleopti.wfm.developer.tools.config;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Finds the config file for an open project.
 * <p>
 * Starting from each given folder (the project/solution folder), walks up towards the drive
 * root and returns the first config file found. The folder containing it is the repo root. This works for
 * solutions in sub folders, repos without a solution file, and any JetBrains IDE.
 */
public final class ConfigLocator {

    /** Name of the plugin's config file (without extension) and of its folder in the repo. */
    public static final String LEGACY_NAME = ".com.teleopti.wfm.developer.tools";

    /** Config file names, most preferred first. YAML wins if a repo has both. */
    public static final List<String> FILE_NAMES = List.of(
            LEGACY_NAME + ".yaml",
            LEGACY_NAME + ".yml",
            LEGACY_NAME + ".json"
    );

    /** Folders in the repo root where the plugin looks for files, like icons, most preferred first. */
    public static final List<String> PLUGIN_FOLDERS = List.of(LEGACY_NAME);

    /**
     * Where an icon file named in the config can be: in the plugin's folder in the repo, or relative to the
     * repo root. Most preferred first.
     */
    public static List<Path> iconCandidates(String icon, Path root) {
        List<Path> candidates = new ArrayList<>();
        try {
            for (String folder : PLUGIN_FOLDERS) {
                candidates.add(root.resolve(folder).resolve(icon).normalize());
            }
            candidates.add(root.resolve(icon).normalize());
        } catch (RuntimeException ignored) {
            // not a valid path
        }
        return candidates;
    }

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
