## 1. Backend: Dev login endpoint

- [x] 1.1 Add `POST /auth/dev-login` route accepting `{"name": "..."}`, returning JWT + userId
- [x] 1.2 Validate name is non-blank, return 400 if empty
- [x] 1.3 Use deterministic providerId (`dev-${name.lowercase()}`) to find or create user

## 2. Frontend: ApiClient

- [x] 2.1 Add `devLogin(name)` method to ApiClient that calls `/auth/dev-login`
- [x] 2.2 On success, store token and user in AuthManager

## 3. Frontend: Login dialog

- [x] 3.1 Add LoginDialog composable with name input field
- [x] 3.2 Submit button disabled when name is blank, shows loading during API call

## 4. Frontend: Top bar integration

- [x] 4.1 Update IssueListScreen top bar: show "登入" button when not logged in
- [x] 4.2 Show user name + "個人" button when logged in
- [x] 4.3 Wire "登入" button to open LoginDialog

## 5. Frontend: Logout

- [x] 5.1 Add logout button to ProfileScreen
- [x] 5.2 On logout, clear AuthManager and navigate back to IssueList
