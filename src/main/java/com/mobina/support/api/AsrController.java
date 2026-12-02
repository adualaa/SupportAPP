package com.mobina.support.api;

import com.mobina.support.service.TranscriptionService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Manual triggers for the async ASR pipeline (the pipeline also runs on a
 * schedule). Useful for tests and for forcing transcription after wiring a
 * real ASR provider.
 */
@RestController
@RequestMapping("/api/asr")
public class AsrController {

    private final TranscriptionService transcriptionService;

    public AsrController(TranscriptionService transcriptionService) {
        this.transcriptionService = transcriptionService;
    }

    @PostMapping("/transcribe-pending")
    public Map<String, Integer> transcribePending() {
        return Map.of("processed", transcriptionService.runPendingTranscription());
    }
}
