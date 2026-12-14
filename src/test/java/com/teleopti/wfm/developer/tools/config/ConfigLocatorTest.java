package com.teleopti.wfm.developer.tools.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfigLocatorTest {

    static final String NAME = ConfigLocator.LEGACY_NAME + ".json";

    @TempDir
    Path repo;

    @Test
    void findsConfigInStartFolder() throws IOException {
        Path config = Files.writeString(repo.resolve(NAME), "{}");
        assertEquals(Optional.of(config), ConfigLocator.find(List.of(repo)));
    }

    @Test
    void findsConfigInParentWhenSolutionIsInSubFolder() throws IOException {
        Path config = Files.writeString(repo.resolve(NAME), "{}");
        Path solutionDir = Files.createDirectories(repo.resolve("src").resolve("app"));
        assertEquals(Optional.of(config), ConfigLocator.find(List.of(solutionDir)));
    }

    @Test
    void nearestConfigWins() throws IOException {
        Files.writeString(repo.resolve(NAME), "{}");
        Path sub = Files.createDirectories(repo.resolve("sub"));
        Path nearer = Files.writeString(sub.resolve(NAME), "{}");
        assertEquals(Optional.of(nearer), ConfigLocator.find(List.of(sub)));
    }

    @Test
    void noSolutionFileNeeded() throws IOException {
        // Earlier versions also required a .sln/.slnx next to the config.
        Path config = Files.writeString(repo.resolve(NAME), "{}");
        assertTrue(Files.list(repo).noneMatch(p -> p.toString().endsWith(".sln")));
        assertEquals(Optional.of(config), ConfigLocator.find(List.of(repo)));
    }

    @Test
    void folderWithConfigNameIsNotAConfigFile() throws IOException {
        Files.createDirectories(repo.resolve(NAME));
        assertEquals(Optional.empty(), ConfigLocator.find(List.of(repo.resolve(NAME))));
    }

    @Test
    void nothingFound() {
        assertEquals(Optional.empty(), ConfigLocator.find(List.of(repo)));
    }
}
