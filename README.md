# 🗂️ Simple File Management System: Notes

A small notes app with full **create, read, update and delete**: a Vue 3 frontend talking to a Spring Boot REST API, backed by MySQL, deployed live.

**Live app:** https://simple-file-management-system-omega.vercel.app
**Live API:** https://simple-file-management-system-omega.vercel.app/api/notes

> The demo is public and has no login, so anyone can edit the notes. If every note is deleted, the sample notes come back the next time the backend starts.
> The backend sleeps after 5 idle minutes, so the first request after that can take a few seconds.

| Light | Dark (follows your system setting) |
|---|---|
| ![Notes app in light mode](docs/screenshots/notes-light.png) | ![Notes app in dark mode](docs/screenshots/notes-dark.png) |

---

## Contents

1. [Features](#features)
2. [Tech stack and why](#tech-stack-and-why)
3. [Architecture](#architecture)
4. [Run it locally](#run-it-locally)
5. [API reference](#api-reference)
6. [Testing](#testing)
7. [Deployment](#deployment)
8. [Development process: how AI was used](#development-process-how-ai-was-used)
9. [Decisions, limits and future ideas](#decisions-limits-and-future-ideas)

---

## Features

- **Create, edit and delete notes** (title + plain-text content). The editor shows a character counter and the server's validation messages, and saves with **Ctrl/⌘ + S**.
- **Delete with a styled confirm dialog**, from the card or from inside the editor. *Cancel* is focused first, so pressing Enter can't delete by accident.
- **Search** titles and content (case-insensitive, done on the server, sent 300 ms after you stop typing).
- **Sort** by last updated (default), date created, or title A–Z.
- **Feedback:** loading placeholders, empty and "no results" states, an error banner with *Try again*, and small pop-up messages for saved/deleted/errors.
- **Motion:** cards slide in and out and glide when re-sorted; dialogs fade and scale in. All of it switches off if the system's "reduce motion" setting is on.
- **Dark mode** that follows the system setting; **responsive** layout: 1 column on phones, 2 on tablets, 3–4 on desktop.
- **Sample notes** are inserted when the database is empty.

## Tech stack and why

| Layer | Choice | Why |
|---|---|---|
| Frontend | **Vue 3** + Vite, `<script setup>`, plain **JavaScript** | Vue was required; the brief asks for JavaScript and ES6+ / `async`–`await`. |
| Styling | Tailwind CSS 4 | A polished look with little code. No component library, which would look generic. |
| State | One `useNotes()` composable, no Pinia | One kind of data; keeps the JavaScript visible instead of hidden in a library. |
| Backend | **Spring Boot 4.2**, **Java 25 LTS** | The brief's preferred stack. Java 25 is the long-term-support release hosts support. |
| Data | Spring Data JPA → **MySQL** (H2 in tests only) | MySQL was the preferred database. |
| Tests | JUnit 5 + MockMvc, Vitest | |
| Hosting | Vercel (frontend + backend container), Railway (MySQL) | See [Deployment](#deployment). |

**A note on the brief:** it contradicts itself. The *Requirements* section suggests Express + SQLite, while the *Tech Stack* section prefers Spring Boot + MySQL "as it's our tech stack". I chose **Spring Boot + MySQL** to match the team's stack.

## Architecture

```mermaid
flowchart LR
    B["Browser<br/>Vue 3 app"] -->|"/ (static files)"| V["Vercel<br/>one domain"]
    B -->|"/api/notes (JSON)"| V
    V -->|"/api/* routed to"| S["Spring Boot container<br/>Controller → Service → Repository"]
    S -->|"JDBC over SSL"| M[("MySQL on Railway")]
```

- The page and the API share **one domain**, so production needs no CORS. The frontend calls relative `/api/...` URLs.
- **Backend layers:** `NoteController` (HTTP) → `NoteService` (rules: trim titles, allowed sort fields) → `NoteRepository` (Spring Data JPA). Request and response objects are separate records (`NoteRequest`, `NoteResponse`), so the database entity is never sent directly.
- **Errors:** one `GlobalExceptionHandler` returns every error in the same shape: `{ "status", "message", "fieldErrors" }`.
- **Frontend:** `api/notes.js` (fetch wrapper; every failure becomes one `ApiError`) → `composables/` (`useNotes`, `useConfirm`, `useToasts`, `useDeleteNote`) → components (`NoteCard`, `NoteEditorModal`, `ConfirmDialog`, `ToastStack`).

```
├── backend/     Spring Boot app (+ Dockerfile used by Vercel)
├── frontend/    Vue app
├── docs/
│   ├── SPEC.md      the agreed spec, written before any code
│   └── ai-log.md    a running log of how AI was used at each stage
└── vercel.json  deploys frontend + backend as one Vercel project
```

## Run it locally

You need **Java 25**, **Node 20.19+ or 22.12+** (built with Node 24) and **MySQL 8+**.

**1. Create the database and a local-only user** (once). The app's default local settings expect these:

```sql
CREATE DATABASE notes CHARACTER SET utf8mb4;
CREATE USER 'notes_app'@'localhost' IDENTIFIED BY 'notes_dev_pw';
GRANT ALL PRIVILEGES ON notes.* TO 'notes_app'@'localhost';
```

To use other credentials, set `DB_URL`, `DB_USERNAME` and `DB_PASSWORD` before starting the backend.

**2. Start the backend** (http://localhost:8080). Hibernate creates the table, and 5 sample notes are added:

```bash
cd backend && ./mvnw spring-boot:run
```

**3. Start the frontend** in a second terminal (http://localhost:5173):

```bash
cd frontend && npm install && npm run dev
```

The frontend calls `http://localhost:8080` in development. Change it with `VITE_API_URL` (see `frontend/.env.example`).

> **Docker:** a `docker compose` setup was planned as the bonus item but was **left out on purpose**, to keep the scope focused and avoid running Docker Desktop on the development machine. The backend's `Dockerfile` exists and is what Vercel builds, so the backend does run in a container in production.

## API reference

Base path `/api/notes`, JSON in and out.

| Method | Path | Success | Errors |
|---|---|---|---|
| `GET` | `/api/notes?q=milk&sort=updatedAt,desc` | `200` list | `400` unknown sort field |
| `GET` | `/api/notes/{id}` | `200` note | `404` |
| `POST` | `/api/notes` | `201` note + `Location` header | `400` validation |
| `PUT` | `/api/notes/{id}` | `200` note | `400`, `404` |
| `DELETE` | `/api/notes/{id}` | `204` | `404` |

- **Body** for POST and PUT: `{ "title": "Shopping", "content": "Milk, eggs" }`
- **Rules:** `title` is required and at most 120 characters after trimming; `content` is optional, at most 20,000 characters.
- **`q`** matches title or content, ignoring case. **`sort`** accepts `title`, `createdAt` or `updatedAt`, each with `,asc` or `,desc`; the default is newest edit first.
- **Note shape:** `{ "id": 1, "title": "…", "content": "…", "createdAt": "2026-12-12T09:43:03Z", "updatedAt": "…" }`

Example error:

```json
{ "status": 400, "message": "Validation failed", "fieldErrors": { "title": "Title is required" } }
```

Try it:

```bash
curl -X POST https://simple-file-management-system-omega.vercel.app/api/notes -H 'Content-Type: application/json' -d '{"title":"Hello","content":"From curl"}'
```

## Testing

**Backend:** 29 tests.

```bash
cd backend && ./mvnw test
```

- **20 controller tests** (`@WebMvcTest`): every endpoint's success, `400` and `404` cases, the error format, and CORS.
- **8 full-flow tests** (`@SpringBootTest` on in-memory H2): create → read → update → delete, search, sort, and the proxy-header case from production (see example 3 below).
- **1 startup test.**

**Frontend:** 34 tests.

```bash
cd frontend && npm test
```

- The API client, `useNotes` (including ignoring a slow, outdated search response), `timeAgo`, toasts, the confirm dialog, and the **delete-confirm flow**. That last test wires the real `useConfirm` and `useNotes` together and checks nothing is deleted until the user says yes.
- The logic lives in plain JavaScript composables, so these tests run without a browser.

**Manual checks done** (in a browser, locally and on the live site):

- [x] Create, edit, delete (with Cancel and with Delete, from the card and from the editor)
- [x] Search: one request per typing pause; "no results" state; clearing it
- [x] Sort: title A–Z places new and renamed notes correctly
- [x] Validation messages appear under the fields (empty title, too long)
- [x] Phone (1 column), tablet (2), desktop (4) layouts
- [x] Light and dark mode
- [x] Card and dialog animations
- [x] Backend offline: error banner with *Try again*
- [x] Unicode: emoji and Chinese text stored and shown correctly (checked on real MySQL)
- [ ] Reduced motion: only confirmed in the built CSS; the browser tool used couldn't emulate the setting

## Deployment

| Part | Where | How |
|---|---|---|
| Frontend + backend | **One Vercel project** | `vercel.json` defines two services: the Vite build, and Spring Boot built from `backend/Dockerfile` on Vercel's container runtime. `/api/*` goes to the backend. Every push to `main` redeploys. |
| Database | **Railway MySQL** | Reached through Railway's public TCP proxy with `sslMode=REQUIRED`. |

Backend environment variables on Vercel: `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` (stored as a secret) and `PORT=8080`.

Behind Vercel's proxy, the backend sets `server.forward-headers-strategy=framework`. Without it, Spring sees an internal address and blocks the browser's own requests as cross-site (see example 3 below).

## Development process: how AI was used

I built this with **Claude Code** (Claude Opus 5.5) as a pair programmer. The way of working:

1. **Requirements first.** Before any code, the AI interviewed me in rounds of numbered questions, each with a recommended answer. The result is the spec in [`docs/SPEC.md`](docs/SPEC.md).
2. **One stage at a time:** backend → frontend → first deploy → edit/delete/search/sort → polish → README. For each stage the AI proposed the design first, then wrote the code. I reviewed it before anything was committed.
3. **Verify against the real thing.** Every stage was tested with automated tests *and* by hand: `curl` against real MySQL, and clicking through the app in a browser.
4. **Keep a log.** [`docs/ai-log.md`](docs/ai-log.md) records each stage: the prompt, what the AI produced, and what I changed. Three examples:

### Example 1: Finding a contradiction in the brief before writing code

- **Prompt:** *"Understand the context and plan for the proposed solution. Grill me for requirements."* (with screenshots of the task brief)
- **AI output:** it pointed out that the brief **contradicts itself**: Express + SQLite in one section, Spring Boot + MySQL ("our tech stack") in another. It then asked three rounds of questions covering stack, scope, UI, API rules, deployment and testing. It also checked my machine instead of asking me (Java versions, MySQL, missing tools), and noticed my GitHub repo name ended in a stray hyphen.
- **What I changed:** chose Spring Boot + MySQL to match the team's stack, picked Java 25 LTS over 26 for hosting support, and renamed the repo.
- **Why:** if I had started coding straight away, I might have built the wrong stack and only found out at review time. Settling the open questions first gave every stage a clear target, and the spec became the checklist I reviewed each stage against.

### Example 2: The AI's reasoning was wrong, and testing caught it

- **Prompt:** *"Start Stage 1"* (build the backend from the spec)
- **AI output:** it stored note content as `MEDIUMTEXT`, explaining that 20,000 emoji at 4 bytes each would overflow MySQL's 65,535-byte `TEXT`.
- **What testing showed:** that reason was **wrong**. Java's `@Size` counts UTF-16 units, where an emoji counts as **2**, so 20,000 emoji are rejected anyway. Tested on real MySQL: 10,000 emoji → stored, 20,000 Chinese characters (60,000 bytes) → stored, 20,001 → rejected. `TEXT` would *just* fit.
- **What I changed:** kept `MEDIUMTEXT`, because `TEXT` fits only by a small margin and raising the limit later would break silently. Corrected the code comment to the real reason. Also noted that the limit counts the same way as JavaScript's `.length`, so the frontend counter agrees with the server.
- **Why:** the AI's explanation sounded completely reasonable, and I would have accepted it if I had only read the code. It was a test against the real database that showed it was wrong. Now I treat AI explanations as a hypothesis to check, not a fact, and I want the code comment to give the real reason, because that is what the next developer will rely on.

### Example 3: A bug that only appeared in production

- **Prompts:** *"Not yet, help me"* → *"Saved, redeploy"* (setting up the live database and redeploying)
- **AI output:** after the first deploy, the API worked from `curl` but **creating a note in the browser failed with 403**. Instead of guessing, it reproduced the failure with `curl -H "Origin: …"`, which got Spring's `Invalid CORS request`. The cause: behind Vercel's proxy, Spring saw an internal `http` address, so the browser's request from the app's own site looked cross-site. It wrote a **failing test first** that reproduced the 403, then fixed it with one setting, `server.forward-headers-strategy=framework`. A second test checks that requests from other sites are still blocked.
- **What I changed:** reviewed the fix and the tests, pushed, and confirmed on the live site that creating notes works while foreign origins still get 403.
- **Why:** my `curl` checks all passed because `curl` doesn't send an `Origin` header, but browsers do, so only real users would have hit the bug. Since then I check every deploy in a real browser, not just with `curl`. Writing the failing test first proved we had found the real cause, and it now stops the bug from coming back.

**Overall:** what worked was agreeing the spec first, building in small stages that I reviewed before each commit, and checking everything against the real system rather than trusting how confident the AI sounded. Next time I would test in a browser against a deployed copy earlier, since the one bug that reached production only showed up there, and I would ask the AI to say which of its claims it had actually tested.

## Decisions, limits and future ideas

**Decisions worth knowing**

- **Server-side search,** so it still works when there are more notes than fit on one page.
- **Native `<dialog>`** for the editor and the confirm dialog: the browser provides focus trapping, Esc to close and the backdrop.
- **Testable composables:** delete, confirm and toast logic sit outside the components, so plain Vitest tests cover them.
- **Plain JavaScript, no TypeScript,** as the brief asked.
- **Hibernate creates the table** (`ddl-auto=update`). That's fine for one table; a bigger project should use migrations (Flyway).

**Out of scope**

- Login and multiple users (the demo is public)
- Folders, tags, file uploads
- Markdown rendering (content is plain text)
- A dark-mode toggle (it follows the system setting)
- Docker Compose (see [Run it locally](#run-it-locally))

**Known limits**

- **Cold start:** the backend sleeps when idle, so the first request after a pause takes a few seconds.
- **Beta runtime:** Vercel's container runtime is still in beta. The fallback is to move the backend container to Railway next to the database.

**Future ideas**

- An AI **"✨ Suggest title"** button (planned as a stretch goal: backend-only API key, rate-limited)
- Login, so each person has their own notes
- Pagination for large lists
- Flyway migrations
- Docker Compose for one-command local setup
- End-to-end browser tests (e.g. Playwright)
