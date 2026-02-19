## MODIFIED Requirements

### Requirement: Create proposal form validation
The dialog SHALL validate user input before allowing submission.

#### Scenario: Empty title or description
- **WHEN** user leaves the title or description field empty
- **THEN** the submit button SHALL be disabled

#### Scenario: Valid input for PLATFORM_MANAGED
- **WHEN** user has entered a non-blank title, non-blank description, non-blank funding deadline, and executionType is PLATFORM_MANAGED
- **THEN** the submit button SHALL be enabled

#### Scenario: Valid input for OPEN_BID
- **WHEN** user has entered a non-blank title, non-blank description, non-blank funding deadline, executionType is OPEN_BID, and both biddingDeadline and votingDeadline are non-blank
- **THEN** the submit button SHALL be enabled

#### Scenario: OPEN_BID missing deadlines
- **WHEN** executionType is OPEN_BID and biddingDeadline or votingDeadline is empty
- **THEN** the submit button SHALL be disabled

### Requirement: Create proposal submission
The dialog SHALL submit the new proposal via API and update the proposal list.

#### Scenario: Successful creation
- **WHEN** user fills in the form and clicks submit
- **THEN** system calls `ApiClient.createProposal()` with the issue ID, entered data, executionType, and optional biddingDeadline/votingDeadline
- **AND** upon success, the dialog closes and the proposal list reloads

#### Scenario: Submission error
- **WHEN** the API call fails
- **THEN** system displays the error message in the dialog
- **AND** the dialog remains open so the user can retry

#### Scenario: Loading state during submission
- **WHEN** the API call is in progress
- **THEN** the submit button shows a loading indicator and is disabled
- **AND** all input fields are disabled
- **AND** the dialog cannot be dismissed

## ADDED Requirements

### Requirement: Execution type selection
The dialog SHALL allow the user to select an execution type for the proposal.

#### Scenario: Default execution type
- **WHEN** the dialog opens
- **THEN** the execution type SHALL default to PLATFORM_MANAGED

#### Scenario: User selects OPEN_BID
- **WHEN** user selects OPEN_BID as execution type
- **THEN** the dialog SHALL display additional input fields for biddingDeadline and votingDeadline

#### Scenario: User selects PLATFORM_MANAGED
- **WHEN** user selects PLATFORM_MANAGED as execution type
- **THEN** the biddingDeadline and votingDeadline fields SHALL be hidden

## RENAMED Requirements

### Requirement: Deadline input format
- **FROM:** `deadline`
- **TO:** `fundingDeadline`
