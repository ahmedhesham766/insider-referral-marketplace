# Insider Referral Marketplace (MVP)

> **مش بتشتري ريفيرال… بتشتري رأي حد من جوه.**
> *Get reviewed by an insider. Get referred if you're a match.*

Two-sided platform (Egypt): verified employees (referrers) review candidates' CVs and refer the
good matches to HR; the candidate pays after landing an interview; the platform takes a commission.

```
/api       OpenAPI contract (source for generated web + mobile clients)
/backend   Java 21, Spring Boot 3.3, PostgreSQL, Flyway, JWT, STOMP WebSocket, S3/MinIO
/web       Angular 19 app (candidates, referrers, admin panel), Arabic RTL + English
/mobile    Flutter app (Android + iOS, candidates + referrers)    — not started yet
```

## Quick start without Docker (dev)

Backend on an embedded PostgreSQL, files on local disk (dev launcher lives in test sources, never shipped):

```bash
cd backend
PORT=8090 mvn spring-boot:test-run -Dspring-boot.run.main-class=com.insider.dev.DevServer
```

Web (proxies `/api` to the backend; set `API_TARGET` if it isn't on :8080):

```bash
cd web
npm install
API_TARGET=http://localhost:8090 npm start     # http://localhost:4200
```

Admin login: `admin@local.test` / `admin12345`. Phone OTP codes appear in the backend log as `[DEV SMS]`.

## Run locally

Requires Docker for the full stack:

```bash
docker compose up --build
```

- API: http://localhost:8080 (health: `/actuator/health`)
- MinIO console: http://localhost:9001 (minioadmin / minioadmin)
- Mailpit (dev inbox for notification emails): http://localhost:8025
- Seeded admin: `admin@local.test` / `admin12345` (set via `ADMIN_EMAIL` / `ADMIN_PASSWORD`)
- Phone OTP codes are printed in the backend log (`[DEV SMS]`) until a real SMS gateway is plugged in (`SmsSender`).

Backend only (needs PostgreSQL on :5432 and MinIO on :9000, e.g. `docker compose up db minio minio-init`):

```bash
cd backend
mvn spring-boot:run
```

## Tests

```bash
cd backend
mvn test
```

Integration tests run against real PostgreSQL: Testcontainers when Docker is available, otherwise
embedded PostgreSQL binaries (so they run on a machine without Docker too).

| Suite | Covers |
|---|---|
| `RequestStateMachineTest` | every allowed transition, actor permissions, terminal states, no step skipping |
| `ReferralRequestServiceTest` | one-active-request rule, re-request rules, points charge/refund, capacity, CLEAR, expiry, interview confirmation, rejection feedback, ownership |
| `PublicReferrerViewTest` | anonymous referrers never expose name / photo / LinkedIn / user id |
| `ReferralLifecycleIntegrationTest` | HTTP end-to-end: sign-up, phone OTP, LinkedIn verification by admin, dedup, anonymity, full lifecycle, CLEAR refund, authorization |
| `Phases5to7IntegrationTest` | HTTP end-to-end: chat (masking, attachments, access), proofs, Direct + Via-platform payments, commission dues and the overdue accept-block, interview dispute resolved by admin, report → block (blacklist, cancellations, refunds, login refused), unblock, ratings, admin stats |
| `ContactMaskerTest` | phones (incl. Arabic digits), emails (incl. "at/dot"), WhatsApp / Telegram / LinkedIn links masked; normal text untouched |
| `ApiSpecTest` | OpenAPI file is consistent |

## Phase status

| Phase | Backend | Angular | Flutter |
|---|---|---|---|
| 1 Foundation — monorepo, compose, OpenAPI, JWT + refresh rotation, phone OTP, roles, file upload, AR/EN + RTL | ✅ | ✅ | ⏳ |
| 2 Onboarding & LinkedIn-OTP verification, admin queue | ✅ | ✅ | ⏳ |
| 3 Opportunities, dedup, join as referrer, company-wide + interest notifications | ✅ | ✅ | ⏳ |
| 4 Points + daily reset, state machine, rejection, CLEAR, expiry jobs, history + timeline | ✅ | ✅ | ⏳ |
| 5 Chat (WebSocket, masking, attachments), proofs | ✅ | ✅ | ⏳ |
| 6 Payments (Direct / Via platform), commission dues, reminders | ✅ | ✅ | ⏳ |
| 7 Reports, blocking, ratings, admin users + stats | ✅ | ✅ | ⏳ |
| 8 Landing page | — | ✅ (basic) | — |

## Phases 5–7 in short

- **Chat** (`/requests/{id}/chat`): opens at ACCEPTED, writable until the request ends, readable forever.
  Phones (incl. Arabic digits), emails and WhatsApp/Telegram/LinkedIn links are replaced by `[hidden]`
  *before* storage. Messages carry the sender's role, never a user id. Delivered live on `/user/queue/chat`.
- **Proofs**: referral proof (optionally attached to "Sent to HR"), interview proof, payment and commission
  proofs. Chat attachments and proofs are downloadable only by the two parties and admins.
- **Payments** (`PaymentProvider` interface; MVP = manual InstaPay): payment becomes due when the interview
  is confirmed. Direct: candidate marks paid + screenshot → referrer confirms → commission due (20%) →
  referrer uploads proof → admin confirms. Unpaid commission past `payment.commissionOverdueDays` blocks
  accepting. Via platform: candidate pays the platform → admin confirms → admin records the payout (75%).
  Reminders on days 1/3/7 (10:00 Cairo) + a once-a-day "Remind candidate" button.
- **Disputes**: candidate can dispute a referrer's interview claim (stops auto-confirm). Either party can
  report from ACCEPTED onward. Admin case file = request, timeline, chat, proofs; actions: dismiss,
  block reported / reporter, confirm interview, close without payment. All audit-logged.
- **Blocking**: login refused immediately, tokens revoked, phone + LinkedIn blacklisted. A blocked referrer's
  offers close (pending candidates refunded); a blocked candidate's pending requests become `CANCELLED`
  (new terminal status, no refund). Unblock removes the blacklist entries.
- **Ratings**: after COMPLETED / NOT_SELECTED; candidate→referrer feeds the public track record,
  referrer→candidate is admin-only.
- **Admin**: payments / payouts / commissions queues, reports, user search + block/unblock, blacklist, stats
  (users, opportunities, requests by status, GMV, revenue collected, commission outstanding).

## Configuration

Every `[CONFIG]` value from the spec is a runtime setting (`SettingKey`), editable by admins at
`GET/PUT /api/v1/admin/settings`, e.g. `points.daily`, `points.requestCost`,
`request.responseTimeoutHours`, `request.acceptedTimeoutDays`, `request.allowReRequestAfterRejection`,
`request.clearIncludesAccepted`, `request.interviewConfirmDays`, `cv.maxBytes`,
`verification.otpTtlHours`, `verification.platformLinkedinUrl`, `offer.defaultPrice`,
`payment.commissionDirectPct`, `payment.commissionPlatformPct`, …

## Design decisions worth knowing

- **State machine is a pure table** (`RequestStateMachine`); `ReferralRequestService.apply` is the only
  place a status changes, so history, refunds and notifications can't be skipped.
- **DB-level guarantees**: partial unique index for "one active request per candidate + opportunity",
  and for "one open opportunity per company + job link / job id".
- **Anonymity** lives in one place: `PublicReferrerView.of`. Request history DTOs never include actor ids.
- **Points** reset at 00:00 Africa/Cairo and are also lazily reset on access; refunds are capped at the daily allowance and happen once per request.
- **Capacity** counts accepted requests; an accepted request that expires frees its slot.
- Blocked users lose access immediately (checked on every request, not only at token expiry).
- LinkedIn URLs and Egyptian phone numbers are normalized before uniqueness/blacklist checks.
