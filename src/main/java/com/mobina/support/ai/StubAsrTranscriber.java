package com.mobina.support.ai;

import org.springframework.stereotype.Component;

/**
 * No-op ASR implementation. Returns an empty transcript so the async pipeline
 * marks recordings as attempted without producing text. Replace with a real
 * provider implementation of {@link AsrTranscriber} for live transcription.
 */
@Component
public class StubAsrTranscriber implements AsrTranscriber {

    @Override
    public String transcribe(String recordingId) {
        return "";
    }
}
