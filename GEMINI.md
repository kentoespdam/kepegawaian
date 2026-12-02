# Project Rules for Antigravity: Kepegawaian

**Kepegawaian** (`kepegawaian`) is an HR management backend REST API built on **Java 25 / Spring Boot 4.0.3 / Gradle** for Perumdam Tirta Satria (PDAM Kabupaten Banyumas).
Primary references: [`CLAUDE.md`](./CLAUDE.md), [`CODING_RULES.md`](./CODING_RULES.md), [`CONTEXT-MAP.md`](./CONTEXT-MAP.md), [`CONTEXT.md`](./CONTEXT.md), [`WORKTREE.md`](./WORKTREE.md), and ADRs under [`docs/adr/`](./docs/adr/).

Core stack: Java 25, Spring Boot 4.0.3, Gradle (Kotlin DSL), MariaDB (Spring Data JPA / Hibernate + Envers), jOOQ, Flyway, Redis, Appwrite (JWT), Spotless.
Core domains: `profil/`, `pegawai/`, `master/`, `cuti/`, `kepegawaian/`, `penggajian/`.

---

## 1. Orchestration & Project Escalation Triggers

Follow the global **Hydrogen-Only Orchestrator Protocol** (`~/.gemini/GEMINI.md`):
- Use only `@fast-worker` (`model: flash` -> Hydrogen `tiered-high`) and `@deep-thinker` (`model: pro` -> Hydrogen `tiered-xhigh`), reusing `idle` instances via `send_message` for warm cache hits. Never reference legacy or non-Hydrogen roles (`deep_reasoner`, `flash_lite`, `worker`) and never request manual root model-picker switches.

In addition to global escalation rules, set `Risk: HIGH` (escalating directly to `@deep-thinker` on `Hydrogen Low`/`Medium` root, or performing deep architectural verification on `Hydrogen High`/`XHigh` root) before modifying code whenever ANY of these project triggers apply:
1. **Security & Auth:** Changes to `JwtAuthFilter`, `SecurityConfig`, or `@PreAuthorize` authorization logic.
2. **Shared Contracts & Core API:** Breaking or public-signature changes to `CustomResult`, `PagedRequest`, or cross-module controller/service contracts.
3. **Payroll / Penggajian Logic:** Changes to salary formulas, allowance components, or `penggajian/` batch processing.
4. **Database Migrations (Flyway):** Writing or modifying Flyway scripts (`V*.sql`) involving critical DDL (`DROP`, `ALTER` on live tables).
5. **High Blast Radius:** `gitnexus_impact` returns `HIGH` or `CRITICAL` risk.
6. **Bugfix Uncertainty:** Unproven root cause on first check, or a failed `[ATTEMPT 1/2]` on `Low` / `Medium` root.

---

## 2. Pre-Coding Gates & Token Economy

- **Concise Output:** No preamble or filler. Read only targeted line ranges (`StartLine`/`EndLine`) and apply minimal diffs.
- **Quiet Commands:** Prefer low-output terminal flags (`--quiet`, `-q`, `head`, `grep`).
- **Domain Context Gate:** Before touching a module, read [`CONTEXT-MAP.md`](./CONTEXT-MAP.md) first, then the relevant context file under `docs/context/`:
  - `master/` -> `docs/context/language-master.md`
  - `pegawai/` / `kepegawaian/` -> `docs/context/language-pegawai.md`, `docs/context/decisions-pegawai.md`
  - `profil/` -> `docs/context/language-profil.md`
  - `cuti/` -> `docs/context/language-cuti.md`, `docs/context/decisions-cuti.md`
  - Auth / JWT / Spring profiles -> `docs/context/language-security.md`
  - Cross-module relations -> `docs/context/relationships.md`
- **GitNexus Gate:** Run `gitnexus_query` or `gitnexus_impact` before exploring or editing shared symbols. For CLI `npx gitnexus`, always include `--repo kepegawaian` (except `npx gitnexus analyze`).
- **Conditional Skills:**
  - **Ponytail:** Load `/ponytail` before modifying production code (skip for read-only `bd`/`git`/review tasks).
  - **Grilling:** Follow `grilling` rules for interactive architecture Q&A.
