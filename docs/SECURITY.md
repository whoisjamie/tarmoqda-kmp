# Security and privacy

Access/refresh tokens and device cookies live only in Android Keystore-backed or iOS Keychain storage. Passwords and OTPs are never persisted. Room and DataStore contain no raw tokens.

The stable backend user ID is persisted beside the encrypted/Keychain session solely as the account-isolation key for user-scoped caches. If a verified token response omits that ID, the client creates and persists a random opaque local account scope instead; it contains no phone, username or token material. Token rotation preserves the scope. Logout and unrecoverable refresh clear secure session values and all user-scoped Room rows before the signed-out/expired state is exposed. Cache cleanup failure must never make another account's keyed rows observable.

Logs redact authorization, cookies, OTPs, passwords, phone numbers, message bodies, upload paths and response payloads that may contain personal information. Release logs are suppressed. Diagnostics contain only non-sensitive app/build, platform, connectivity category and request-ID metadata.

Deep links are allowlisted, authenticated and authorized before loading protected data. Uploads validate existence, MIME signature, extension and size before transmission. External links accept safe schemes and validated hosts where applicable. User databases and secrets are excluded from insecure backup paths. No secret-bearing Gradle property is committed.

Android disables cleartext transport, cloud backup and device-transfer extraction for application files, databases and preferences. The iOS Room database resides in Application Support with backup exclusion; it is never placed in Documents. Logout clears local secure credentials before best-effort remote token invalidation so network failure cannot prolong local access.

Only `tarmoqda://` and HTTPS links on `tarmoqda.uz`/`www.tarmoqda.uz` are eligible for in-app resolution. The first allowlisted destinations are Home, job detail and conversation detail. IDs accept only letters, numbers, `_` and `-` with a 128-character limit. Protected links are deferred until authentication; unknown hosts, routes, query payloads and unsafe identifiers are rejected without navigation.
