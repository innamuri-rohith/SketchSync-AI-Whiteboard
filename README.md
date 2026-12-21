# WhiteBoard

A private, real-time collaborative whiteboard built with **Spring Boot 3**, **MySQL 8**, **Thymeleaf**, **Bootstrap 5 (served locally)**, and **plain JavaScript ES modules** — zero Node.js, zero bundlers, zero CDNs, and zero external font or icon services.

Users can register, create private boards, invite collaborators by username or one-time link, sketch together with live presence cursors, annotate uploaded images, chat, save and restore checkpoints, switch between light and dark themes, and export high-resolution PNGs.

---

## Features

- **Infinite canvas workspace**
  - Soft dot-grid background with crisp high-DPI (`devicePixelRatio`) rendering
  - Pan (`Space` + drag, middle mouse, or Hand tool `H`) and zoom (`Ctrl` + wheel, pinch-to-zoom, toolbar buttons, `10%–400%`, Fit to screen)
  - Smooth freehand strokes (quadratic Bezier smoothing, round caps & joins, end-hook trimming, pressure sensitivity when supported)
  - Optional deterministic **hand-drawn** shape jitter style (off by default)
- **Drawing & annotation tools**
  - Select (`V`) with drag-marquee multi-select, move & 8-point resize handles, selection mini-toolbar (colour, duplicate, lock/unlock, delete), right-click context menu, and arrow-key nudging
  - Pen (`P`), Highlighter, Eraser (`E`), Shapes flyout (**Rectangle `R`**, **Circle / Ellipse**, **Line**, **Arrow**), Text (`T`), and Sticky notes (`N`)
  - **Image import & annotation**: click the Image button (`I`), **drag & drop** a PNG/JPG/WebP/GIF onto the board, or **paste (`Ctrl+V`)** from clipboard. Images are automatically resized and encoded as PNG to match server limits (`≤ 1024px`).
- **Modern theme & responsive UI**
  - Light and dark modes (`data-theme` + `data-bs-theme`), persisted in `localStorage`, defaulting to system preference
  - **Auto ink** default swatch (resolves to near-black in light mode and near-white in dark mode while stored strokes keep their own hex colour)
  - Frosted glassmorphic floating chrome, subtle 150ms animations respecting `prefers-reduced-motion`
  - Accessible focus rings, modal focus trapping, ARIA labels, live regions, and responsive mobile layout below `768px` (bottom scrolling tool palette, properties sheet, chat bottom sheet, `44×44px` touch targets)
- **Real-time collaboration & access control**
  - Server-Sent Events (SSE) live stream for board state, role updates, and cursor presence
  - Stacked participant avatars (max 4 + `+N`), colour-blind-friendly 8-colour cursor palette, cursor name tags when 3+ participants are online
  - Connection banner & top-bar status pill synced to actual room state (`Saved`, `Saving…`, `Unsaved`, `Offline`)
  - Board **Chat**, **People**, and **History (checkpoints)** right dock (pushes canvas at `≥ 1280px`, overlays below that)
  - Owner-managed **Share** dialog: invite by username, generate/copy/cancel 24-hour one-time links, change member roles (`Editor`, `Viewer`, `Remove`)
  - **Viewers** see no drawing palette — only a `View only` pill — and can still view, chat, and export PNG
- **AI whiteboard explainer**
  - Explain selected objects or the whole board in a temporary side panel
  - Generate a topic-specific explanation, preview it, and add it to the shared board as a sticky note
  - Sends a bounded JPEG snapshot and board context to a vision-capable OpenRouter model so handwriting, sketches, and diagrams can be interpreted
  - Uses OpenRouter from the backend; the API key is never sent to the browser
  - Board snapshots and questions are sent to OpenRouter only when a member requests an explanation; snapshots and responses are not saved
- **Persistence & conflict safety**
  - MySQL 8 stores users, boards, memberships, one-time invite digests, chat messages, idempotency receipts, and checkpoints (latest 12 per board retained)
  - Optimistic revision checks (`HTTP 409` on stale full save) and idempotent `requestId` retries preserve local drafts safely

---

## Tech Stack

| Layer | Technology |
|---|---|
| Backend | Java 17/21, Spring Boot 3.5, Spring MVC, Spring Data JPA, Hibernate, Spring Security, Maven |
| Database | MySQL 8.0 / 8.4 |
| Realtime | Server-Sent Events (SSE) via Spring `SseEmitter` + in-memory presence |
| Frontend | HTML5, CSS3 (design tokens), plain JavaScript ES modules, Thymeleaf, local Bootstrap 5 |
| Icons & Fonts | Original inline SVG icons, system font stacks only |

