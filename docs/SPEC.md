# Simple File Management System: Spec

Pre-task for an **AI internship** interview. A notes app that shows full CRUD with a Vue 3 frontend and a Spring Boot REST API, deployed live, with a README that documents how AI was used.

Status: **agreed in requirements review, 2026-12-12; built in stages 1–5 and 7 (Docker, stage 6, skipped). Updated as decisions changed.**

---

## 1. Scope

**In scope**
- Create a note (title + content)
- List all notes as a card grid
- Update a note
- Delete a note, with a styled confirm dialog
- Search (title or content, case-insensitive, server-side)
- Sort: last updated (default, newest first), date created, or title A–Z *(menu added at Stage 4; the API already allowed these)*
- Sample notes loaded when the database is empty
- Loading, empty and error states; responsive layout; dark mode that follows the system setting

**Out of scope** (listed in the README)
- Login and multiple users (the live demo is public)
- Folders, tags, file uploads
- Markdown rendering (content is plain text)
- Dark-mode toggle (it follows the system setting only)

**Stretch goal (only after everything else is shipped)**
- "✨ Suggest title" AI feature (see §8)

## 2. Tech stack

| Layer | Choice | Why |
|---|---|---|
| Frontend | Vue 3 + Vite, `<script setup>`, **plain JavaScript** | Vue required; brief says JS is a must and wants ES6+ / async-await |
| Styling | Tailwind CSS | Polished look with little code; no Vuetify (generic) or GSAP (overkill) |
| State | One `useNotes()` composable, no Pinia | Single resource; shows JS fundamentals directly |
| Backend | Spring Boot (latest stable), **Java 25 LTS** | It's the company's stack ("preferred, as it's our tech stack") |
| Persistence | Spring Data JPA | Standard Spring approach |
| Database | MySQL (local dev and production); H2 only in tests | MySQL is the brief's preferred DB |
| Build | Maven wrapper (`./mvnw`), npm | No global Maven needed |
| Containers | ~~Docker + docker-compose~~ **skipped** (Stage 6, 2026-12-12) | Bonus item, left out by choice to keep the scope focused and avoid running Docker Desktop locally. `backend/Dockerfile` remains (Vercel builds it). |

Note for README: the brief contradicts itself (Requirements prefer Express/SQLite; Tech Stack prefers Spring Boot/MySQL). We chose Spring Boot + MySQL to match their stack.

## 3. Repository layout

```
/
├── backend/            Spring Boot app (Dockerfile inside, used by Vercel)
├── frontend/           Vue app
├── docs/
│   ├── SPEC.md         this file
│   └── ai-log.md       running log of AI use; README picks 2–3 entries
├── vercel.json         deploys frontend + backend as one Vercel project
└── README.md
```

Remote: `https://github.com/EricLiew0822/Simple-File-Management-System` (public). Small, meaningful commits, e.g. `feat(api): add note CRUD endpoints`. Commit and push only after review.

## 4. Data model

`Note`

| Field | Type | Rules |
|---|---|---|
| `id` | Long | auto-generated |
| `title` | String | required; trimmed; 1–120 chars |
| `content` | String (TEXT) | optional; max 20,000 chars |
| `createdAt` | Instant | set on create |
| `updatedAt` | Instant | set on create and update |

## 5. REST API

Base path `/api/notes`. JSON in and out.

| Method | Path | Success | Errors |
|---|---|---|---|
| GET | `/api/notes?q=&sort=updatedAt,desc` | 200 list | — |
| GET | `/api/notes/{id}` | 200 note | 404 |
| POST | `/api/notes` | 201 note + `Location` header | 400 |
| PUT | `/api/notes/{id}` | 200 note | 400, 404 |
| DELETE | `/api/notes/{id}` | 204 | 404 |

- Request body for POST and PUT: `{ "title": "...", "content": "..." }`
- One `@RestControllerAdvice` returns every error in this shape: `{ "status": 400, "message": "...", "fieldErrors": { "title": "..." } }`
- Code structure: Controller → Service → Repository; request and response DTOs, so the entity is never sent directly
- CORS: allowed origins come from config (`APP_CORS_ORIGINS`, default the local Vite dev server). Production doesn't need it: frontend and API share one Vercel domain.

## 6. Frontend behaviour

