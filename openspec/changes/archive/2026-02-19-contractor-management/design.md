# Contractor Management — Design

## Architecture Decisions

### Decision 1: Repository Pattern
Follow existing pattern (ProposalRepository, PledgeRepository) — plain class with Exposed ORM queries, manual DI via constructor in Application.kt.

### Decision 2: Route Structure
- `POST /contractors` — create (auth required)
- `GET /contractors/me` — list own contractors (auth required)
- `GET /contractors/{id}` — view public info (auth required)
- `PUT /contractors/{id}` — update own contractor (auth required, ownership check)

### Decision 3: Client Screen
ContractorRegistrationScreen doubles as list + create form:
- Top: list of user's existing contractor identities
- Bottom: form to register new one
- After creation: refresh list

### Decision 4: ProfileScreen Integration
Add a new section "我的接案身份" below existing sections:
- Show contractor cards (displayName + type)
- "登記接案身份" button → navigate to ContractorRegistration

### Decision 5: PledgeRepository.findByUserAndProposal
BiddingService (in next change) needs `findByUserAndProposal(userId, proposalId)`. If this method doesn't exist yet, add it in this change to prepare.

## Data Flow
```
User → ContractorRegistrationScreen → ApiClient.createContractor()
  → POST /contractors → ContractorRepository.create() → DB insert → return ContractorDto
```

## Existing Code References
- DB table: `server/.../db/Tables.kt` — Contractors table already exists
- DTO: `shared/.../model/Contractor.kt` — ContractorDto already exists
- Request DTOs: `shared/.../model/ApiRequests.kt` — CreateContractorRequest, UpdateContractorRequest already exist
