# dev-login Specification

## Purpose
TBD - created by archiving change dev-login. Update Purpose after archive.
## Requirements
### Requirement: Dev login endpoint
The server SHALL provide a `POST /auth/dev-login` endpoint that accepts only a display name and returns a JWT token.

#### Scenario: New user logs in with a name
- **WHEN** a POST request is sent to `/auth/dev-login` with `{"name": "Alice"}`
- **THEN** the server creates a new user with provider `"dev"` and a deterministic providerId derived from the name
- **AND** returns a JSON response with `token` (JWT) and `userId`

#### Scenario: Existing dev user logs in again
- **WHEN** a POST request is sent with a name that already has a dev user
- **THEN** the server returns the existing user's JWT token without creating a duplicate

#### Scenario: Empty name
- **WHEN** a POST request is sent with an empty or blank name
- **THEN** the server responds with 400 Bad Request

### Requirement: Login dialog UI
The frontend SHALL provide a dialog for entering a display name to log in.

#### Scenario: User opens login dialog
- **WHEN** user clicks the login button in the top bar (while not logged in)
- **THEN** system displays a dialog with a name input field and submit button

#### Scenario: Successful login
- **WHEN** user enters a name and clicks submit
- **THEN** system calls the dev-login API, stores the JWT token and user info in AuthManager
- **AND** the dialog closes and the top bar updates to show the logged-in user's name

#### Scenario: Empty name validation
- **WHEN** user leaves the name field blank
- **THEN** the submit button SHALL be disabled

### Requirement: Top bar login state
The IssueListScreen top bar SHALL reflect the current login state.

#### Scenario: Not logged in
- **WHEN** user is not logged in
- **THEN** the top bar shows a "登入" button instead of "個人"

#### Scenario: Logged in
- **WHEN** user is logged in
- **THEN** the top bar shows the user's name and a "個人" button

### Requirement: Logout
The ProfileScreen SHALL provide a logout button.

#### Scenario: User logs out
- **WHEN** user clicks the logout button on ProfileScreen
- **THEN** system clears the JWT token and user info from AuthManager
- **AND** navigates back to IssueListScreen

