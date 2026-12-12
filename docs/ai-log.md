# AI Usage Log

A running record of how AI tools were used while building this project. The README's **Development Process** section picks the 2–3 strongest entries.

Each entry: **Tool · Prompt · AI output (excerpt) · What I changed or verified · Why.**

---

## 1. Requirements review before writing code (2026-12-12)

**Tool:** Claude Code (Claude Opus 5.5), using a "grilling" skill that interviews you about a plan before any code is written.

**Prompt:**
> this is the Simple File Management System i going to build. understand the context and plan for the proposed solution. grill me for requirement
> *(plus screenshots of the task brief)*

**AI output (excerpt):**
- Spotted that the brief **contradicts itself**: the Requirements section prefers Express + SQLite, while the Tech Stack section prefers Spring Boot + MySQL "as it's our tech stack".
- Asked 3 rounds of numbered questions (stack, scope, UI, API design, validation, deployment, Docker, testing, AI log, build order), each with a recommended answer.
- Checked my machine instead of asking me: found Java 25 LTS and Java 26, local MySQL, and that Docker and `gh` were missing.
- Noticed my GitHub repo name ended in a stray hyphen (`Simple-File-Management-System-`).
- Wrote everything up in [`docs/SPEC.md`](SPEC.md).

**What I changed / verified:**
- Renamed the GitHub repo to `Simple-File-Management-System`.
- Chose Spring Boot + MySQL to match the company's stack, and Java 25 LTS rather than 26 for hosting support.
- Read the reasoning behind each recommendation before agreeing to it. The spec stayed a living document: it was updated when decisions changed later (hosting at Stage 3, Docker at Stage 6).

**Why:**
- If I had started coding straight away, I might have built the wrong stack and only found out at review time. Settling the open questions first gave every stage a clear target, and the spec became the checklist I reviewed each stage against.

---

## 2. Stage 1: Spring Boot backend (2026-12-12)

**Tool:** Claude Code (Claude Opus 5.5)

**Prompt:**
> Yes, start Stage 1
> *(with `docs/SPEC.md` as the agreed spec)*

**AI output (excerpt):**
- Generated the project with Spring Initializr (Spring Boot 4.2.0, Java 25), then wrote the entity, repository, service, controller, error handler, CORS config, sample-notes loader and 27 tests.
- First used `IllegalArgumentException` for a bad `?sort=`, then replaced it with a dedicated `InvalidSortException`, so unrelated bugs aren't reported to users as "400 Bad Request".
- Wouldn't use my MySQL root password; set up a separate local-only `notes_app` user instead.
- **Gave a wrong reason for one decision, and testing caught it.** It switched `content` from `TEXT` to `MEDIUMTEXT`, claiming 20,000 emoji (4 bytes each) would overflow TEXT's 65,535 bytes. Running against real MySQL proved that wrong: Java's `@Size` counts UTF-16 units, where an emoji counts as **2**. So 20,000 emoji is rejected, 10,000 emoji are stored (40,000 bytes), and the true worst case is 20,000 Chinese characters = 60,000 bytes, which *does* fit TEXT.

**What I changed / verified:**
- `./mvnw test`: 27/27 passing (20 controller tests, 6 full-flow tests on H2, 1 startup test).
- Ran the app against local MySQL 26.7 and tested every endpoint with `curl`: create/read/update/delete, search, validation, bad sort, 404, CORS preflight, emoji and Chinese stored correctly. Edge cases: 10,000 emoji → 201, 20,000 Chinese characters → 201, 20,001 → 400.
- Kept `MEDIUMTEXT`, but corrected the code comment to the real reason (TEXT fits only just, so raising the limit later would break it without warning). Documented that limits count UTF-16 units, the same as JavaScript's `.length`, so the frontend counter will agree with the server.
- Lesson: AI-written reasoning needs testing against the real system, not just reading.
- Read the service and the error handler first, since they hold the business rules. Asked for the app to be tested on my real MySQL, not only on H2, which is how the wrong `MEDIUMTEXT` reason was caught. Also asked for the Mockito warnings in the test output to be fixed, so anyone running `./mvnw test` gets clean output.

**Why:**
- The explanation sounded completely reasonable and would have passed a read-through. Only a test against the real database showed it was wrong, so I treat AI explanations as something to check, and I want code comments to give the real reason.

---

## 3. Stage 2: Vue frontend, list + create (2026-12-12)

**Tool:** Claude Code (Claude Opus 5.5)

**Prompt:**
> Start Stage 2

