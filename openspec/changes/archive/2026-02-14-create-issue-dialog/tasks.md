## 1. Create Issue Dialog UI

- [x] 1.1 Add CreateIssueDialog composable with title, description, tags fields
- [x] 1.2 Add form validation (submit enabled only when title and description are non-blank)
- [x] 1.3 Add loading state and error display in dialog

## 2. FAB Integration

- [x] 2.1 Wire FAB onClick to show dialog (with login check + snackbar for unauthenticated users)
- [x] 2.2 Add SnackbarHost to Scaffold for login prompt

## 3. API Integration

- [x] 3.1 Call ApiClient.createIssue() on submit, parse tags from comma-separated input
- [x] 3.2 On success: close dialog, reload issue list
- [x] 3.3 On error: display error message in dialog

## 4. Verify

- [x] 4.1 Verify dialog opens, validates, submits, and refreshes correctly
