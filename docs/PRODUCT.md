# Product requirements

## Audience and outcome

The primary audience is a mobile job seeker in Uzbekistan, including users on compact or lower-memory devices and unreliable networks. Success means a candidate can register, build a credible profile, find a suitable job, apply once, and understand the resulting status without assistance.

## Journey rules

- Authentication preserves input, maps field errors, prevents double submit and rate-limits resend actions.
- Profile setup is resumable and explains how each section improves recruiter visibility and recommendations.
- Search retains query, filters and scroll position for the session. Pagination deduplicates by stable job ID.
- Eligibility and missing resume requirements appear before the application CTA. Screening drafts survive retry and navigation within the session.
- Application stage history explains what happened and what the candidate can do next.
- Interview actions appear only when their underlying link, address or contact is valid.
- Messages remain pending until acknowledged. Failed messages retain their draft and expose retry/cancel.
- Notification routes are allowlisted and fall back to Home or the relevant list when an entity is missing.

## Acceptance per feature

A feature is complete only when its online, cached, offline, empty, validation, unauthorized, retry and accessibility states exist; its API and storage contracts are tested; and parity/status documents are updated.

