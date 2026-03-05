# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Build & Run Commands

The `gradle-wrapper.jar` may be missing. If `./gradlew` fails, run `gradle wrapper --gradle-version=8.6` first.

```bash
# Build entire project
./gradlew build

# Run backend server (port 8080)
./gradlew :server:run

# Run desktop frontend
./gradlew :composeApp:run

# Run all tests
./gradlew test

# Run only settlement algorithm tests (shared module)
./gradlew :shared:test

# Run only server integration tests
./gradlew :server:test
```

No linting tools (Detekt, ktlint) are configured. No code formatting CI enforcement exists.

## Required Environment Variables

The server requires these before running:

```bash
DATABASE_URL="jdbc:postgresql://localhost:5432/fairshare"
DATABASE_USER="postgres"
DATABASE_PASSWORD="..."
JWT_SECRET="min-32-chars"
```

## Architecture

Three Gradle modules forming a Kotlin Multiplatform project:

```
shared/     → KMP module: DTOs (model/) + settlement algorithm (settlement/)
server/     → Ktor backend: REST API on JVM
composeApp/ → Compose Multiplatform frontend: Desktop UI (currently desktop-only)
```

### Shared Module (`shared/`)

Contains code used by both server and client:
- **`model/`** — DTOs (`UserDto`, `IssueDto`, `ProposalDto`, `PledgeDto`) and request types, serialized with kotlinx-serialization
- **`settlement/SettlementEngine`** — The core business logic: a layered proportional distribution algorithm. This is the heart of the app. It takes a list of `PledgeInput(id, budgetCap, personalCap)` and returns `SettlementResult(totalRaised, payments)`. Also contains `calculateIqrMean()` for success/failure threshold computation.

### Server Module (`server/`)

Layered architecture with manual DI (no framework):

```
routes/          → Ktor route definitions (HTTP ↔ service calls)
service/         → Business logic (SettlementService orchestrates engine + DB + payments)
repository/      → Exposed ORM data access (UserRepository, IssueRepository, etc.)
db/Tables.kt     → Exposed table schema definitions
db/DatabaseFactory → HikariCP connection pool + auto-create tables on startup
plugins/         → Ktor plugin configuration (Security/JWT, Serialization, Routing)
scheduler/       → SettlementScheduler: coroutine job polling every 60s for expired proposals
```

All dependencies are wired in `Application.kt:module()` — repositories instantiated, passed to services, services passed to route configurators.

`PaymentService` is an interface with `MockPaymentService` as the current implementation (always returns success). Designed for future payment gateway integration.

### Frontend Module (`composeApp/`)

- **Navigation**: Manual stack-based navigation in `Main.kt` using `Screen` sealed class (no navigation library). `navigateTo()` pushes, `goBack()` pops.
- **API layer**: `ApiClient` wraps Ktor HTTP client, hardcoded to `http://localhost:8080`. `AuthManager` holds JWT token and user state.
- **Screens**: 6 screens — `IssueList`, `IssueDetail`, `ProposalDetail`, `Pledge`, `Profile`, `SettlementResult`. Each manages its own state with `remember` and loads data via `LaunchedEffect`.

### Key Data Flow

```
User pledges → stored in DB (pledges table, unique per user+proposal)
                    ↓
Proposal deadline expires → SettlementScheduler detects
                    ↓
SettlementService.settleProposal():
  1. Fetch all pledges for proposal
  2. Run SettlementEngine.settle() (shared module)
  3. Calculate IQR mean threshold
  4. If totalRaised >= threshold → SUCCESS (update actual amounts)
  5. If totalRaised < threshold → FAILED (zero out all amounts)
  6. Call PaymentService.charge() or refund()
  7. Update proposal status in DB
```

### Database

PostgreSQL with Exposed ORM. Tables: `users`, `issues`, `proposals`, `pledges`. Unique constraint on `(proposalId, userId)` in pledges. All monetary values stored as `Long` in units of "cents" (分). Tables are auto-created on server startup via `SchemaUtils.create()`.

## Version Catalog

All dependency versions are centralized in `gradle/libs.versions.toml`. Use version catalog references (e.g., `libs.ktor.server.core`) in `build.gradle.kts` files rather than hardcoding versions.

## OpenSpec Workflow Rules

This project uses OpenSpec (`openspec/`) to manage feature changes with the `spec-driven` schema.

### Artifact Dependency Order

```
proposal → specs → design (optional) → tasks → [apply]
```

The system enforces dependencies: use `openspec status --change "<name>" --json` to check. A blocked artifact cannot be created.

### Working Modes

```
需求明確 → /openspec-ff-change（一次建立所有 artifact）→ /openspec-apply-change
需求模糊 → /openspec-explore → /openspec-new-change → /openspec-continue-change ×N → /openspec-apply-change
```

After implementation: `/openspec-verify-change` → `/openspec-sync-specs` → `/openspec-archive-change`

### Rules

1. **Use skills to create artifacts.** Use `/openspec-continue-change` (step-by-step) or `/openspec-ff-change` (all at once). NEVER manually create artifact files (proposal.md, specs/, design.md, tasks.md).
2. **Never skip the specs artifact.** Specs are the formal requirements contract — they enable `/openspec-verify-change` (completeness/correctness checks) and `/openspec-sync-specs` on archive. Without specs, there is nothing to sync to main specs and no formal requirements for verification.
3. **When splitting existing plans into multiple changes**, each change must still go through the full artifact flow. Use existing design documents as *input context* for `/openspec-continue-change`, not as a replacement for artifacts.
4. **Archive does NOT auto-sync specs.** Always run `/openspec-sync-specs` before `/openspec-archive-change`.

### Skip OpenSpec When

- Bug fix restoring existing behavior
- Typo, formatting, comments
- Non-breaking dependency updates
- Configuration changes
- Tests for existing behavior
