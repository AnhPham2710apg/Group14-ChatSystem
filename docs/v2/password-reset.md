# A06 — Pending SMTP password reset (#98)

`AUTH.RESET_PASSWORD {username,email}` is public and returns `{accepted:true}` without disclosing whether the account/email pair matches or whether mail delivery succeeded. Extra fields and invalid types are rejected. Admission is bounded per IP by the existing auth limiter and per normalized account name by a 60-second cooldown, including nonexistent names. The cooldown is process-local and not a distributed limiter.

The service generates 24 random bytes encoded as a 32-character password and stores only BCrypt cost-12 material. Migration `004_password_reset_pending.sql` is additive, requires canonical migration 001, uses the shared advisory lock/ledger, rejects a conflicting version-4 allocation and can be rerun. Migrations 002/003 remain owned by chat/crypto; this feature does not replace or renumber them.

The reset transaction reserves an undelivered pending hash with its request UUID, current auth version and ten-minute deadline. It commits and closes its connection before SMTP. Successful SMTP submission enables only that request UUID; late delivery of an older request cannot enable a replacement. An ambiguous send failure leaves the pending password disabled. SMTP acceptance is not a claim of mailbox receipt. If the post-send DB update fails, the old password still works; an email password may consequently be unusable and the user can request another later.

Normal login keeps the current password valid until a delivered, unexpired pending password is used. Pending verification runs outside the account lock; the login transaction then rechecks username, hash, account state, version, request UUID and expiry under the account update lock. Activation changes the active hash, consumes pending via the trigger and commits the audit. The handler revokes only older session versions before binding the new proof. Password, role, state, deletion, username or email changes invalidate pending material.

Production wiring enables pending login in `ServerMain`. The original two-argument `AccountHandlers.install` and default `AuthenticationService` constructor retain account-only behavior for existing integration consumers; consumers enabling reset must use the reset-enabled installation and apply migration 004.

SMTP credentials are external: `CHAT_SMTP_HOST`, `CHAT_SMTP_PORT`, `CHAT_SMTP_USER`, `CHAT_SMTP_PASSWORD` override existing config properties. Submission requires STARTTLS and hostname validation, with bounded connection/read/write waits. Never put real credentials in tracked config or test evidence.

Local checks use an injected mailer to verify activation, expiry, failure, race and session behavior. Live acceptance still requires a chosen test inbox, actual receipt, successful login with the received password and a controlled SMTP failure. None of those live results is inferred from local checks.