- **Issue Tracking (`bd`):** Claim active tasks (`bd update <id> --claim`) and close when verified (`bd close <id>`). Do not use `TodoWrite`, `TaskCreate`, or markdown TODO lists.

---

## 3. Modularity, Toolchain & Hard Constraints

### File Size & Structure
- Target **150–250 LOC** per file; hard ceiling **300 LOC** (split/modularize when approaching limit).
- Organize each domain under `src/main/java/id/perumdamts/kepegawaian/<domain>/` into `controller/`, `service/`, `repository/` (`.jpa` and `.jooq`), `dto/`, `entity/`, `mapper/`.

### Gradle & Make Toolchain
```bash
./gradlew compileJava               # Compile Java sources
./gradlew test                      # Run full test suite
./gradlew test --tests "*.XxxTest"  # Run targeted test
./gradlew build                     # Full build + checks
./gradlew bootRun                   # Run dev profile
./gradlew bootJar                   # Build production JAR
make run-dev                        # Continuous compile + Spring Boot DevTools
make run-debug                      # run-dev + JDWP debug agent (port 5005)
make lint                           # Check Spotless formatting & unused imports (./gradlew spotlessCheck)
make format                         # Auto-format & remove unused imports (./gradlew spotlessApply)
```

### Security & Domain Invariants (Non-Negotiable)
1. **Soft Delete Only:** Never hard-delete records. Use `is_deleted` (`@SQLDelete` + `@SQLRestriction("is_deleted = FALSE")`) and ensure queries filter `is_deleted = false`.
2. **Audit Fields & Envers:** Entities must maintain `created_at`, `created_by`, `updated_at`, `updated_by` via JPA `AuditAware`; operational entities use `@Audited` (Envers). Never set audit fields manually.
3. **Controller Response:** Always return `CustomResult.any()`, `CustomResult.list()`, `CustomResult.save()`, or `CustomResult.delete()`. Never return `@Entity` directly.
4. **CQRS-lite & Repository Split:** Separate `*QueryService` (`@Transactional(readOnly = true)` + jOOQ `.jooq`) and `*CommandService` (`@Transactional` + JPA `.jpa`). Never mix JPA and jOOQ in one repository class.
5. **Redis TTL Mandatory:** Every cache key must have an explicit TTL configured in `RedisCacheManagerBuilderCustomizer`.
6. **Flyway Atomicity:** One logical change per migration file; critical DDL (`DROP`, `ALTER`) must be one statement per file.
7. **Security & Log Sanitation:** Mutating endpoints must enforce `@PreAuthorize("hasRole('ADMIN')")`. `HttpSecurity` must use Lambda DSL (no `.and()`). Never log passwords, JWT tokens, cookies, or employee PII.
8. **Payroll Integrity:** Salary and allowance amounts must come strictly from server-side `penggajian` logic/entities; clients must never determine or override financial values.
9. **Spring Boot 4 / Java 25 Rules:** Use `jakarta.*` only (zero `javax.*`); use Jackson 2 (`com.fasterxml.jackson.*`) for DTOs/Entities and Jackson 3 (`tools.jackson`) only for infrastructure handlers; use `@MockitoBean` instead of `@MockBean`/`@SpyBean`; use immutable Java `record` with `@Validated` for `@ConfigurationProperties`.
10. **Spotless Compliance:** All Java files must pass `make lint` (`./gradlew spotlessCheck`) with zero unused imports.

---

## 4. Completion Workflow

Before marking a coding task complete:
1. Run `gitnexus_detect_changes()` to verify affected scope.
2. Run `make format` (`./gradlew spotlessApply`) and `make lint` (`./gradlew spotlessCheck`) — confirm zero formatting/lint violations.
3. Run `./gradlew test` — confirm relevant tests pass.
4. Run `./gradlew compileJava` — confirm clean compilation.
5. When shipping changes: run `git pull --rebase`, `bd dolt push`, `git push`, verify `git status` is up to date with `origin`, and close the issue (`bd close <id>`).
