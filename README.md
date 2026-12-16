# AUCA Library Management System

A full-stack web application for the Adventist University of Central Africa (AUCA) library.
Course project for **Software Testing Techniques** by ISHIMWE KUNDA Arsene (Student ID 28244).

```
React (Vite)  --REST/JSON-->  Spring Boot (Java 21)  --JPA-->  PostgreSQL
http://localhost:5173         http://localhost:8080            localhost:5432
```

## What it does

| Role | Can do |
|------|--------|
| Student | Register, log in, edit profile, search books, request to borrow, see due dates, history, overdue books and fines, reserve unavailable books, cancel reservations, read notifications |
| Librarian | Manage books and categories, approve/reject requests, record returns, calculate fines, record fine payments, manage reservations, run borrowing / overdue / inventory reports |
| Administrator | Everything a librarian does, plus: create librarians/admins, manage users and roles, set the loan period and the fine per day, see system statistics |

All 32 requirements (REQ-01 to REQ-32) are implemented. See the mapping table in `TESTING.md`.

## 1. Install the software (Windows)

| Tool | Version | Check in CMD |
|------|---------|--------------|
| JDK | 21 | `java -version` |
| Apache Maven | 3.9+ | `mvn -version` |
| Node.js (includes npm) | 20 or newer | `node -v` and `npm -v` |
| PostgreSQL + pgAdmin | 14 or newer | open pgAdmin |
| VS Code or IntelliJ IDEA | any | |

## 2. Create the database

In pgAdmin: right-click **Databases > Create > Database**, name it `auca_library`.
Or open the Query Tool and run:

```sql
CREATE DATABASE auca_library;
```

You do not create tables. The backend creates them on first start and never drops your data.

## 3. Configure the passwords (environment variables)

Passwords are **not** stored in the code. Open CMD and run (use your own values):

```cmd
set DB_PASSWORD=your-postgres-password
set JWT_SECRET=any-long-random-text-of-at-least-32-characters
```

Optional settings (defaults in brackets): `DB_USERNAME` (postgres), `DB_HOST` (localhost), `DB_PORT` (5432), `DB_NAME` (auca_library).
`set` only lasts for that CMD window, so run the backend from the same window.
A ready-to-edit example is in `docs\set-env-example.cmd`.

## 4. Run the backend

```cmd
cd auca-library-management-system\backend
mvn spring-boot:run
```

A Maven wrapper (`mvnw.cmd`) is also included and downloads Maven by itself, so `mvnw.cmd spring-boot:run` should work too. It could not be tested while writing this project, so use `mvn` if it gives trouble.

Wait for `Started AucaLibraryApplication`. The API is at http://localhost:8080.
On the first start the backend inserts sample categories, books and three demo accounts (only when the tables are empty).

## 5. Run the frontend

Open a **second** CMD window:

```cmd
cd auca-library-management-system\frontend
npm install
npm run dev
```

Open http://localhost:5173 in your browser.
If your backend runs somewhere else, copy `.env.example` to `.env.local` and change `VITE_API_URL`.

## 6. Demo accounts (development only)

| Role | Email | Password |
|------|-------|----------|
| Administrator | admin@auca.ac.rw | Admin@12345 |
| Librarian | librarian@auca.ac.rw | Librarian@12345 |
| Student | student@auca.ac.rw | Student@12345 |

**Change these passwords (Profile page) or switch off seeding (`app.seed.enabled=false`) before any real use.**
The seeded book *Steps to Christ* has only ONE copy, so it is handy for testing reservations.

## 7. Try it: a quick walk-through

1. **Register:** click *Create account*, fill the form, log in. New accounts are always students.
2. **Borrow:** as the student, open *Browse books*, pick a book, click *Request to borrow*.
3. **Approve:** log out, log in as the librarian, open *Borrowing requests*, click *Approve*. The due date is today + 14 days. Available copies drop by one.
4. **Reserve:** request *Steps to Christ* as the student and have the librarian approve it. Register a second student and *Reserve* the same book.
5. **Return:** as the librarian open *Return management*, click *Record return*. The second student gets a notification and sees the reservation as *Ready*.
6. **Fine:** a fine appears only when a book comes back after its due date, and the return date can never be in the future. To test it without waiting two weeks, approve a request, then in pgAdmin run this (change the id to your loan id) to push the loan into the past, and record the return as the librarian:
   ```sql
   UPDATE borrowings SET borrow_date = CURRENT_DATE - 20, due_date = CURRENT_DATE - 6 WHERE id = 1;
   ```
   The return then creates a fine of 6 days x 500 RWF = 3,000 RWF. The librarian records the payment under *Fine management*. (The automated tests build late loans the same way.)
