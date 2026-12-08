package com.mobina.support.storage;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RecordingStorageTest {

    private Path tempDir;
    private RecordingStorage storage;

    private void newStorage() throws IOException {
        tempDir = Files.createTempDirectory("recording-storage-test");
        storage = new RecordingStorage(tempDir.toString());
        storage.init();
    }

    @AfterEach
    void cleanup() throws IOException {
        if (tempDir != null && Files.exists(tempDir)) {
            Files.walkFileTree(tempDir, new SimpleFileVisitor<>() {
                @Override
                public FileVisitResult visitFile(Path f, BasicFileAttributes a) throws IOException {
                    Files.delete(f);
                    return FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult postVisitDirectory(Path d, IOException exc) throws IOException {
                    Files.delete(d);
                    return FileVisitResult.CONTINUE;
                }
            });
        }
    }

    @Test
    void savesAndLoadsRecording() throws IOException {
        newStorage();
        byte[] content = "hello-call-recording".getBytes();
        String id = storage.save(content);

        assertThat(id).isNotBlank();
        assertThat(storage.exists(id)).isTrue();
        assertThat(storage.load(id)).isEqualTo(content);
    }

    @Test
    void loadThrowsForMissingRecording() throws IOException {
        newStorage();
        assertThatThrownBy(() -> storage.load("nope"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Recording not found");
    }

    @Test
    void deletesRecording() throws IOException {
        newStorage();
        String id = storage.save(new byte[]{1, 2, 3});
        storage.delete(id);
        assertThat(storage.exists(id)).isFalse();
    }
}
