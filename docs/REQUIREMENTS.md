# MOBINA Support Assistant — Product Requirements Document

**Repository:** `adualaa/SupportAPP`
**Working branch:** `adualaa-mobina-support-app`
**Stack:** Java 17, Spring Boot 3.3, Spring Data JPA, H2 (dev) / PostgreSQL (prod candidate)
**Status:** Integration-ready scaffolding. Vendor APIs (SIP server, MOBINA ticket interface, AI/ASR provider) are not yet wired — all external surfaces are adapter seams with normalized stubs. The core data model, message sourcing (TEXT/TRANSCRIPT), the ASR seam + async transcription pipeline, recording-to-ticket linkage, and suggestion accept/reject feedback are implemented.

---

## 1. Overview

MOBINA is a locally developed software product with an end-user base that needs ongoing technical support. Today end-users reach the support team by phone over a local VoIP SIP infrastructure, and resolution knowledge lives only in agents' heads and in call recordings that are never reused.

The **MOBINA Support Assistant** is a Java/Spring Boot web application that:

1. Receives inbound support calls from the local SIP server and opens a support ticket for each call.
2. Archives the call audio (via the SIP server's recording API) and attaches the recording reference to the ticket.
3. Lets the end-user and the support agent hold a threaded Q&A conversation on the ticket (text now; voice-derived later).
4. Runs an **asynchronous pipeline** that transcribes archived call audio, extracts Q&A pairs from transcripts and text threads, and accumulates them into a reusable knowledge base.
5. Uses that knowledge base to generate **best-fit troubleshooting suggestions** and presents them to the end-user for self-service.
6. Lets the end-user **accept or reject** each suggestion, recording whether it was adequate to self-fix the problem — closing the learning loop.

### Goals
- Turn every support call into a structured, searchable ticket with attached audio.
- Capture resolution knowledge (from text Q&A and from voice transcripts) so it is reusable, not lost.
- Reduce repeat support load by offering end-users self-service diagnosis derived from prior resolved cases.
- Keep vendor-specific integration (SIP server, MOBINA ticket interface, AI/ASR provider) behind stable adapter seams so each can be substituted without re-architecting the core.

### Non-goals (this phase)
- Live PBX/MOBINA deployment — vendor APIs are unspecified, so normalized stubs stand in for now.
- Replacing the support team — suggestions are advisory; the agent remains in the loop.
- Real-time transcription — the AI/ASR pipeline is asynchronous over archived audio.
- A custom ASR/LLM model — an external provider is wired through a seam.

---

## 2. Personas & User Stories

**Personas**
- **End-user (MOBINA customer):** calls support, asks follow-up questions on the ticket, receives AI suggestions, and decides whether a suggestion fixes their problem.
- **Support agent:** answers Q&A on the ticket, resolves/closes tickets, and reviews AI suggestions for quality.
- **System (async pipeline):** transcribes archived audio, extracts Q&A, scores candidate resolved tickets, and persists suggestions.

**Primary user stories**
- **US-1** — As a SIP server, I POST a call event so the assistant creates a ticket and stores the recording reference.
- **US-2** — As an end-user, I open my ticket and ask a follow-up question so the agent can respond.
- **US-3** — As a support agent, I reply to the end-user and mark the ticket resolved when done.
- **US-4** — As the system, I transcribe the archived call audio and attach the transcript to the ticket.
- **US-5** — As the system, I compare a ticket's Q&A to resolved tickets' Q&A and persist ranked suggestions.
- **US-6** — As an end-user, I accept or reject a suggestion so the system learns whether it was adequate.

---

## 3. System Architecture

A single Spring Boot service with **four replaceable adapter seams**:

```
[SIP Server] --(call event + recording)--> [SipAdapter] --> CallIngestionController
                                                                  |
                                            TicketService --> Ticket (+ RecordingRef)
                                                                  |
[MOBINA / agent UI] <----(Q&A, status)---- TicketController       |
                                                                  |
[Archived audio] --(async)--> [AsrAdapter] --> transcript -------+
                                                                  |
                                    [KnowledgeAdvisor] <--- resolved Q&A
                                            |
                                 ranked suggestions --> end-user
                                            |
                          accept/reject feedback --> knowledge base
```

### Adapter boundaries (kept vendor-agnostic)
- **SIP adapter** — normalizes inbound call events and recording retrieval from the local VoIP SIP server. Today: a normalized ingestion endpoint; later: SIP-server webhooks / recording API.
- **MOBINA ticket adapter** — the surface the MOBINA software and agent UI use to read/write tickets and Q&A. Today: the REST API in `TicketController`; later: a MOBINA-native ticket interface if MOBINA exposes one.
- **ASR adapter** — transcribes archived call audio to text. Implemented as the `AsrTranscriber` seam with a no-op `StubAsrTranscriber`; swap in an external speech-to-text provider by implementing the interface.
- **Knowledge advisor** — produces suggestions from accumulated Q&A. Today: `LocalKnowledgeAdvisor` (offline token-overlap over resolved transcripts); later: an LLM-backed implementation.

---

## 4. Core Data Model

- **Ticket** — id, subject, status (`OPEN` / `IN_PROGRESS` / `RESOLVED` / `CLOSED`), customerName, customerContact, createdAt, updatedAt; has many `TicketMessage`, many `SolutionSuggestion`, and one `RecordingRef`.
- **TicketMessage** — id, ticket (FK), author (`CUSTOMER` / `AGENT` / `SYSTEM`), content (text), source (`TEXT` / `TRANSCRIPT`), createdAt.
- **RecordingRef** — id, ticket (FK), recordingId (storage handle), mimeType, durationSec, archivedAt, transcribed. Linked OneToOne to `Ticket`.
- **SolutionSuggestion** — id, ticket (FK), suggestedTicketId, score, summary, decision (`PENDING` / `ACCEPTED` / `REJECTED`), decidedAt, decidedBy, createdAt.
- **ResolvedCase (knowledge index)** — derived view from `RESOLVED` tickets + their transcript/text messages; indexed for retrieval by the advisor.

---

## 5. Key Flows

### 5.1 Call ingestion → ticket with recording
1. The SIP server signals a call event (caller, contact, subject, recording handle) to the SIP adapter.
2. `CallIngestionController` authorizes via `IntegrationAuthorizer`, stores the recording via `RecordingStorage` (local archive folder), creates a `Ticket`, and attaches a `RecordingRef` to it.
3. If a transcript is provided up front, it is appended as a message with `source=TRANSCRIPT`.

### 5.2 End-user ↔ support Q&A
1. End-user and agent post `TicketMessage`s via the ticket API.
2. The first end-user message moves the ticket `OPEN` → `IN_PROGRESS`.
3. The agent can `RESOLVE` or `CLOSE` the ticket.

### 5.3 Async transcription pipeline (wired with stub ASR)
1. A scheduled trigger (`@Scheduled`) selects `RecordingRef`s where `transcribed=false`; a manual `POST /api/asr/transcribe-pending` trigger is also available.
2. `AsrTranscriber` reads the archived audio and returns text (the stub returns empty until a real provider is plugged in).
3. Non-empty transcripts are appended to the ticket as messages (`source=TRANSCRIPT`); the recording is marked `transcribed=true`.

### 5.4 Suggestion generation
1. On ticket view (or explicitly), `KnowledgeAdvisor.suggest(ticket, transcript)` retrieves resolved tickets, scores them by Q&A similarity, and persists `SolutionSuggestion`s (`decision=PENDING`).
2. Idempotent — existing suggestions are not duplicated.

### 5.5 Self-service accept/reject loop
1. The end-user sees suggestions on their ticket.
2. They accept or reject each via `decideSuggestion`, recording `decidedBy`.
3. Accepted suggestions that precede a `RESOLVED` ticket reinforce the knowledge base; rejected ones are tracked for advisor tuning.

---

## 6. REST API

| Method | Path | Purpose |
|---|---|---|
| POST | `/api/calls/ingest` | SIP adapter: create ticket from call + recording (auth: `X-API-Key`) |
| POST | `/api/tickets` | Create ticket |
| GET | `/api/tickets?status=` | List / filter tickets |
| GET | `/api/tickets/{id}` | Ticket detail (recording + messages + suggestions) |
| POST | `/api/tickets/{id}/messages` | Add a Q&A message |
| POST | `/api/tickets/{id}/resolve` | Mark resolved |
| POST | `/api/tickets/{id}/close` | Close |
| GET | `/api/tickets/{id}/suggestions` | Compute / fetch suggestions |
| POST | `/api/tickets/{id}/suggestions/{sid}/decide` | Accept / reject a suggestion |
| GET | `/api/recordings/{recordingId}` | Fetch archived audio |
| POST | `/api/asr/transcribe-pending` | Manually run the ASR pipeline |

---

## 7. Module status

| Requirement | Module | Status |
|---|---|---|
| Call ingestion | `api/CallIngestionController`, `storage/RecordingStorage` | Done; recording attached as `RecordingRef` on `Ticket` |
| Ticket + Q&A | `domain/Ticket`, `domain/TicketMessage`, `service/TicketService`, `api/TicketController` | Done; `TicketMessage.source` (`TEXT`/`TRANSCRIPT`) added |
| Recording metadata | `domain/RecordingRef`, `repository/RecordingRefRepository`, `api/RecordingController` | Done |
| AI/ASR pipeline | `ai/AsrTranscriber`, `ai/StubAsrTranscriber`, `service/TranscriptionService`, `api/AsrController` | Seam + async pipeline done; real ASR provider pluggable |
| Knowledge advisor | `ai/KnowledgeAdvisor`, `ai/LocalKnowledgeAdvisor` | Done (offline); LLM-backed impl pluggable |
| Self-service loop | `domain/SolutionSuggestion`, `domain/SuggestionDecision`, decide endpoint | Done; `decidedBy` recorded |
| SIP auth seam | `api/IntegrationAuthorizer` | Done (`X-API-Key`); OAuth/mTLS pluggable |
| MOBINA ticket adapter | `api/TicketController` (de facto) | Formal port boundary still to extract |

---

## 8. Non-functional requirements
- **Configurable via `application.properties`** for API keys, recording directory, advisor thresholds, and ASR poll interval.
- **Idempotent ingestion and suggestion computation** to tolerate retries from the SIP server.
- **`open-in-view` disabled**; lazy collections are not accessed in controllers.
- **Persistence** — dev = H2 in-memory; prod candidate = PostgreSQL (swap datasource only).
- **Tests** for the advisor, storage, and transcription pipeline; end-to-end ingestion tests to follow once the SIP adapter is wired to a real PBX.

---

## 9. Open integration questions (block live deployment)
1. **SIP server** — what call-event mechanism: webhooks, AMI/ARI, or polling? What is the recording retrieval API (URL, auth, format/codec, max duration)?
2. **SIP auth** — does the SIP server support mutual TLS, OAuth, or a shared API key? (Current seam: `X-API-Key`.)
3. **MOBINA ticket interface** — does MOBINA expose its own ticket/Q&A API that we must mirror, or is this app the canonical ticket store?
4. **ASR provider** — self-hosted (Whisper/Vosk) or cloud? Expected audio format, language(s), and cost/latency budget?
5. **AI suggestion provider** — stay on the offline advisor, or wire an LLM? If LLM, which one, and what privacy constraints apply to call transcripts?
6. **Storage** — local archive folder (current) vs object storage (S3/MinIO) for recordings?
7. **Identities** — how are end-users and agents authenticated (SSO with MOBINA, or local accounts)?

---

## 10. Assumptions & constraints
- Vendor APIs are unspecified, so every external integration is a seam with a normalized stub.
- `mvn test` has not been executed (Java and Maven are absent in the authoring environment); tests are written but unverified.
- `README.md` is intentionally minimal; it should be expanded once this PRD is ratified.

---

## 11. Implementation status (this phase)
- `RecordingRef` entity linked OneToOne to `Ticket`, persisted on call ingestion.
- `TicketMessage.source` (`TEXT` / `TRANSCRIPT`) propagated through the service and API.
- `AsrTranscriber` seam + `StubAsrTranscriber` + `TranscriptionService` (`@Scheduled`) + manual trigger endpoint.
- `SolutionSuggestion.decidedBy` recorded on accept/reject.
- `GET /api/recordings/{id}` and `POST /api/asr/transcribe-pending` endpoints added.
- `TranscriptionServiceTest` added.
- Still open: extract a formal MOBINA ticket port, wire a real ASR provider, wire the SIP server's call-event/recording API.
