package com.teleopti.wfm.developer.tools.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfigCacheTest {

    @TempDir
    Path repo;

    final AtomicLong now = new AtomicLong(1_000_000);
    final AtomicInteger lookups = new AtomicInteger();
    final ConfigCache cache = new ConfigCache(now::get, 1000);

    Supplier<Collection<Path>> startDirs() {
        return () -> {
            lookups.incrementAndGet();
            return List.of(repo);
        };
    }

    Path config() {
        return repo.resolve(ConfigLocator.LEGACY_NAME + ".json");
    }

    @Test
    void missingWhenNoConfig() {
        assertInstanceOf(ConfigCache.Missing.class, cache.get(startDirs()));
    }

    @Test
    void doesNotLookAgainWithinRecheckInterval() throws IOException {
        Files.writeString(config(), "{}");
        ConfigCache.State first = cache.get(startDirs());
        now.addAndGet(500);
        assertSame(first, cache.get(startDirs()));
        assertEquals(1, lookups.get());
    }

    @Test
    void unchangedFileIsNotParsedAgain() throws IOException {
        Files.writeString(config(), "{}");
        ConfigCache.State first = cache.get(startDirs());
        now.addAndGet(2000);
        assertSame(first, cache.get(startDirs()));
        assertEquals(2, lookups.get());
    }

    @Test
    void changedFileIsReloaded() throws IOException {
        Files.writeString(config(), "{}");
        ConfigCache.State first = cache.get(startDirs());

        Files.writeString(config(), """
                { "TeleoptiMenu": [ { "Id": "a", "Text": "A", "Run": [] } ] }
                """);
        Files.setLastModifiedTime(config(), FileTime.fromMillis(System.currentTimeMillis() + 5000));
        now.addAndGet(2000);

        ConfigCache.State second = cache.get(startDirs());
        assertNotEquals(first.version(), second.version());
        assertEquals(1, assertInstanceOf(ConfigCache.Loaded.class, second).config().menu().size());
    }

    @Test
    void brokenFileGivesFailedThenRecovers() throws IOException {
        Files.writeString(config(), "{ broken");
        ConfigCache.Failed failed = assertInstanceOf(ConfigCache.Failed.class, cache.get(startDirs()));
        assertTrue(failed.message().contains(config().getFileName().toString()), failed.message());

        Files.writeString(config(), "{}");
        Files.setLastModifiedTime(config(), FileTime.fromMillis(System.currentTimeMillis() + 5000));
        now.addAndGet(2000);
        assertInstanceOf(ConfigCache.Loaded.class, cache.get(startDirs()));
    }

    @Test
    void deletedFileGivesMissing() throws IOException {
        Files.writeString(config(), "{}");
        assertInstanceOf(ConfigCache.Loaded.class, cache.get(startDirs()));
        Files.delete(config());
        now.addAndGet(2000);
        assertInstanceOf(ConfigCache.Missing.class, cache.get(startDirs()));
    }
}
