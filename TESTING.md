# TESTING.md - AUCA Library Management System

> **Honest status:** the tests below were written but **have not been executed yet**. The environment where the code was written has no access to Maven Central, so `mvn test` could not run there. The "Actual result" column therefore says *Not yet run*. Run `mvn test` on your computer, then fill that column in from the report (see section 7).
> The frontend was built successfully with `npm run build`, but it has no automated tests.

## 1. Testing strategy

The system is tested at two levels, matching the course techniques:

| Level | Tool | What is checked | Where |
|-------|------|-----------------|-------|
| Unit | JUnit 5 + Mockito | One service class at a time, with repositories replaced by mocks | `backend/src/test/java/rw/ac/auca/library/service` |
| Integration | Spring Boot Test + MockMvc + H2 | The real application: HTTP, security (JWT and roles), validation, services, JPA and a database | `backend/src/test/java/rw/ac/auca/library/integration` |

Techniques used:

- **Black-box:** equivalence classes and boundary values (for example returned before / on / after the due date; 0 copies vs 1 copy; duplicate vs new ISBN).
- **White-box:** every branch of the business rules in the services (approve, reject, return, fine, reservation queue) has a test for the success path and each failure path.
- **Role-based (security) testing:** each protected action is tried as a student, librarian, administrator and anonymous user.
- **State testing:** borrowing request (PENDING to APPROVED/REJECTED), loan (ACTIVE to RETURNED), fine (UNPAID to PAID), reservation (WAITING to READY to FULFILLED/CANCELLED).

### Test isolation
Integration tests use the `test` profile (`src/test/resources/application-test.properties`): an **in-memory H2 database** (PostgreSQL mode) that is created and destroyed on every run. Each test also runs in a transaction that is rolled back. **Your real PostgreSQL database is never read or changed by tests**, and `DB_PASSWORD` is not needed.
Unit tests use a fixed clock (10 March 2026) so due dates and fines are predictable.

## 2. Unit testing approach

Each service has a test class. Repositories are mocked, the service is created with the real constructor, and the test checks the returned value and the side effects (saved objects, stock changes, notifications sent).

| Class | Focus |
|-------|-------|
| `AuthServiceTest` | register (student only, BCrypt hash, duplicates), login (success, wrong password, unknown email, inactive account) |
| `UserServiceTest` | profile update, password change, admin create user, role change, activate/deactivate, self-protection |
| `BookServiceTest` | add, update (copy counts), soft delete, search pattern, available filter |
| `CategoryServiceTest` | create, duplicate, update, delete (empty vs not empty) |
| `BorrowingRequestServiceTest` | create request, approve (stock, due date, loan period), reject, role checks, last-copy case |
| `BorrowingServiceTest` | return on time, late return fine, configured rate, boundary on due date, double return, future / past dates, privacy |
| `FineCalculatorTest` | pure fine arithmetic and boundaries |
| `FineServiceTest` | record payment, duplicate payment, role check |
| `ReservationServiceTest` | reserve, available book, duplicates, cancel (own / other), promote next in queue |
| `ReportServiceTest` | statistics from repository counts, borrowing report dates, overdue, inventory totals |
| `JwtServiceTest` | token round-trip, tampering, wrong secret, expiry, short secret |

## 3. Integration testing approach

All classes extend `IntegrationTestBase`, which starts the whole application, creates users directly in the test database, logs in through `/api/auth/login` to get a real JWT, and calls the endpoints with MockMvc.

| Class | Feature |
|-------|---------|
| `AuthAndUserIntegrationTest` | FR-01: registration, login, logout, profile, roles, admin user management |
| `CatalogIntegrationTest` | FR-02 and FR-03: books, search, categories, soft delete |
| `BorrowingFlowIntegrationTest` | FR-04: request, approve, reject, loan period, privacy |
| `ReturnsFinesIntegrationTest` | FR-05: returns, overdue list, fines, payments |
| `ReservationIntegrationTest` | FR-06: reservations, queue, notifications |
| `ReportsIntegrationTest` | FR-07: statistics and reports match real records |
| `ApplicationContextTest` | the application starts with the test database |