**AI output (excerpt):**
- Set up Vue 3 + Vite 8 + Tailwind 4 + Vitest by hand instead of with the template generator, so there was no demo code to delete.
- `api/notes.js`: one `request()` helper, so every failure (network down, 400, 404, 500, a non-JSON body) becomes one `ApiError` with `status`, `message`, `fieldErrors`.
- `useNotes()` composable: takes the API as a parameter, so tests can pass a fake. Guards against a slow old search response overwriting a newer one, using a request counter.
- Create form built on the native `<dialog>` element (focus trap, Esc and backdrop for free) with the same validation rules and messages as the backend, plus Ctrl/⌘+S.
- 22 Vitest tests (API client, composable incl. the race condition, `timeAgo`).
- **Found a UX bug while checking in the browser:** with the backend stopped, the header said "0 notes" next to the error banner. Fixed by hiding the count on error.

**What I changed / verified:**
- Checked in a real browser against the Spring Boot API + MySQL: list loads through CORS, empty title shows "Title is required", Cmd+S saves, title is trimmed, emoji and line breaks are kept, the note persists after reload, phone layout is one column, no console errors, and the "server down" banner works.
- Reviewed the code and the browser checks before committing.

**Why:**
- Putting every HTTP call in one helper and the state in one composable keeps the components simple, and lets the tests run without a browser or a real server.

---

## 4. Stage 3: deploy setup (2026-12-12)

**Tool:** Claude Code (Claude Opus 5.5), using web search and a web-reading sub-agent for documentation

**Prompt:**
> run on vercel

**AI output (excerpt):**
- Before answering, searched Vercel's docs instead of relying on memory, and found that Vercel added a **container runtime in June 2026** (beta). That makes "everything on Vercel" possible: one project, Vue static build plus the Spring Boot `Dockerfile`, with `/api/*` routed to the backend on the same domain (no CORS needed).
- **A wrong claim from AI, caught by reading the source:** in the requirements review and again here, it said Aiven has a free MySQL tier. Reading Aiven's pricing page showed the free tier covers only PostgreSQL, Kafka, OpenSearch and Valkey. It corrected itself and asked me to choose again with the right facts (TiDB free but MySQL-compatible, Neon Postgres, or paid real MySQL).
- Wrote `backend/Dockerfile` (multi-stage, JRE runtime, non-root user, container-aware heap), `vercel.json` (services + rewrites), and `frontend/.env.production` (relative `/api` calls).
- Said up front what it could not verify locally: Docker isn't installed, so the first real image build happens on Vercel, and two config details (the `vite` framework slug, how the container port is set) aren't fully documented.

**What I changed / verified:**
- Chose real MySQL on Railway (paid, about US$5/month) over the free MySQL-compatible TiDB, to keep the brief's preferred database.
- Checked: production bundle contains no `localhost` URLs; 27 backend + 22 frontend tests still pass.
- Agreed to deploy everything as one Vercel project after reading the container-runtime docs it found, with Railway kept as the fallback if the beta misbehaved.

**Why:**
- One domain means no CORS setup in production. Paying a little for real MySQL keeps production the same as local development and matches the brief's preferred database.

---

## 5. Stage 3: first live deploy and a production-only bug (2026-12-12)

**Tool:** Claude Code (Claude Opus 5.5), driving the Vercel and Railway dashboards in a browser pane

**Prompts (selection):**
> Not yet, help me · Saved, redeploy

**AI output (excerpt):**
- Found the deployed URL in the Vercel dashboard, then read the **runtime logs** instead of guessing. First failure: `Connection refused` → the project had **no environment variables**, so Spring fell back to `localhost:3306`.
- Created the Railway MySQL database, asked before turning on **public access** (a security change), and checked the 2 pending Railway changes before applying them. Filled in `DB_URL`, `DB_USERNAME`, `PORT` as readable Config variables and left `DB_PASSWORD` for me to paste as a Secret (it never handled the password). Noticed my first `DB_PASSWORD` hadn't saved and didn't redeploy until it was there.
- Live API then worked from `curl` (full CRUD, validation, 404s), **but creating a note in the browser failed with 403**. Reproduced it with `curl -H "Origin: …"` → Spring's `Invalid CORS request`. Cause: behind Vercel's proxy Spring sees an internal http address, so the browser's *same-site* request looked cross-site.
- Wrote a failing integration test first (POST with `Origin` + `X-Forwarded-Host/Proto` → 403), then fixed it with one setting, `server.forward-headers-strategy=framework`, plus a test that a foreign origin is still rejected. 29/29 tests pass.
- Also owned up to a bug in its own test script: zsh `echo` turned `\n` in JSON into a real newline, which made the first live GET/PUT/DELETE checks hit the wrong URL. Re-ran them correctly with `printf`.

**What I changed / verified:**
- Created the Railway database and pasted the database password into Vercel myself. Reviewed the fix and the two new tests, then confirmed on the live site that creating notes works and that requests from other sites still get 403.

**Why:**
- My `curl` checks all passed because `curl` doesn't send an `Origin` header, but browsers do, so only real users would have hit the bug. Since then every deploy gets checked in a real browser. Writing the failing test first proved the cause and now stops the bug from coming back.

