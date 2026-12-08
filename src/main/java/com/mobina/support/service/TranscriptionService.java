package com.mobina.support.service;

import com.mobina.support.ai.AsrTranscriber;
import com.mobina.support.domain.MessageAuthor;
import com.mobina.support.domain.MessageSource;
import com.mobina.support.domain.RecordingRef;
import com.mobina.support.repository.RecordingRefRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Asynchronous pipeline that transcribes archived call recordings and appends
 * each transcript to its ticket as a {@link MessageSource#TRANSCRIPT} message.
 */
@Service
public class TranscriptionService {

    private static final Logger log = LoggerFactory.getLogger(TranscriptionService.class);

    private final RecordingRefRepository recordingRefRepository;
    private final TicketService ticketService;
    private final AsrTranscriber asrTranscriber;

    public TranscriptionService(RecordingRefRepository recordingRefRepository,
                                TicketService ticketService,
                                AsrTranscriber asrTranscriber) {
        this.recordingRefRepository = recordingRefRepository;
        this.ticketService = ticketService;
        this.asrTranscriber = asrTranscriber;
    }

    /**
     * Periodic trigger for the pipeline. Also callable manually via the ASR
     * controller endpoint.
     */
    @Scheduled(fixedDelayString = "${support.asr.poll-interval-ms:60000}")
    @Transactional
    public void transcribePending() {
        doTranscribePending();
    }

    /**
     * Manual trigger. Returns the number of recordings processed.
     */
    @Transactional
    public int runPendingTranscription() {
        return doTranscribePending();
    }

    private int doTranscribePending() {
        List<RecordingRef> pending = recordingRefRepository.findByTranscribedFalse();
        int processed = 0;
        for (RecordingRef ref : pending) {
            try {
                String transcript = asrTranscriber.transcribe(ref.getRecordingId());
                if (transcript != null && !transcript.isBlank()) {
                    Long ticketId = ref.getTicket().getId();
                    ticketService.addMessage(ticketId, MessageAuthor.SYSTEM, transcript, MessageSource.TRANSCRIPT);
                }
                ref.setTranscribed(true);
                recordingRefRepository.save(ref);
                processed++;
            } catch (Exception e) {
                log.warn("Transcription failed for recording {}: {}", ref.getRecordingId(), e.getMessage());
            }
        }
        return processed;
    }
}
