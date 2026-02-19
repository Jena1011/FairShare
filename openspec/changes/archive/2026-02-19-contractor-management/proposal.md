# Contractor Management

## Problem
The bidding system requires contractors (bidders) to register their identity before submitting bids. Currently, the DB tables and shared DTOs for Contractor exist, but there is no server-side repository, routes, or client-side screens to manage contractor registration.

## Proposed Solution
Implement full CRUD for contractor management:
- Server: ContractorRepository + ContractorRoutes + wire into Application.kt
- Client: ApiClient contractor methods + ContractorRegistrationScreen + ProfileScreen contractor section

## Scope
- ContractorRepository (findById, findByOwner, create, update)
- ContractorRoutes (POST /contractors, GET /contractors/me, GET /contractors/{id}, PUT /contractors/{id})
- Wire into Application.kt and configureRouting
- ApiClient: createContractor, getMyContractors, updateContractor
- ContractorRegistrationScreen: form with type (INDIVIDUAL/TEAM), displayName, description
- ProfileScreen: add "我的接案身份" section with list + registration button
- Navigation: add ContractorRegistration screen entry

## Out of Scope
- Bid submission (separate change: bidding-voting)
- Contractor reputation/rating system
