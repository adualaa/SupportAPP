package com.mobina.support.storage;

import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

/**
 * Local file-system storage for call recordings.
 * <p>
 * A production deployment would swap this for object storage (S3, GCS, etc.);
 * the surface is intentionally minimal so the substitution is localised to
 * this component.
 */
@Component
public class RecordingStorage {

    private final Path root;

    public RecordingStorage(@Value("${support.recordings.dir:./recordings}") String dir) {
        this.root = Paths.get(dir);
    }

    @PostConstruct
    void init() throws IOException {
        Files.createDirectories(root);
    }

    /**
     * Persist the given recording bytes and return the generated recording id.
     */
    public String save(byte[] content) {
        String id = UUID.randomUUID().toString();
        Path target = root.resolve(id + ".bin");
        try {
            Files.write(target, content);
        } catch (IOException e) {
            throw new RuntimeException("Failed to persist recording " + id, e);
        }
        return id;
    }

    /**
     * Load the bytes of a previously stored recording.
     *
     * @throws IllegalArgumentException if no recording with that id exists
     */
    public byte[] load(String recordingId) {
        Path file = pathOf(recordingId);
        if (!Files.exists(file)) {
            throw new IllegalArgumentException("Recording not found: " + recordingId);
        }
        try {
            return Files.readAllBytes(file);
        } catch (IOException e) {
            throw new RuntimeException("Failed to read recording " + recordingId, e);
        }
    }

    public boolean exists(String recordingId) {
        return Files.exists(pathOf(recordingId));
    }

    public void delete(String recordingId) {
        Path file = pathOf(recordingId);
        try {
            Files.deleteIfExists(file);
        } catch (IOException e) {
            throw new RuntimeException("Failed to delete recording " + recordingId, e);
        }
    }

    private Path pathOf(String recordingId) {
        String safe = recordingId == null ? "" : recordingId.replaceAll("[^a-zA-Z0-9_-]", "");
        return root.resolve(safe + ".bin");
    }
}
