package com.medimap.store;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.medimap.security.PasswordService;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.*;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Tiny JSON-file datastore (swap for JPA/Postgres later).
 * <p>
 * Node handled one request at a time; to keep identical semantics every /api request holds {@link #lock()}
 * (see ApiFilter), so controllers can mutate {@link #db()} freely and then call {@link #save()}.
 */
@Component
public class DataStore {
    private static final Logger log = LoggerFactory.getLogger(DataStore.class);

    private final Path dir;
    private final Path file;
    private final PasswordService passwords;
    private final ObjectMapper mapper = new ObjectMapper().configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    private final ReentrantLock lock = new ReentrantLock();
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "db-writer");
        t.setDaemon(true);
        return t;
    });
    private ScheduledFuture<?> pending;
    private volatile Database db;

    public DataStore(@Value("${medimap.data-dir}") String dataDir, PasswordService passwords) {
        this.dir = Paths.get(dataDir);
        this.file = dir.resolve("db.json");
        this.passwords = passwords;
    }

    @PostConstruct
    void init() throws IOException {
        Files.createDirectories(dir);
        if (Files.exists(file)) {
            db = mapper.readValue(file.toFile(), Database.class);
            log.info("[db] loaded {}", file.toAbsolutePath());
        } else {
            db = SeedData.generate(passwords);
            persist();
            log.info("[db] seeded fresh database at {}", file.toAbsolutePath());
        }
    }

    public Database db() { return db; }

    public ReentrantLock lock() { return lock; }

    /** Debounced write (150 ms), like the Node version. Call while holding the lock. */
    public synchronized void save() {
        if (pending != null) pending.cancel(false);
        pending = scheduler.schedule(this::persist, 150, TimeUnit.MILLISECONDS);
    }

    @PreDestroy
    public void flush() {
        synchronized (this) {               // never hold this monitor while taking the request lock
            if (pending != null) pending.cancel(false);
        }
        if (db != null) persist();
        scheduler.shutdown();
    }

    private void persist() {
        lock.lock();
        try {
            Path tmp = file.resolveSibling("db.json.tmp");
            mapper.writeValue(tmp.toFile(), db);
            try {
                Files.move(tmp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } finally {
            lock.unlock();
        }
    }
}