## 4. How to run the tests

```cmd
cd auca-library-management-system\backend
mvn test
```

Run one class: `mvn test -Dtest=BorrowingServiceTest`
Reports appear in `backend\target\surefire-reports`.

## 5. Requirements to tests mapping

Test names are in the `@DisplayName` text of each test. "Unit" classes are in `service/`, "Integration" classes in `integration/`.

| REQ | Requirement | Unit tests | Integration tests |
|-----|-------------|------------|-------------------|
| REQ-01 | Register | `AuthServiceTest` (register_*) | `AuthAndUserIntegrationTest` (register_andLogin, register_cannotChooseRole, register_duplicate, register_validation) |
| REQ-02 | Log in | `AuthServiceTest` (login_*), `JwtServiceTest` | `AuthAndUserIntegrationTest` (register_andLogin, login_wrongPassword, protectedEndpoint_withoutToken, deactivatedUser_isLockedOut) |
| REQ-03 | Log out | n/a (client discards token) | `AuthAndUserIntegrationTest` (logout) |
| REQ-04 | Update profile | `UserServiceTest` (updateProfile, changePassword_*) | `AuthAndUserIntegrationTest` (profile) |
| REQ-05 | Student borrowing history | `BorrowingServiceTest` (getForUser_otherStudent_forbidden) | `BorrowingFlowIntegrationTest` (approve, privacy) |
| REQ-06 | Add book | `BookServiceTest` (create_*) | `CatalogIntegrationTest` (addBook, duplicateIsbn, student_cannotAddBook) |
| REQ-07 | Update book | `BookServiceTest` (update_*) | `CatalogIntegrationTest` (updateBook) |
| REQ-08 | Remove book | `BookServiceTest` (delete_*) | `CatalogIntegrationTest` (removeBook) |
| REQ-09 | Search by title/author/ISBN | `BookServiceTest` (search_usesLowerCasePattern) | `CatalogIntegrationTest` (searchBooks) |
| REQ-10 | Show available books | `BookServiceTest` (search_availableOnly) | `CatalogIntegrationTest` (searchBooks) |
| REQ-11 | Add category | `CategoryServiceTest` (create, create_duplicate) | `CatalogIntegrationTest` (categoryCrud) |
| REQ-12 | Update category | `CategoryServiceTest` (update) | `CatalogIntegrationTest` (categoryCrud) |
| REQ-13 | Remove category | `CategoryServiceTest` (delete_*) | `CatalogIntegrationTest` (categoryCrud, deleteCategoryWithBooks) |
| REQ-14 | Books of a category | `CategoryServiceTest` | `CatalogIntegrationTest` (booksInCategory) |
| REQ-15 | Submit borrowing request | `BorrowingRequestServiceTest` (create_*) | `BorrowingFlowIntegrationTest` (studentRequests, librarianCannotRequest, duplicateRequest) |
| REQ-16 | Approve request | `BorrowingRequestServiceTest` (approve_*) | `BorrowingFlowIntegrationTest` (approve, studentCannotApprove, adminCanApprove, approveTwice, noCopiesLeft) |
| REQ-17 | Reject request | `BorrowingRequestServiceTest` (reject_*) | `BorrowingFlowIntegrationTest` (reject) |
| REQ-18 | Calculate expected return date | `BorrowingRequestServiceTest` (approve_success, approve_usesConfiguredLoanDays) | `BorrowingFlowIntegrationTest` (approve, adminChangesLoanPeriod) |
| REQ-19 | View borrowing records | `BorrowingServiceTest` | `BorrowingFlowIntegrationTest` (approve, privacy, librarianListsPending) |
| REQ-20 | Record returns | `BorrowingServiceTest` (return_*) | `ReturnsFinesIntegrationTest` (returnOnTime, doubleReturn, studentCannotReturn) |
| REQ-21 | Update availability on return | `BorrowingServiceTest` (return_onTime) | `ReturnsFinesIntegrationTest` (returnOnTime, doubleReturn) |
| REQ-22 | Identify overdue books | `BorrowingServiceTest` (listOverdue) | `ReturnsFinesIntegrationTest` (overdueList), `ReportsIntegrationTest` (overdueReport) |
| REQ-23 | Calculate fines | `FineCalculatorTest`, `BorrowingServiceTest` (return_late_*, return_onDueDate_noFine) | `ReturnsFinesIntegrationTest` (lateReturn_createsFine, fineUsesConfiguredRate) |
| REQ-24 | Record fine payment | `FineServiceTest` | `ReturnsFinesIntegrationTest` (payFine, studentCannotPay) |
| REQ-25 | Reserve unavailable book | `ReservationServiceTest` (create_*) | `ReservationIntegrationTest` (reserve, reserveAvailableBook, duplicateReservation) |
| REQ-26 | Cancel reservation | `ReservationServiceTest` (cancel_*) | `ReservationIntegrationTest` (cancel) |
| REQ-27 | View reservations | `ReservationServiceTest` | `ReservationIntegrationTest` (reserve) |
| REQ-28 | Notify when available | `ReservationServiceTest` (promoteNext_*) | `ReservationIntegrationTest` (returnNotifiesFirstInQueue, markNotificationRead) |
| REQ-29 | Borrowing report | `ReportServiceTest` (borrowingReport_*) | `ReportsIntegrationTest` (borrowingReport) |
| REQ-30 | Overdue report | `ReportServiceTest` (overdueReport) | `ReportsIntegrationTest` (overdueReport) |
| REQ-31 | Inventory report | `ReportServiceTest` (inventoryReport) | `ReportsIntegrationTest` (inventoryReport) |
| REQ-32 | General statistics | `ReportServiceTest` (stats) | `ReportsIntegrationTest` (stats, studentForbidden) |

