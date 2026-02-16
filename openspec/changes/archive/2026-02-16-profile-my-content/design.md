## Context

ProfileScreen currently fetches only `getMyPledges()` and displays a single list. The backend already provides `GET /users/me/issues` and `GET /users/me/proposals` with corresponding `ApiClient.getMyIssues()` and `ApiClient.getMyProposals()` methods. This change is UI-only.

## Goals / Non-Goals

**Goals:**
- Display three content sections on ProfileScreen: my issues, my proposals, my pledges
- Each section shows relevant info from existing DTOs
- Parallel data fetching for all three endpoints

**Non-Goals:**
- Navigation from profile items to detail screens (future enhancement)
- Pagination or infinite scroll
- Pull-to-refresh
- Editing or deleting items from profile

## Decisions

### Single LaunchedEffect with parallel fetches
Fetch all three datasets concurrently inside the existing `LaunchedEffect(Unit)` block using `async/await`. This avoids multiple sequential network calls.

**Alternative considered**: Three separate `LaunchedEffect` blocks — rejected because a single loading state is simpler and the screen should show content together.

### Section ordering: issues → proposals → pledges
Display sections in creation lifecycle order: issues come first (the problem), then proposals (solutions), then pledges (support). This matches the app's core flow.

### Reuse existing Card style
Follow the same Card + Column layout used for pledges. Keep visual consistency with the existing ProfileScreen pattern.

## Risks / Trade-offs

- [3 parallel API calls on screen load] → Acceptable for MVP; all are lightweight queries filtered by user ID
- [No empty state differentiation] → Each section shows its own "尚未..." message when empty; simple and clear
