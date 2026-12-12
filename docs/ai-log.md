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
- *TODO (Eric): note anything you questioned, rejected or changed in the spec.*

**Why:**
- *TODO (Eric): in your own words, e.g. why you settled the requirements before writing code.*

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
- *TODO (Eric): what you checked or questioned when reviewing the code.*

**Why:**
- *TODO (Eric)*