## 6. Business rules to tests

| Rule | Where it is tested |
|------|--------------------|
| 1 Only students request | `BorrowingRequestServiceTest.create_nonStudent_forbidden`, `BorrowingFlowIntegrationTest.librarianCannotRequest` |
| 2 Only staff approve/reject | `approve_student_forbidden`, `reject_student_forbidden`, `studentCannotApprove` |
| 3 No borrowing without copies | `create_noCopies`, `approve_noCopiesLeft`, `noCopiesLeft` |
| 4 Approval decreases copies | `approve_success`, `approve` |
| 5 Return increases copies | `return_onTime`, `returnOnTime` |
| 6 No double return | `return_twice_rejected`, `doubleReturn` |
| 7 Fine only when late | `return_onTime`, `return_onDueDate_noFine`, `FineCalculatorTest` |
| 8 Configured daily rate | `return_late_usesConfiguredRate`, `fineUsesConfiguredRate` |
| 9 Students cancel own reservations | `cancel_own`, `cancel` |
| 10 No access to others' records | `getForUser_otherStudent_forbidden`, `privacy`, `cancel_otherStudent` |
| 11 Reservation tied to right student and book | `create_success`, `reserve` |
| 12 History preserved | `delete_isSoftDelete`, `removeBook` |
| 13 Reports use real data | `ReportsIntegrationTest` (expected numbers come from rows created in the test) |
| 14 Role-based protection | `student_cannotAccessAdmin`, `librarian_cannotAccessAdmin`, `studentForbidden`, `student_cannotAddBook` |

## 7. Results

Fill the "Actual result" column after running `mvn test`. Do not mark a test as passed unless it ran.

| Group | Tests | Expected | Actual result |
|-------|-------|----------|---------------|
| Unit tests (`service`) | see surefire report | all pass | Not yet run |
| Integration tests (`integration`) | see surefire report | all pass | Not yet run |

Each individual test has the expected result in its `@DisplayName` and assertions (for example, "late return creates an UNPAID fine = days late x daily rate"). If a test fails, copy the failure from `target\surefire-reports` and we fix it together.

## 8. Known limits

- The frontend has no automated tests (checked by building it and by the manual walk-through in the README).
- Tests were not executed in the authoring environment (see the note at the top).
- Concurrency (two librarians approving the last copy at once) is protected by a database row lock, but is not covered by an automated multi-thread test.