- **Single page, no router.** Header (app name, search box, "New note" button) and a card grid below.
- **Card:** title, first 3 lines of content, "Edited 2h ago". Lifts slightly on hover. Click opens the editor.
- **Editor modal:** used for both create and edit. Title and content fields, character counter, saves on button click or Ctrl/Cmd+S, Esc closes it. Shows validation errors returned by the API.
- **Delete:** a delete button in the editor or on the card opens a styled confirm dialog. Never `window.confirm`.
- **Search:** debounced, calls `GET ?q=`.
- **Feedback:** loading placeholders, an empty-state message, small pop-up messages for success and errors.
- **Motion:** cards slide in and out with Vue `<TransitionGroup>`; the editor fades and scales in.
- **Look:** calm and light. Off-white background, dark text, one indigo or violet accent, soft shadows, a subtle gradient only in the header. Dark mode follows the system setting via Tailwind `dark:`.
- **Responsive:** mobile-first; 1 column on phones, 2 on tablets, 3–4 on desktop.
- **API address:** taken from `VITE_API_URL` (default `http://localhost:8080` in dev; empty in production, meaning same-domain `/api`).

## 7. Sample notes

About 5 notes, inserted at startup **only if the table is empty**:
"👋 Welcome", "How this app was built", "Tech stack & why", "Try searching me 🔍", "Delete me to test the confirm dialog".

## 8. Stretch: AI feature

- `POST /api/notes/{id}/suggest-title`, called from the backend only; the API key lives in a server environment variable.
- Rate-limited. The button is hidden when no key is configured.
- Only attempted after milestones 1–7 are done.

## 9. Testing

- **Backend:** `@WebMvcTest` for each endpoint (success / 400 / 404); one `@SpringBootTest` running the full create → read → update → delete flow on H2.
- **Frontend:** Vitest for `useNotes()` and the delete-confirm flow.
- **Manual checklist in the README:** mobile, tablet and desktop layouts; animations; dark mode; the live site end to end.
- Not doing: end-to-end browser tests, Testcontainers.

## 10. Deployment

*Changed 2026-12-12 at Stage 3 (was: backend + MySQL on Railway, frontend on Vercel).*

| Part | Host | Notes |
|---|---|---|
| Frontend + backend | **One Vercel project** | `vercel.json` "services": the Vite build serves the site; Spring Boot runs from `backend/Dockerfile` on Vercel's container runtime (beta since June 2026). `/api/*` is routed to the backend on the **same domain**, so no CORS is needed in production and the production build calls relative `/api/...` (`frontend/.env.production`). Env: `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `PORT=8080` |
| MySQL | **Railway** (MySQL only) | Real MySQL, reached from Vercel through Railway's public TCP proxy, `sslMode=REQUIRED`. Trial credits, then about US$5/month (accepted) |
| Local | `./mvnw spring-boot:run` + `npm run dev` | Local MySQL. *(Docker Compose was planned here and skipped at Stage 6.)* |

**Live:** https://simple-file-management-system-omega.vercel.app (Vercel redeploys on every push to `main`).
The app runs behind Vercel's proxy, so the backend sets `server.forward-headers-strategy=framework`: without it Spring sees an internal http address, treats the browser's same-site writes as cross-site, and CORS answers 403.

Trade-offs accepted: the container runtime is in beta, and the backend scales to zero after 5 idle minutes (first request then waits a few seconds). Fallback if the beta misbehaves: move the backend container to Railway too.
Rejected: Aiven (free tier has no MySQL), TiDB Cloud (free, but MySQL-compatible rather than MySQL), Neon Postgres (leaves the preferred MySQL).

You create the Railway and Vercel accounts, approve sign-ins and paste the database secrets; Claude prepares the config and steps.

## 11. Build order

1. Backend: setup, Note entity, CRUD, validation and error format, tests
2. Frontend: setup, `useNotes()`, list + create
3. **First deploy** (Vercel for app + API, Railway for MySQL); check the live site end to end
4. Edit, delete with confirm, search, sort, empty, loading and error states
5. UI polish: style, motion, mobile layout, dark mode
6. ~~Docker Compose~~ *(skipped by choice)*
7. README, choosing AI log examples, screenshots, final manual test
8. *(Optional)* Suggest-title AI feature

## 12. Working agreement

- Claude writes each stage in plain, easy-to-explain code and explains it.
- **After each stage we stop**: you read it and ask questions, then decide whether to commit.
- Each stage that involves meaningful AI use gets an entry in `docs/ai-log.md` with the prompt, output excerpt, what changed, and why.

## 13. README outline

1. Title and live links (frontend, API)
2. Screenshot / GIF
3. Features
4. Tech stack & why (incl. the brief's Express-vs-Spring conflict)
5. Architecture diagram
6. Run locally: step by step *(Docker skipped)*
7. API reference
8. Testing
9. Deployment
10. **Development Process**: 2–3 AI examples
11. Decisions, out of scope, future ideas
