# create-proposal-dialog Specification

## Purpose
Provide a UI entry point on IssueDetailScreen for creating new proposals, including a FAB button with login check and a dialog with form validation, deadline formatting, and API submission.

## Requirements

### Requirement: FAB opens create proposal dialog
The FAB button on IssueDetailScreen SHALL open a dialog for creating a new proposal when clicked.

#### Scenario: User clicks FAB while logged in
- **WHEN** user clicks the FAB button on IssueDetailScreen and is logged in
- **THEN** system displays a dialog with input fields for title, description, and deadline

#### Scenario: User clicks FAB while not logged in
- **WHEN** user clicks the FAB button on IssueDetailScreen and is not logged in
- **THEN** system displays a snackbar message indicating login is required

### Requirement: Create proposal form validation
The dialog SHALL validate user input before allowing submission.

#### Scenario: Empty title or description
- **WHEN** user leaves the title or description field empty
- **THEN** the submit button SHALL be disabled

#### Scenario: Valid input
- **WHEN** user has entered a non-blank title, non-blank description, and non-blank deadline
- **THEN** the submit button SHALL be enabled

### Requirement: Deadline input format
The dialog SHALL accept a deadline as text input in date or datetime format.

#### Scenario: User enters date only
- **WHEN** user enters `2026-03-15` in the deadline field
- **THEN** system sends `2026-03-15T23:59:00Z` as the deadline value

#### Scenario: User enters datetime
- **WHEN** user enters `2026-03-15T18:00` in the deadline field
- **THEN** system sends `2026-03-15T18:00Z` as the deadline value

#### Scenario: Invalid deadline format
- **WHEN** user enters a value that does not match `yyyy-MM-dd` or `yyyy-MM-ddTHH:mm` format
- **THEN** system displays an error message and prevents submission

### Requirement: Create proposal submission
The dialog SHALL submit the new proposal via API and update the proposal list.

#### Scenario: Successful creation
- **WHEN** user fills in the form and clicks submit
- **THEN** system calls `ApiClient.createProposal()` with the issue ID and entered data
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
