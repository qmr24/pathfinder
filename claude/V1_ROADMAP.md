# PathFinder V1 roadmap (1 January 2027)

> **Out of date in places (2 January 2027):** class attendance has been removed, audience targeting is done and
> migrations now run to V11. See `README.md` and `docs/` for the current state.


Work is on `claude/v1-features`, which contains all of draft pull request #6 (`claude/v1-completion`).
Nothing is merged or deployed.

**Release verdict: not ready for production.** The automated tests pass, but the items below are open.

## Completed
- Registration, admin approval, activation and resend, sign-in, sign-out, sign-in limits
- Password reset by email: 30-minute single-use links, stored only as hashes, rate limited, the same
  reply for unknown addresses, earlier sessions ended
- Show/hide password on sign-in, activation and reset
- Students: list, search, edit, suspend and reactivate; subject enrolments
- Subjects, monthly assessments, marks and publication
- Examinations and results (draft, publish, unpublish)
- Exam seat booking: capacity, optional booking window, cancellation, attendance at the exam
- Class attendance per subject and date (migration V9)
- Announcements and externally hosted study materials
- Loading, error and retry states, phone and tablet layouts

## Verification
CI runs the frontend type check and build, backend tests on a throwaway PostgreSQL, and browser tests
against the full stack with a stand-in email server. Not covered: real email delivery, Supabase,
HTTPS hosting, browsers other than Chromium, physical devices, load.

## Before running against an existing database
- `V9__class_attendance.sql` runs on the next backend start. Back up, and try staging first.
- The application must connect as the same role that runs the migrations.

## Outstanding
- [ ] Staging walk-through of password reset, exam booking and attendance
- [ ] Database security review and remediation (separate controlled task, required before go-live)
- [ ] Compare `flyway_schema_history` checksums on the hosted database with the repository
- [ ] Review existing administrator accounts
- [ ] Choose hosting, set environment variables and HTTPS (see `docs/DEPLOYMENT.md`)
- [ ] Verify an email sending domain
- [ ] Backups and a restore rehearsal; uptime and error monitoring
- [ ] Confirm the attendance rules: visible as soon as saved, late counts as attended, excused is not counted
- [ ] Confirm that any active student may book any published examination
- [ ] Combine the branches in one pull request, review and merge

## Known limitations
One backend instance only; no pagination; students cannot edit their profile; study materials are
links, not uploads; no separate teacher role; fonts from Google.
