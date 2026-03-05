# contractor-management Specification

## Purpose
Allow users to register and manage contractor identities (individual or team) that are required for submitting bids on proposals.

## Requirements

### Requirement: Create contractor identity
The server SHALL provide a `POST /contractors` endpoint to register a new contractor identity for the authenticated user.

#### Scenario: Successful contractor creation
- **WHEN** authenticated user sends POST /contractors with `{ type: "INDIVIDUAL", displayName: "Alice Dev", description: "Full-stack developer" }`
- **THEN** system creates a new contractor record linked to the user
- **AND** returns a ContractorDto with generated id, userId, type, displayName, description, and createdAt

#### Scenario: Missing displayName
- **WHEN** authenticated user sends POST /contractors with empty displayName
- **THEN** system responds with 400 Bad Request

#### Scenario: Unauthenticated request
- **WHEN** unauthenticated user sends POST /contractors
- **THEN** system responds with 401 Unauthorized

### Requirement: List own contractor identities
The server SHALL provide a `GET /contractors/me` endpoint to list all contractor identities belonging to the authenticated user.

#### Scenario: User has contractors
- **WHEN** authenticated user sends GET /contractors/me and has registered contractors
- **THEN** system returns a list of ContractorDto for all contractors owned by the user

#### Scenario: User has no contractors
- **WHEN** authenticated user sends GET /contractors/me and has no registered contractors
- **THEN** system returns an empty list

### Requirement: View contractor by ID
The server SHALL provide a `GET /contractors/{id}` endpoint to view any contractor's public info.

#### Scenario: Contractor exists
- **WHEN** authenticated user sends GET /contractors/{id} with a valid contractor ID
- **THEN** system returns the ContractorDto for that contractor

#### Scenario: Contractor not found
- **WHEN** authenticated user sends GET /contractors/{id} with a non-existent ID
- **THEN** system responds with 404 Not Found

### Requirement: Update own contractor
The server SHALL provide a `PUT /contractors/{id}` endpoint to update a contractor's displayName and description.

#### Scenario: Owner updates contractor
- **WHEN** authenticated user sends PUT /contractors/{id} for a contractor they own
- **THEN** system updates the specified fields and returns the updated ContractorDto

#### Scenario: Non-owner attempts update
- **WHEN** authenticated user sends PUT /contractors/{id} for a contractor they do not own
- **THEN** system responds with 403 Forbidden

#### Scenario: Partial update
- **WHEN** request body omits displayName or description (null fields)
- **THEN** system preserves existing values for omitted fields

### Requirement: Contractor registration screen
The client SHALL provide a ContractorRegistrationScreen for managing contractor identities.

#### Scenario: Screen displays existing contractors
- **WHEN** user opens ContractorRegistrationScreen and has registered contractors
- **THEN** system displays "我的接案身份" section with a card for each contractor showing displayName and type chip (個人/團隊)

#### Scenario: Registration form
- **WHEN** user views the registration form
- **THEN** system displays type selection (個人/團隊 radio buttons), displayName text field, description text area, and a "登記" submit button

#### Scenario: Successful registration
- **WHEN** user fills in the form and clicks "登記"
- **THEN** system calls createContractor API, clears the form, and refreshes the contractor list

#### Scenario: Submit button disabled without name
- **WHEN** displayName is blank
- **THEN** the "登記" button SHALL be disabled

### Requirement: ProfileScreen contractor section
ProfileScreen SHALL display a "我的接案身份" section showing the user's contractor identities.

#### Scenario: User has contractors
- **WHEN** user opens ProfileScreen and has registered contractors
- **THEN** system displays contractor cards with displayName and type chip, followed by a "登記接案身份" button

#### Scenario: User has no contractors
- **WHEN** user opens ProfileScreen and has no registered contractors
- **THEN** system displays "尚未登記接案身份" message and a "登記接案身份" button

#### Scenario: Navigation to registration
- **WHEN** user clicks "登記接案身份" button on ProfileScreen
- **THEN** system navigates to ContractorRegistrationScreen

### Requirement: Parallel data loading
ProfileScreen SHALL include contractor data in its parallel loading alongside issues, proposals, and pledges.

#### Scenario: Contractor data loaded concurrently
- **WHEN** ProfileScreen loads
- **THEN** system fetches contractors via getMyContractors() concurrently with other data
- **AND** a single loading indicator is shown until all data is ready
