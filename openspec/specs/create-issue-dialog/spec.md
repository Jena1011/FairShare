# create-issue-dialog Specification

## Purpose
TBD - created by archiving change create-issue-dialog. Update Purpose after archive.
## Requirements
### Requirement: FAB opens create issue dialog
The FAB button on IssueListScreen SHALL open a dialog for creating a new issue when clicked.

#### Scenario: User clicks FAB while logged in
- **WHEN** user clicks the FAB button and is logged in
- **THEN** system displays a dialog with input fields for title, description, and tags

#### Scenario: User clicks FAB while not logged in
- **WHEN** user clicks the FAB button and is not logged in
- **THEN** system displays a snackbar message indicating login is required

### Requirement: Create issue form validation
The dialog SHALL validate user input before allowing submission.

#### Scenario: Empty title
- **WHEN** user leaves the title field empty and clicks submit
- **THEN** the submit button SHALL be disabled

#### Scenario: Valid input
- **WHEN** user has entered a non-blank title and non-blank description
- **THEN** the submit button SHALL be enabled

### Requirement: Create issue submission
The dialog SHALL submit the new issue via API and update the issue list.

#### Scenario: Successful creation
- **WHEN** user fills in the form and clicks submit
- **THEN** system calls `ApiClient.createIssue()` with the entered data
- **AND** upon success, the dialog closes and the issue list reloads

#### Scenario: Submission error
- **WHEN** the API call fails
- **THEN** system displays the error message in the dialog
- **AND** the dialog remains open so the user can retry

#### Scenario: Loading state during submission
- **WHEN** the API call is in progress
- **THEN** the submit button shows a loading indicator and is disabled

### Requirement: Tags input
The dialog SHALL accept tags as comma-separated text input.

#### Scenario: User enters tags
- **WHEN** user types "環保, 交通, 教育" in the tags field
- **THEN** system parses them into `["環保", "交通", "教育"]` (trimmed)

#### Scenario: Empty tags
- **WHEN** user leaves the tags field empty
- **THEN** system sends an empty list for tags

