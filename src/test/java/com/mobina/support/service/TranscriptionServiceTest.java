package com.mobina.support.service;

import com.mobina.support.ai.AsrTranscriber;
import com.mobina.support.domain.MessageAuthor;
import com.mobina.support.domain.MessageSource;
import com.mobina.support.domain.RecordingRef;
import com.mobina.support.domain.Ticket;
import com.mobina.support.repository.RecordingRefRepository;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TranscriptionServiceTest {

    @Test
    void marksTranscribedAndAddsMessageWhenTranscriptReturned() {
        RecordingRefRepository recordingRefRepository = mock(RecordingRefRepository.class);
        TicketService ticketService = mock(TicketService.class);
        AsrTranscriber asr = mock(AsrTranscriber.class);

        Ticket ticket = new Ticket();
        ticket.setId(7L);
        RecordingRef ref = new RecordingRef();
        ref.setId(1L);
        ref.setRecordingId("rec-123");
        ref.setTicket(ticket);

        when(recordingRefRepository.findByTranscribedFalse()).thenReturn(List.of(ref));
        when(asr.transcribe("rec-123")).thenReturn("hello world transcript");

        TranscriptionService service = new TranscriptionService(recordingRefRepository, ticketService, asr);
        int processed = service.runPendingTranscription();

        assertThat(processed).isEqualTo(1);
        verify(ticketService).addMessage(eq(7L), eq(MessageAuthor.SYSTEM), eq("hello world transcript"), eq(MessageSource.TRANSCRIPT));
        assertThat(ref.isTranscribed()).isTrue();
    }

    @Test
    void marksTranscribedButAddsNoMessageWhenTranscriptEmpty() {
        RecordingRefRepository recordingRefRepository = mock(RecordingRefRepository.class);
        TicketService ticketService = mock(TicketService.class);
        AsrTranscriber asr = mock(AsrTranscriber.class);

        Ticket ticket = new Ticket();
        ticket.setId(7L);
        RecordingRef ref = new RecordingRef();
        ref.setId(1L);
        ref.setRecordingId("rec-123");
        ref.setTicket(ticket);

        when(recordingRefRepository.findByTranscribedFalse()).thenReturn(List.of(ref));
        when(asr.transcribe("rec-123")).thenReturn("");

        TranscriptionService service = new TranscriptionService(recordingRefRepository, ticketService, asr);
        int processed = service.runPendingTranscription();

        assertThat(processed).isEqualTo(1);
        verify(ticketService, never()).addMessage(anyLong(), any(), anyString(), any());
        assertThat(ref.isTranscribed()).isTrue();
    }
}
