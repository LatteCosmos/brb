# brb ☕

<<<<<<< HEAD
A small, playful live status page. If u opens a link and sees my avatar showing what I'm up to (coding, LeetCode, studying, driving…) and, most importantly, **when I'll be back to reply**.
=======
A small, playful live status page. U opens a link and sees my avatar showing what I'm up to (coding, LeetCode, studying, driving…) and, most importantly, **when I'll be back to reply**.
>>>>>>> 00c0ac2 (Added a new feature called Wish List)

- **Manual by design.** I choose what to share and for how long. The one exception is driving, which is set automatically by an iPhone Focus automation, because I shouldn't touch my phone at the wheel.
- **Privacy levels.** For each status I choose `DETAILED` ("Doing LeetCode 🧩"), `VAGUE` ("In focus mode 🎧") or `TIME_ONLY` ("Busy for a bit ⏳"). Filtering happens **on the server**, so hidden details never reach the browser.
- **Pokes without interruptions.** U can send a "thinking of you" poke. It is stored and shown on my next break.
- **Live.** The viewer page updates instantly over Server-Sent Events.
- **Someday list.** Places and ideas we both want to try but haven't scheduled yet. Either of us can add one, the other taps "Me too", and "Plan it" turns it into a date plan.
- **Date plans.** Either of us can add a date. We both get an email with an `.ics` attachment, plus reminders the day before and 2 hours before. Plans can be added one by one (Apple / Google Calendar) or through a subscribable calendar feed that stays in sync.

## Tech

Java 21 · Spring Boot 3 (Web MVC, Data JPA, Validation, Mail) · Flyway · PostgreSQL (H2 locally) · SSE · vanilla HTML/CSS/JS (installable as a PWA)

```
iPhone Shortcuts ─┐
My control page  ─┼─► REST API (/api/owner/**, bearer token)
                  │        │
                  │   StatusService ──► StatusResolver (pure Java, unit-tested)
                  │        │
                  │   H2 / Flyway
                  │        │ after-commit event
                  │   LiveUpdates (SSE) ──► His page (/api/view/**, link key)
```

## Design decisions

| Decision | Why |
|---|---|
| `StatusResolver` has no Spring or JPA dependencies | The core rule (driving > manual > just finished > idle) is unit-tested in milliseconds |
| Changes are pushed from a `@TransactionalEventListener(AFTER_COMMIT)` | Viewers never see a status that was later rolled back |
| A 5 s scheduled tick, in addition to change events | Some changes come only from time passing, e.g. a 45-minute session ending |
| SSE instead of WebSockets | Updates only flow one way (server → viewer); SSE is plain HTTP and the browser reconnects automatically |
| `Clock` is injected | Time-based logic stays testable |
| Constant-time token comparison | Avoids timing side channels |
| Flyway owns the schema (`ddl-auto: none`) | Schema changes are versioned and reviewable |
| iCalendar written by hand (`IcsWriter`) | The format is small; writing it myself covers escaping and 75-byte line folding, with tests |
| Reminder timing in a pure `ReminderPolicy` | Edge cases (plan made 1 hour before, server asleep) are tested with fixed clocks |
| `@Async` mailer: Brevo HTTPS API → SMTP → log | Works on hosts that block SMTP ports; slow mail never blocks a request; runs locally with no credentials |
| One `DatesController` mapped to `/api/{side:owner|view}` | Same endpoints for both pages; the path decides who made the change |

## API

Owner (header `Authorization: Bearer <OWNER_TOKEN>`):

| Method | Path | Body |
|---|---|---|
| GET | `/api/owner/status` | – |
| POST | `/api/owner/status` | `{"activity":"LEETCODE","minutes":45,"privacy":"VAGUE","note":"optional"}` |
| POST | `/api/owner/status/extend` | `{"minutes":15}` |
| POST | `/api/owner/status/end` | – |
| POST | `/api/owner/driving/start` · `/driving/stop` | – |
| GET | `/api/owner/pokes` · POST `/api/owner/pokes/read` | – |
| GET | `/api/owner/activities` · `/api/owner/viewer-key` | – |

Viewer (query `?k=<VIEWER_KEY>`):

| Method | Path |
|---|---|
| GET | `/api/view/status` · `/api/view/profile` |
| GET | `/api/view/stream` (SSE, event name `status`) |
| POST | `/api/view/poke` `{"message":"optional"}` |

Date plans (both prefixes: `/api/owner/...` acts as me, `/api/view/...` acts as him):

| Method | Path | Body |
|---|---|---|
| GET / POST | `/dates` | `{"title":"Dinner","startAt":"2026-12-13T07:30:00Z","durationMinutes":180,"location":"…","note":"…"}` |
| DELETE | `/dates/{id}` | – |
| GET | `/dates/{id}/ics` · `/calendar.ics` (subscribable feed) | – |
| GET / PUT | `/contacts` | `{"me":"…","him":"…"}` |

Someday list (same two prefixes): `GET/POST /wishes` (`{"title":"Zoo","emoji":"🦒"}`), `POST /wishes/{id}/like`, `POST /wishes/{id}/done`, `DELETE /wishes/{id}`

Activities: `CODING, LEETCODE, STUDY, WORK, EATING, SLEEP`

## Run locally

```bash
export OWNER_TOKEN=change-me-to-something-long
export VIEWER_KEY=another-long-random-string
export DISPLAY_NAME=Latte PARTNER_NAME=Sam
# optional email (otherwise emails are printed to the log):
# export BREVO_API_KEY=... MAIL_FROM=sender@your-domain
mvn spring-boot:run
```

- Control page: http://localhost:8080/me.html
- Viewer page: http://localhost:8080/?k=$VIEWER_KEY

```bash
mvn test
```

## Deployment

Runs as a Docker container (see `Dockerfile`) with PostgreSQL. `GET /health` is a database-free endpoint for health checks and keep-alive pings. All configuration comes from environment variables:

| Variable | Purpose |
|---|---|
| `OWNER_TOKEN`, `VIEWER_KEY` | Secrets for the two sides |
| `DB_URL`, `DB_USER`, `DB_PASSWORD` | PostgreSQL connection (JDBC URL) |
| `BREVO_API_KEY`, `MAIL_FROM` | Email via Brevo's HTTPS API |
| `DISPLAY_NAME`, `PARTNER_NAME` | Nicknames shown on pages and in emails |
| `PUBLIC_URL` | Site address used in email links |

## Roadmap

- [ ] Replace interceptors with Spring Security
- [ ] Web Push for "time's up" reminders
- [ ] Show "On a date 💕" automatically while a date plan is happening
- [ ] Edit an existing date plan
- [ ] GitHub Actions CI
