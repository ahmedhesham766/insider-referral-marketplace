# API contract

`openapi.yaml` describes every REST endpoint (OpenAPI is a plain API-description format — nothing to do with AI).
`backend/src/test/java/com/insider/referral/ApiSpecTest.java` fails the build if a `$ref` breaks or an operationId repeats.

## Clients

- **Angular**: hand-written typed client in `web/src/app/core/api.service.ts` + `api.models.ts`,
  one method per `operationId`. Keep it in step with this file when an endpoint changes.
- **Flutter**: same approach planned (a Dart `Api` class mirroring the operationIds).

## Conventions

- Auth: `Authorization: Bearer <accessToken>` (15 min). Refresh with `/api/v1/auth/refresh`; refresh tokens rotate.
- Errors: `{ code, message, fields?, timestamp }`. Clients translate `code` (e.g. `ACTIVE_REQUEST_EXISTS`).
- Realtime: STOMP at `/ws`, CONNECT header `Authorization: Bearer …`, subscribe `/user/queue/notifications`.
- Notification payloads include `link` (e.g. `/requests/42`) for deep links from push notifications.
