package com.mobina.support.domain;

import jakarta.persistence.*;

import java.time.Instant;

/**
 * Metadata for a call recording archived by the SIP server, linked to the
 * ticket it belongs to. The actual audio bytes live in
 * {@link com.mobina.support.storage.RecordingStorage}; this entity holds the
 * storage handle and transcription state.
 */
@Entity
public class RecordingRef {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(mappedBy = "recordingRef")
    private Ticket ticket;

    @Column(nullable = false)
    private String recordingId;

    private String mimeType;

    private Long durationSec;

    @Column(nullable = false, updatable = false)
    private Instant archivedAt;

    @Column(nullable = false)
    private boolean transcribed = false;

    @PrePersist
    void prePersist() {
        this.archivedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Ticket getTicket() {
        return ticket;
    }

    public void setTicket(Ticket ticket) {
        this.ticket = ticket;
    }

    public String getRecordingId() {
        return recordingId;
    }

    public void setRecordingId(String recordingId) {
        this.recordingId = recordingId;
    }

    public String getMimeType() {
        return mimeType;
    }

    public void setMimeType(String mimeType) {
        this.mimeType = mimeType;
    }

    public Long getDurationSec() {
        return durationSec;
    }

    public void setDurationSec(Long durationSec) {
        this.durationSec = durationSec;
    }

    public Instant getArchivedAt() {
        return archivedAt;
    }

    public boolean isTranscribed() {
        return transcribed;
    }

    public void setTranscribed(boolean transcribed) {
        this.transcribed = transcribed;
    }
}