---

## 6. Stage 4: edit, delete with confirm, search, sort (2026-12-12)

**Tool:** Claude Code (Claude Opus 5.5)

**Prompt:**
> Start Stage 4 → (proposal reviewed) → Yes, build it

**AI output (excerpt):**
- Proposed the design first (files, functions, one edge case) and waited for approval, per the project rules.
- Kept the logic out of the components so it is testable without a browser: `useConfirm()` (a confirm dialog you can `await`), `useToasts()`, and `useDeleteNote()` (ask → delete only on yes → toast). The spec's "Vitest for the delete-confirm flow" is covered by a test that wires the real `useConfirm` + `useNotes` and checks nothing is deleted until the user answers.
- Edge case it raised before writing code: `useNotes` puts a saved note at the top, which is wrong while searching (the note may not match) or sorting by title. Fix: in those views, reload the list from the server after saving.
- Accessibility choices: the whole card opens the editor via a stretched title button (a button can't contain the delete button); Cancel is focused first in the confirm dialog so Enter can't delete by accident; toasts use `aria-live`.
- Browser check: one request per search pause (debounce), title sort places a new note alphabetically, rename re-sorts it, Cancel keeps the note, delete from inside the editor stacks two native `<dialog>`s and closes both. 34 frontend tests pass (22 before + 12 new).

**What I changed / verified:**
- Reviewed the proposal before any code was written and approved it, including the sort menu, which goes slightly beyond the spec. After pushing, the same flows were checked on the live site: search, creating a note while searching, edit and delete.

**Why:**
- Keeping the confirm and delete logic in composables means the spec's delete-confirm requirement is proven by a unit test, not only by clicking.

---

## 7. Stage 5: UI polish, motion and dark mode (2026-12-12)

**Tool:** Claude Code (Claude Opus 5.5)

**Prompt:**
> Start Stage 5 → (proposal reviewed) → Yes, build it

**AI output (excerpt):**
- Proposed first: motion per spec, dark mode via Tailwind `dark:` (as the spec says), drawn SVG icons instead of emoji for controls, no new packages.
- Dialogs fade/scale in with plain CSS (`@starting-style` + `transition-behavior: allow-discrete`) instead of Vue `<Transition>`, which fights the native `<dialog>`'s top layer.
- Cards use `<TransitionGroup>`. Problem it anticipated: in a CSS grid, a leaving card normally keeps its slot until it has faded, so the others jump afterwards; making it `position: absolute` fixes that but shrinks it to its text. Fix: an `@before-leave` hook pins the card's size and place before taking it out of the grid, so the rest glide into the gap at once.
- The confirm dialog keeps showing its last text while fading out (otherwise it would go blank mid-fade).
- `<meta name="color-scheme" content="light dark">` so native controls (select, scrollbars) also go dark; `prefers-reduced-motion` turns all motion off.
- Checked in the browser: desktop (4 columns) light and dark, tablet (2) dark, phone (1) light; recorded the classes Vue applied during create/delete (`card-enter-*`, `card-leave-*`, `card-move`, pinned `position: absolute`). Reduced motion could only be checked in the built CSS, not emulated.

**What I changed / verified:**
- Approved the plan, then spotted a visual issue myself once it was live: the sort menu's arrow sat on the box's border. It was replaced with a drawn chevron, and the README screenshots were retaken to match.

**Why:**
- Vue's built-in transitions and plain CSS gave the motion the spec asked for without adding a library, so every effect can be explained line by line.

---

## 8. Stage 6 skipped, Stage 7: README (2026-12-12)

**Tool:** Claude Code (Claude Opus 5.5)

**Prompts:**
> hold on, leave docker alone. will it affect the performance? → Skip Docker, start Stage 7

**AI output (excerpt):**
- Answered the Docker question first: no effect on the live site (Vercel ignores the extra files); on the Mac, Docker Desktop costs ~2 GB of memory only while it runs. Docker was then skipped and the spec updated to say so.
- Wrote the README from the agreed outline (SPEC §13), choosing entries 1, 2 and 5 of this log as the three Development Process examples, and left the "Why" lines for me to write.
- Took light and dark screenshots of the live site with headless Chrome. The first dark shot came out without cards (captured mid fade-in); it re-took it with more render time rather than treating it as an app bug, having seen dark mode work in the browser earlier.
- Checked the README: anchor links, file links, and that the stated test counts match real runs (29 backend, 34 frontend).

**What I changed / verified:**
- Decided to skip Docker after asking what it would cost, since it is a bonus item. Asked the AI to draft the four "Why" lines in the README from this log, then read and reviewed them before committing.

**Why:**
- Skipping Docker kept the focus on the required features and on testing the live site, and the README says so openly instead of leaving it unexplained.
