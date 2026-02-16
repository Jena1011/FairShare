## Why

ProfileScreen currently only displays "我支持的方案" (my pledges). Users have no way to view the issues they created or the proposals they submitted from their personal page. This makes it difficult to track one's own contributions. The backend APIs (`GET /users/me/issues`, `GET /users/me/proposals`) and ApiClient methods (`getMyIssues()`, `getMyProposals()`) already exist but are unused by the UI.

## What Changes

- Add "我提的議題" section to ProfileScreen showing issues created by the current user
- Add "我提的解決方案" section to ProfileScreen showing proposals created by the current user
- Fetch all three data sources (issues, proposals, pledges) on screen load
- Each section displays relevant info from the corresponding DTOs (IssueDto, ProposalDto)

## Capabilities

### New Capabilities
- `profile-my-content`: Display user's created issues, proposals, and supported pledges on ProfileScreen

### Modified Capabilities

(none — no existing spec requirements are changing)

## Impact

- `composeApp/.../screens/ProfileScreen.kt`: Primary file modified — add imports, state, data fetching, and two new UI sections
- No API changes needed (endpoints already exist)
- No DTO changes needed