7. **Rules:** the administrator changes the loan period and fine per day under *System statistics*.

## 8. Run the tests

```cmd
cd auca-library-management-system\backend
mvn test
```

Tests use an in-memory H2 database, so your PostgreSQL data is never touched and you do not need `DB_PASSWORD` for them. Details are in `TESTING.md`.

## 9. Project structure

```
auca-library-management-system/
  backend/            Spring Boot API
    src/main/java/rw/ac/auca/library/
      config/ controller/ service/ repository/ entity/ dto/ security/ exception/ util/
    src/test/java/...   unit tests (service/) and integration tests (integration/)
  frontend/           React app
    src/components/ pages/ services/ contexts/ routes/ hooks/ styles/
  docs/               SQL and example settings
  README.md  TESTING.md  .gitignore
```

## 10. Main API endpoints

| Area | Endpoints |
|------|-----------|
| Auth | `POST /api/auth/register`, `/login`, `/logout` |
| Profile | `GET/PUT /api/users/me`, `PUT /api/users/me/password` |
| Books (read is public) | `GET /api/books?q=&categoryId=&availableOnly=`, `GET /api/books/{id}`, `POST/PUT/DELETE` (staff) |
| Categories | `GET /api/categories`, `GET /api/categories/{id}/books`, `POST/PUT/DELETE` (staff) |
| Borrowing | `POST /api/borrowing-requests`, `GET .../my`, `POST .../{id}/approve`, `.../reject`; `GET /api/borrowings/my`, `/overdue`; `POST /api/borrowings/{id}/return` |
| Fines | `GET /api/fines/my`, `GET /api/fines`, `POST /api/fines/{id}/pay` |
| Reservations | `POST /api/reservations`, `GET .../my`, `POST .../{id}/cancel` |
| Notifications | `GET /api/notifications`, `/unread-count`, `POST .../{id}/read`, `/read-all` |
| Reports | `GET /api/reports/stats`, `/borrowing?from=&to=`, `/overdue`, `/inventory` |
| Admin | `GET/POST /api/admin/users`, `PUT .../{id}/role`, `PUT .../{id}/active`, `GET/PUT /api/settings` |

## 11. Design decisions worth knowing

- **Inventory:** each book stores `totalCopies` and `availableCopies`. Approval decreases it and a return increases it inside one database transaction, with the book row locked so the last copy cannot be given to two students.
- **History is kept:** removing a book only sets `active = false` (soft delete). A book with copies still out cannot be removed. A category that has books cannot be deleted.
- **Fines:** days late x the daily rate (default 500 RWF, set by the administrator). A fine is created only when a book comes back late. A unique database constraint stops a fine being paid twice.
- **Reservations:** only for books with no available copy. The oldest waiting reservation becomes *Ready* and the student is notified when a copy returns.
- **Security:** BCrypt passwords, JWT tokens, role checks on every endpoint, public registration always creates a student, and a deactivated account loses access immediately.
- **Logout** forgets the token in the browser. JWTs are stateless, so the token itself stays valid until it expires (2 hours).

## 12. Troubleshooting

| Problem | Fix |
|---------|-----|
| `Could not resolve placeholder 'DB_PASSWORD'` | You did not set the variable in this CMD window. Run the `set` commands from step 3 first. |
| `password authentication failed for user "postgres"` | `DB_PASSWORD` is wrong. |
| `database "auca_library" does not exist` | Create it (step 2). |
| `Connection refused` to port 5432 | PostgreSQL is not running. Start the *postgresql* service. |
| `JWT_SECRET must be at least 32 characters` | Use a longer secret. |
| `Port 8080 is already in use` | Close the other program, or run with `mvn spring-boot:run -Dspring-boot.run.arguments=--server.port=8081` and set `VITE_API_URL=http://localhost:8081/api` in `frontend\.env.local`. |
| Frontend shows "Cannot reach the server" | The backend is not running, or CORS origin differs. The backend allows `http://localhost:5173`. |
| `release version 21 not supported` | Your JDK is older than 21. Install JDK 21 and make sure `JAVA_HOME` points to it. |
| `npm` is not recognised | Install Node.js and open a new CMD window. |
| Seed accounts missing | Seeding only runs on empty tables. Create accounts as the admin instead. |
"# AUCA-LIBRARY-MANAGEMENT" 
