## 1. Server Repository

- [ ] 1.1 Create `ContractorRepository` with `findById()`, `findByOwner()`, `create()`, `update()` methods
- [ ] 1.2 Add `PledgeRepository.findByUserAndProposal(userId, proposalId)` if not already present
- [ ] 1.3 Verify `./gradlew :server:build -x test` passes

## 2. Server Routes and Wiring

- [ ] 2.1 Create `ContractorRoutes.kt` with POST /contractors, GET /contractors/me, GET /contractors/{id}, PUT /contractors/{id}
- [ ] 2.2 Wire `ContractorRepository` in `Application.kt` and register `contractorRoutes()` in `configureRouting()`
- [ ] 2.3 Verify `./gradlew :server:build -x test` passes

## 3. Client API and Screens

- [ ] 3.1 Add `createContractor()`, `getMyContractors()`, `updateContractor()` to `ApiClient`
- [ ] 3.2 Add `Screen.ContractorRegistration` to navigation (`Main.kt`)
- [ ] 3.3 Create `ContractorRegistrationScreen`: list existing contractors + form (type radio: 個人/團隊, displayName, description)
- [ ] 3.4 Add "我的接案身份" section to `ProfileScreen` with contractor list and "登記接案身份" navigation button
- [ ] 3.5 Verify `./gradlew :composeApp:build -x test` passes

## 4. Verify

- [ ] 4.1 Full build: `./gradlew build`
- [ ] 4.2 Manual test: register contractor, view in profile, update contractor info