---

## Architecture

```text
Browser (HTML5 Canvas + ES modules + EventSource SSE)
   │  CSRF-protected HTTP / JSON + SSE
   ▼
Spring Boot 3 (MVC + Security + LiveRooms SSE publisher)
   │  JPA / Hibernate (optimistic revisions + pessimistic board locks)
   ▼
MySQL 8 (accounts, boards, members, links, chat, checkpoints, receipts)
```

---

## Project Structure

```text
.
├── backend/
│   ├── pom.xml                               # Maven build (copies ../frontend resources into JAR)
│   └── src/
│       ├── main/java/in/whiteboard/          # Controllers, entities, repositories, security, services
│       ├── main/resources/                   # application.properties & schema.sql
│       └── test/                             # Security, drawing, collaboration, persistence tests
├── frontend/
│   └── src/main/resources/
│       ├── static/
│       │   ├── css/                          # tokens.css, layout.css, components.css, pages.css, board.css
│       │   ├── js/                           # theme.js, ui.js, dashboard.js, render.js, collaboration.js, canvas.js
│       │   └── vendor/                       # Local Bootstrap 5 + license
│       └── templates/                        # Thymeleaf pages, fragments/icons.html, error/403 & 404
├── compose.yaml                              # Docker Compose: MySQL 8.4 + WhiteBoard app
├── compose.host.yaml                         # Optional MySQL port override for running Maven on host
├── SETUP.md                                  # Detailed Windows MySQL & JDK setup
├── REPORT.md                                 # Architecture, entities, routes & viva questions
└── AUDIT.md                                  # Dependency and stack audit
```

---

## Quick Start (Windows / PowerShell)

### Prerequisites
- **JDK 17 or 21** and **Maven**
- **Docker Desktop** (Linux containers) *or* a local **MySQL 8** server

### Option 1 — Run everything with Docker Compose

1. Build the executable JAR (bundles `frontend/` into `backend/target/whiteboard.jar`):
   ```powershell
   mvn -f .\backend\pom.xml clean package -DskipTests
   ```
2. Start MySQL 8.4 and the WhiteBoard app (make sure Docker Desktop shows **Engine running**):
   ```powershell
   $env:WHITEBOARD_DB_PASSWORD = 'YourLocalPassword123!'
   $env:OPENROUTER_API_KEY = 'your-rotated-key'
   $env:OPENROUTER_MODEL = 'nvidia/nemotron-3-ultra-550b-a55b'
   $env:OPENROUTER_VISION_MODEL = 'google/gemini-3.5-flash-lite'
   docker compose -f compose.yaml up -d
   ```
3. Open **http://127.0.0.1:8080/register**, create an account, sign in, and create a board.

Stop containers later while keeping data volumes:
```powershell
docker compose -f compose.yaml stop
```

### Option 2 — Run the JAR locally with MySQL

Follow [SETUP.md](SETUP.md) to start MySQL (either Docker Compose with `compose.host.yaml` on ports `3307`/`3308` or local MySQL on port `3306`) and configure `DB_URL`, `DB_USER`, `DB_PASSWORD`, and `TEST_DB_*`, then run:

```powershell
mvn -f .\backend\pom.xml clean verify
java -jar .\backend\target\whiteboard.jar
```

To enable AI explanations, set `OPENROUTER_API_KEY` in the same PowerShell session before starting the app. Text-only requests use `OPENROUTER_MODEL` (default `nvidia/nemotron-3-ultra-550b-a55b`); visual board requests use `OPENROUTER_VISION_MODEL` (default `google/gemini-3.5-flash-lite`). A rendered board or selection snapshot is sent to OpenRouter only when the explainer is used. Never commit or share the API key. Rotate keys that have been exposed. Without a configured key, the rest of the app runs normally and the explainer reports that it is unavailable.

### Option 3 — Deploy to Railway

The repository-root `Dockerfile` builds the Spring Boot application and bundles the frontend. Railway can build it directly from the connected GitHub repository; Vercel cannot run this Java application unchanged.

