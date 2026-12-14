package com.teleopti.wfm.developer.tools.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.Collection;
import java.util.Optional;
import java.util.function.LongSupplier;
import java.util.function.Supplier;

/**
 * Keeps the parsed config of one project.
 * <p>
 * The IDE asks for menu/toolbar contents many times per second. Instead of reading and parsing the file each
 * time (as the plugin used to), this looks for the file at most once per {@code recheckMillis} and only
 * re-parses when the file, its size or its modification time changed.
 */
public final class ConfigCache {

    public sealed interface State permits Missing, Loaded, Failed {
        /** Increases every time the state changes, so callers can rebuild only when needed. */
        long version();
    }

    /** No config file found: the plugin's menu and toolbar are hidden. */
    public record Missing(long version) implements State {
    }

    public record Loaded(RepoConfig config, long version) implements State {
    }

    public record Failed(Path file, String message, long version) implements State {
    }

    private final LongSupplier clock;
    private final long recheckMillis;

    private boolean checked;
    private long lastCheck;
    private Path file;
    private FileTime modified;
    private long size;
    private long version;
    private State state = new Missing(0);

    public ConfigCache(LongSupplier clock, long recheckMillis) {
        this.clock = clock;
        this.recheckMillis = recheckMillis;
    }

    public synchronized State get(Supplier<Collection<Path>> startDirs) {
        long now = clock.getAsLong();
        if (checked && now - lastCheck < recheckMillis) {
            return state;
        }
        checked = true;
        lastCheck = now;

        Optional<Path> found = ConfigLocator.find(startDirs.get());
        if (found.isEmpty()) {
            if (!(state instanceof Missing)) {
                file = null;
                state = new Missing(++version);
            }
            return state;
        }

        Path f = found.get();
        FileTime m;
        long s;
        try {
            m = Files.getLastModifiedTime(f);
            s = Files.size(f);
        } catch (IOException e) {
            file = null;
            state = new Failed(f, "Can't read " + f + ": " + e.getMessage(), ++version);
            return state;
        }
        if (f.equals(file) && m.equals(modified) && s == size) {
            return state;
        }

        file = f;
        modified = m;
        size = s;
        try {
            state = new Loaded(ConfigParser.parse(f), ++version);
        } catch (ConfigException e) {
            state = new Failed(f, e.getMessage(), ++version);
        }
        return state;
    }
}
