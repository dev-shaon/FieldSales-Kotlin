# Field Sales App (Native Android, Kotlin)

Offline-first app for FMCG sales reps: GPS + photo check-in, order taking, auto sync, manager dashboard.

## Demo
- APK: https://drive.google.com/file/d/1N6OuxhlqwNzLy4KuUVin4fiYKWHTTCub/view?usp=drive_link
- Video: https://drive.google.com/file/d/1C4P8EE21OdbMbBqM8a6G9vSHWRIIKmzq/view?usp=drive_link

## Setup
1. Create a Supabase project, run `supabase/schema.sql`, create bucket `visit-photos` (private).
2. Add to `local.properties`:
   SUPABASE_URL=...
   SUPABASE_KEY=<publishable key>
3. Open in Android Studio, run on a device (minSdk 26).
4. Manager page: open `manager/index.html`, log in as a manager user.

## Architecture
Compose UI -> ViewModel -> Room (single source of truth) -> sync -> Supabase (Postgres + Storage)

## Decisions
- Far check-in: not blocked, flagged (>100 m or mock GPS); manager sees it in red. GPS can be wrong; blocking would stop work.
- Price changed offline: server price wins (trigger), rep's seen price kept in client_price, order flagged has_price_change.
- Duplicate sync: client-generated UUIDs + upsert, so retries are safe.
- Time: captured_at (phone) and synced_at (server) both stored.
- Photos compressed (1024px, 70% JPEG) and stored locally; uploaded before the visit row.
- Process death during camera handled (rememberSaveable, files on disk).
- minSdk 26 because supabase-kt requires it.

## Known limitations / with more time
- Manager photo viewing (signed URLs), realtime updates, pagination
- Offline session refresh handling, unit tests
- Better conflict UI for the rep, photo watermark