1. Push the project to GitHub, create a Railway project, and add a MySQL service.
2. Add a service from the GitHub repository. Leave the service source/build root at the repository root so Railway finds `Dockerfile`.
3. In the application service variables, add these values (use the actual MySQL service name if it is not `MySQL`):

   | Variable | Value |
   |---|---|
   | `PORT` | `8080` |
   | `BIND_ADDRESS` | `0.0.0.0` |
   | `DB_URL` | `jdbc:mysql://${{MySQL.MYSQLHOST}}:${{MySQL.MYSQLPORT}}/${{MySQL.MYSQLDATABASE}}?connectionTimeZone=UTC` |
   | `DB_USER` | `${{MySQL.MYSQLUSER}}` |
   | `DB_PASSWORD` | `${{MySQL.MYSQLPASSWORD}}` |
   | `SECURE_COOKIE` | `true` |
   | `FORWARD_HEADERS` | `framework` |
   | `OPENROUTER_API_KEY` | Add a newly rotated key as a Railway secret; do not commit it |
   | `OPENROUTER_MODEL` | `nvidia/nemotron-3-ultra-550b-a55b` |
   | `OPENROUTER_VISION_MODEL` | `google/gemini-3.5-flash-lite` |

4. Deploy the application service, generate its public domain, and set the service's public HTTP target port to `8080` if prompted.
5. Open `https://<your-Railway-domain>/register`, create an account, and test board persistence and collaboration.

Keep the MySQL service private to the Railway project. Back up the database before production use. Configure the environment variables as Railway service variables, not in a committed `.env` file.

---

## Keyboard Shortcuts

| Action | Shortcut |
|---|---|
| Select tool | `V` |
| Hand / Pan tool | `H` or hold `Space` |
| Pen tool | `P` |
| Eraser tool | `E` |
| Rectangle | `R` |
| Text tool | `T` |
| Sticky note | `N` |
| Add image to annotate | `I` or `Ctrl+V` |
| Undo / Redo | `Ctrl+Z` / `Ctrl+Y` (`Ctrl+Shift+Z`) |
| Save board | `Ctrl+S` |
| Duplicate selected | `Ctrl+D` |
| Delete selected | `Delete` / `Backspace` |
| Nudge selected | Arrow keys (`Shift` for `10px`) |
| Zoom in / out / reset | `+` / `-` / `Ctrl+0` |
| Shortcuts dialog | `?` |

---

## Testing & Verification Checklist

- **Two-account collaboration:** Open a board in two separate browser profiles; invite by username or create a 24-hour one-time link; confirm live strokes, chat unread badge, and cursor presence (name tags appear with 3+ participants online).
- **Image annotation:** Click `I`, drag & drop an image, or paste a screenshot (`Ctrl+V`); lock it and annotate with Pen, Highlighter, Arrow, Text, and Sticky notes.
- **Role enforcement:** Verify viewers see `View only`, cannot draw/restore/manage access, and can still chat and export PNG.
- **Checkpoints & recovery:** Save a checkpoint, edit and save, then restore the checkpoint (latest 12 retained per board).
- **Theme & responsiveness:** Toggle light ↔ dark mode across auth, dashboard, and board pages; verify mobile layout below `768px`.
- **Persistence:** Restart the server/container and confirm boards, drawings, images, chat, and checkpoints remain.

---

## Troubleshooting

| Issue | Fix |
|---|---|
| `failed to connect to the docker API ... dockerDesktopLinuxEngine` | Open **Docker Desktop**, wait until **Engine running** is green, and re-run `docker compose`. |
| `required variable WHITEBOARD_DB_PASSWORD is missing` | Set `$env:WHITEBOARD_DB_PASSWORD = 'YourPassword'` (or add it to a local `.env` file). |
| `HTTP 403` / Save denied | Check your board membership and session; if expired, export PNG, sign back in, and reopen the board. |
| `HTTP 409` / Board conflict | Another save updated the revision; export PNG to keep your local draft before reloading. |
| Old UI or JS still showing | Rebuild `whiteboard.jar`, recreate/restart the container or JAR, and hard-refresh (`Ctrl+Shift+R`). |

---

## Documentation

- [SETUP.md](SETUP.md) — Windows JDK, Maven, and MySQL 8 setup
- [REPORT.md](REPORT.md) — Architecture, entities, routes, and viva questions
- [AUDIT.md](AUDIT.md) — Dependency and stack compliance audit

> Live presence is held in memory for a single Spring Boot application instance; persistent data lives in MySQL. Board titles are currently read-only inside the board view because no backend rename endpoint is exposed.
