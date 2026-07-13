# Tarmoqda Application Contract

## Purpose

Tarmoqda is a candidate-focused employment application for people in Uzbekistan. It helps a job seeker create a recruiter-ready profile, discover suitable jobs, apply safely, track progress, communicate with employers, and manage interviews from one mobile application.

The KMP application supports Android 24+ and iOS 14+. Uzbek is the default language; Russian and English are fully supported. The visual product is a professional, calm redesign. The Flutter application is a historical behavior and API reference, not a UI template or dependency.

## Primary journeys

1. A new user learns the value of Tarmoqda, enters a formatted Uzbek phone number, verifies an OTP, creates credentials, and can resume an interrupted registration.
2. The candidate completes profile basics, contact information, experience, education, skills, job preferences, and an avatar. Progress and missing sections remain visible.
3. The candidate searches or receives recommendations, applies filters, saves jobs, reviews a company, checks eligibility and submits screening answers.
4. A successful application opens its status. The candidate can inspect stage history, interviews and associated employer conversations.
5. Notifications and push messages deep-link only to allowlisted, authenticated destinations. Messaging never claims delivery before server acknowledgement.

## Features

- Authentication: onboarding, sign-in, phone registration, OTP resend/countdown, password recovery, session restoration and logout.
- Home: search entry, recommendations, profile completion, application changes, upcoming interviews and unread activity.
- Profile: completion score, preview, basics, contact, experience, education, skills, languages, interests, preferences and avatar upload.
- Jobs: debounced search, filters, sort, pagination, saved jobs, recommendations, detail, company profile and related jobs.
- Applications: eligibility, resume requirement, persisted screening drafts, duplicate prevention, list, detail, stage history and safe withdrawal.
- Interviews: upcoming/past/cancelled classification, explicit timezone, meeting, calendar, contact and directions actions when valid.
- Messaging: conversations, drafts, pending messages, retry/cancel, acknowledgement, read state, archive and connection status.
- Notifications: pagination, unread count, optimistic read/delete with rollback, bulk read, preferences, badges and safe deep links.
- Settings: language, theme, notification preferences, privacy, terms, support, diagnostics, app version, logout and account deletion.

## User-visible states

Every data screen supports initial loading, refreshing, content, empty, cached/stale, offline, pagination failure, permission denied, session expired, rate limited, maintenance and recoverable server failure. Mutations expose idle, pending, success and failure. Failures preserve input. Destructive actions require confirmation. Feedback is localized, deduplicated and accessible.

## Status terminology

- Applied: the employer received the application.
- Screening: the employer is reviewing or requesting screening information.
- Interview: an interview is scheduled or being arranged.
- Offer: the employer issued an offer requiring candidate action.
- Hired: the application completed successfully.
- Rejected: the employer ended the application; the UI remains respectful and actionable.
- Withdrawn: the candidate ended the application.
- Pending message: stored locally or submitted, but not acknowledged by the server.
- Sent message: acknowledged by the server; this does not imply it was read.
- Stale data: previously synchronized data shown while current data cannot be confirmed.

## Product invariants

- Never expose protected information before authentication succeeds.
- Never display raw backend messages, stack traces, secrets, phone numbers, OTPs, tokens or local file paths.
- Never claim an application, withdrawal, upload or message succeeded without server confirmation.
- Never lose form input because a request failed.
- Never let cached data from one account appear for another account.
- Never rely on color alone to communicate status.

## Excluded from the first release

Employer/recruiter workflows, desktop/web clients, audio/video calling, offline application submission, offline withdrawals, offline account deletion and unconfirmed backend push-preference endpoints are excluded.

