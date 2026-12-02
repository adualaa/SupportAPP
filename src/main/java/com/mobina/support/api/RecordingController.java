package com.mobina.support.api;

import com.mobina.support.storage.RecordingStorage;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Serves archived call audio by recording id.
 */
@RestController
@RequestMapping("/api/recordings")
public class RecordingController {

    private final RecordingStorage recordingStorage;

    public RecordingController(RecordingStorage recordingStorage) {
        this.recordingStorage = recordingStorage;
    }

    @GetMapping("/{recordingId}")
    public ResponseEntity<byte[]> get(@PathVariable String recordingId) {
        byte[] data = recordingStorage.load(recordingId);
        return ResponseEntity.ok()
                .header("Content-Type", "application/octet-stream")
                .body(data);
    }
}
