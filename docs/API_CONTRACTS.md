# API contracts

Production base URL is `https://api.tarmoqda.uz/v1`. Environments override the host at build time without embedding secrets.

## Endpoint groups

- Auth: `/client/auth/signup/otp`, `/client/auth/otp/verify`, `/client/auth/mobile/signup/create`, `/client/auth/mobile/signin`, `/client/auth/signout`, `/refresh`, resend and password-recovery paths.
- Profile: `/client/me`, `/resume/me`, `/resume/basics`, `/resume/contact`, `/resume/experience`, `/resume/education`, `/resume/skills`, `/resume/jobpref`.
- Discovery: `/client/dashboard`, `/open/jobs/search`, `/open/jobs/{id}`, `/open/biz/search`, `/open/biz/{id}`, `/open/biz/{id}/jobs`, recommended and saved client jobs.

Implemented discovery contracts use `GET /client/jobs/recommended?limit`, `GET /client/jobs/saved?page&limit`, `POST|DELETE /client/jobs/{id}/save`, `GET /open/biz/{id}` and `GET /open/biz/{id}/jobs?page&limit`. Recommended results may be a list or `{jobs|items}` and saved results use normalized pagination. Every job requires a stable `_id` and nonblank title; every company search result requires a stable `_id` and nonblank name. A present screening-question object requires nonblank question text. A `400` recommendation response remains typed and is presented as a profile-completion recovery action; it is not silently converted to empty content. Region and field values remain numeric because no authoritative lookup endpoint is declared in the current client contract.
- Applications: `/client/applications` list/create and `/{id}` detail/withdraw.

Applications use `GET /client/applications?page&limit&stage`, `GET /client/applications/{id}`, `POST /client/applications/{postId}` with `{answers:[{question,answer}]}`, and `DELETE /client/applications/{id}`. List responses may be an array or `{applications|items,pagination}`; stable application IDs are mandatory, and every present answer object requires nonblank question text. HTTP `409` is the duplicate-application signal. Withdrawal is locally rejected unless the known current stage is `applied` or `screening`, then requires server acknowledgement. The current contract has no timestamped stage-history array, so the UI presents an explicitly derived status progression without invented dates.
- Interviews: `GET /interview/mine`.

The verified interview response may be a list or an object containing `interviews` or `items`, after the common `data` envelope is removed. Every item requires a stable `_id` and positive `scheduledAt` epoch-millisecond value. Supported type values are `phone`, `video` and `in_person`; supported status values are `scheduled`, `completed`, `cancelled` and `no_show`. Unknown values remain explicit domain states rather than being silently discarded. Successful unknown object shapes are malformed responses, not empty schedules. The payload may contain a company reference, but it currently exposes no stable application or job-post ID; the client must not invent those links.
- Messaging/notifications: `/messaging`, list/send/read/archive and `/messaging/notifications` mutations.

Verified notification contracts are `GET /messaging/notifications?unreadOnly&page&limit`, `PUT /messaging/notifications/read` with `{ids:[...]}`, and `DELETE /messaging/notifications/one` with `{id}`. Lists may be arrays or objects containing `notifications` or `items` plus normalized pagination. Every notification requires a stable `_id`; unknown successful envelopes are malformed rather than empty. Only validated scalar `conversationId`, `postId`, `applicationId` and `interviewId` values can create destinations. Type-only fallbacks are restricted to `stage_change` and `interview*`. Device-token and preference endpoints remain conditional and must not be invoked until backend deployment is confirmed.

Verified messaging contracts are `GET /messaging/list`, `POST /messaging/send/{conversationId}` with `{text,messageType:"text"}`, `PUT /messaging/read/{conversationId}` and `PUT /messaging/archive/{conversationId}`. Conversation lists may be arrays or `{conversations}` after the common envelope is removed. Conversation and acknowledged message IDs are mandatory; when `lastMessage` is present it also requires a stable ID and nonblank text. The combined unread-count response is rejected when any conversation is malformed rather than undercounting messages. Text is trimmed and limited to 4,000 characters before networking. The current backend contract exposes only each conversation's `lastMessage`; it has no thread-history endpoint, pagination, client idempotency key or documented Socket.IO acknowledgement payload. The client therefore must not claim historical completeness, persist unacknowledged delivery as sent, or activate native realtime reconciliation until those contracts are confirmed.
- Uploads: `/upload/img/{type}`.
- Conditional backend contracts: `/client/devices/push-token`, `/client/notification-preferences`, `/client/account`.

Responses commonly use `{ok, data}`. Lists use a single `PageData` interpretation of page, limit, total, pages and hasMore. DTO parsing tolerates documented optional fields but rejects structurally invalid successful responses. Validation is atomic across each successful list: if any record or required nested record cannot map, the whole response is a typed serialization failure rather than partial content. Duplicate valid records may still be deduplicated by stable ID. Status and stable backend code drive errors; user-facing logic never matches localized message strings.

## Session refresh

Authenticated `/client/*` requests attach the secure access token. A 401 performs one coordinated `POST /refresh` using the refresh token as the Bearer credential, accepts flat or `tokens`/`session`/`auth` token envelopes, persists rotated tokens, and retries the original request once. Concurrent 401 responses share the refresh operation through Ktor's bearer provider. A 401, 403 or 404 refresh response, or a successful but malformed token response, clears the local session and emits one session-expiry event. Offline and 5xx refresh failures retain the session and remain retryable.

Bearer authentication also applies to protected `/resume`, `/interview`, `/messaging` and `/upload` routes. Public `/open/*`, authentication entry/recovery routes and the refresh request itself never receive the access token; sign-out is the authenticated exception.

## Resume contract

`GET /resume/me` may return the resume directly, inside `data`, or inside `data.resume`; 404 means the candidate has no resume yet. The resume fields are flat (`_id`, `firstname`, `lastname`, `headline`, `bio`, `address`) with nested contact, experience, education and `jobPref`. A successful resume without a stable `_id` is malformed because subsequent basics mutations require `rid`.

`PUT /resume/skills` replaces the complete `skills`, `langs` and `interests` arrays together; callers must always send the latest full snapshot of all three. Experience and education deletion paths use one-based indices, not local list IDs. Job types, fields and locations remain backend numeric codes until lookup contracts are verified.

Profile writes use `PUT /resume/basics`, `/resume/contact`, `/resume/skills`, `/resume/jobpref`, `/resume/experience` and `/resume/education`. Basics includes the stable resume ID as `rid`. Experience and education removals use `DELETE /resume/experience/{oneBasedIndex}` and `DELETE /resume/education/{oneBasedIndex}`. Local validation rejects missing required basics, experience and education fields, inverted salary ranges and indexes below one before any request is sent. Successful 2xx responses are authoritative; validation, authentication, conflict, rate-limit, offline and server failures remain typed and never depend on backend message text.

Verified job-type values are 1 full-time, 2 part-time, 3 contract and 4 internship. Until field and region lookup endpoints are confirmed, the editor may change only job type, salary range and remote preference and must preserve the existing `field` and `location` arrays byte-for-value. Experience and education dates are epoch milliseconds; current experience omits its end date, and both presentation and repository layers reject a start date later than the end date.
