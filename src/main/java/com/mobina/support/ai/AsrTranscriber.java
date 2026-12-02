package com.mobina.support.ai;

/**
 * Replaceable speech-to-text seam.
 * <p>
 * The default implementation ({@link StubAsrTranscriber}) returns no text so
 * the async pipeline is inert until a real ASR provider (self-hosted Whisper,
 * a cloud STT service, etc.) is wired in.
 */
public interface AsrTranscriber {

    /**
     * Transcribe the archived recording identified by its storage handle.
     *
     * @param recordingId the storage handle returned by
     *                    {@link com.mobina.support.storage.RecordingStorage#save(byte[])}
     * @return the transcript text, or empty/null if nothing was transcribed
     */
    String transcribe(String recordingId);
}
