# Milestone 1 — Frontend, Java Backend, and SQL Server Integration

**Project:** Library Management System  
**Date:** November 18, 2026  
**Status:** Completed and verified locally for **read-only catalog functionality**  
**Next milestone:** Book-management write operations (Add/Edit/Delete), with proper access controls

## Summary

We combined the team's HTML/CSS/JavaScript website with the Java/Maven backend and the existing SQL Server database. The integration was verified after resolving issues with Maven, Java syntax, JDBC driver loading, SQL Server installation, certificate trust, database restoration, port conflicts, SQL Server Browser, and TCP/IP configuration.

The local website now establishes a SQL Server connection and displays real database-backed books in the catalog. The application is **not fully complete**: administrative changes, accounts, checkouts, and returns still require API integration and testing.

## Architecture

```text
Browser (HTML, CSS, JavaScript)
         |
         | GET /api/books
         v
Java HTTP server: com.librarymanagement.web.LibraryWebServer
         |
         v
BookService / GenreService / BookCopyService
         |
         v
Repositories -> Microsoft SQL Server JDBC -> SQLEXPRESS
         |
         v
LibraryManagementSystem database
```

The Java HTTP server also provides `GET /api/health` for database connectivity checks. The server listens only on the local loopback address (`127.0.0.1`) in this integration stage.

## Verification evidence

| Check | Outcome | Status |
| --- | --- | --- |
| SSMS connection | Connected to `localhost\SQLEXPRESS` | Passed |
| Database restore | `LibraryManagementSystem` restored from the group's `.bak` file | Passed |
| SQL query | Query returned actual book records | Passed |
| Java database health | `/api/health` returned `{"status":"ok","database":"connected"}` | Passed |
| Browser catalog | `/catalog.html` displayed actual book records | Passed |
| Direct `/api/books` inspection | API exists and supplies catalog data; direct standalone browser result was not separately confirmed | Not separately recorded |

**Tested URLs:**

- `http://localhost:8080/api/health`
- `http://localhost:8080/api/books`
- `http://localhost:8080/catalog.html`

## Errors encountered and troubleshooting

| # | Error / symptom | Troubleshooting and resolution |
| --- | --- | --- |
| 1 | Maven could not locate the project | Changed into `C:\projects\Library_Management_Web_Stage1` (the folder containing `pom.xml`). |
| 2 | Java compilation failure | Corrected an extra closing brace in `DatabaseConnection.java`; `mvn clean compile` then succeeded. |
| 3 | `No suitable driver found` | Explicitly loaded `com.microsoft.sqlserver.jdbc.SQLServerDriver` in `DatabaseConnection.getConnection()`. |
| 4 | `SQLEXPRESS` service was not installed | Installed SQL Server 2025 Express with the `SQLEXPRESS` instance and installed SSMS. |
| 5 | `The certificate chain was issued by an authority that is not trusted` | Enabled **Trust server certificate** in the local SSMS connection settings. |
| 6 | Missing local project database | Restored `LibraryManagementSystem.bak` through **SSMS > Databases > Restore Database > Device**; confirmed book records with a SQL query. |
| 7 | `java.net.BindException: Address already in use: bind` | Checked whether port 8080 still had a listener. After the old listener was no longer present, the Java server was started again. |
| 8 | `SocketTimeoutException: Receive timed out` while resolving `localhost\SQLEXPRESS` | Found SQL Server Browser stopped/disabled; enabled and started the SQL Server Browser service. |
| 9 | `The server sqlexpress is not configured to listen with TCP/IP` | Enabled **TCP/IP** under **SQL Server Network Configuration > Protocols for SQLEXPRESS**, then restarted **SQL Server (SQLEXPRESS)**. |
| 10 | Health check initially showed `database: unavailable` | Retested after network configuration changes; health check returned `database: connected` and the catalog displayed books. |

## Reproducing the working setup on Windows

1. Use the **integrated Stage 1 project**, not the older root Maven/SQLite starter.
2. Install JDK 21, Maven, SQL Server Express and SQL Server Management Studio.
3. Restore the group's `LibraryManagementSystem.bak` as the database named `LibraryManagementSystem`.
4. Ensure the `SQLEXPRESS` TCP/IP protocol is enabled and SQL Server Browser is running. Restart the SQL Server service after changing protocols.
5. Open the integrated project root in VS Code and run:

   ```powershell
   mvn clean compile
   $env:PATH = "$(Get-Location)\native;$env:PATH"
   mvn exec:java
   ```

6. Verify the health check and live catalog using the URLs above.

> **Local authentication note:** The current setup uses SQL Server Windows integrated authentication. Each teammate may need to configure the compatible Microsoft JDBC native authentication library locally. Never commit connection strings with credentials or passwords.

## Known limitations and risks

- Only read-only book retrieval is verified. Admin book CRUD, member management, login, account management, and checkout/return flows are not integrated yet.
- Some frontend screens still rely on `localStorage` or demo behavior. Those updates do **not** necessarily change SQL Server records.
- Authentication, authorization, validation, CSRF protections, and full regression testing are incomplete. Do not publicly deploy this integration stage.
- `trustServerCertificate=true` is acceptable for the local class-project configuration, but a real deployment requires an appropriate trusted certificate strategy.
- Availability and quantities are based on `BookCopy` records, not a new `copies` field in the `Book` table.
- The original repository ZIP contains a **different SQLite-based Maven project at the root** and a nested SQL Server backend ZIP. Replacing the root `pom.xml` is therefore a deliberate architecture change that the group should review before merging.

## Next steps

1. Add authenticated/authorized server-side book create/update/delete endpoints.
2. Connect `manage-books.js` to those endpoints; remove or replace its demo/localStorage update path.
3. Verify that book changes persist in the database after browser refresh.
4. Integrate members and borrowing/returns against their related database records.
5. Add negative tests, authorization checks, error handling, and end-to-end regression tests.

## GitHub handoff recommendation

Commit this document at `docs/MILESTONE_1_INTEGRATION_PROGRESS.md` on a branch such as `integration/stage1-readonly`. Include the tested integrated `pom.xml` and Java/frontend source files in a separate, reviewed change on the same branch. **Do not overwrite `.git`, force-push, or add a second copy of the database backup.** Do not claim this milestone implements administrative CRUD or loan management.

**Evidence basis:** Local integration files and troubleshooting outcomes verified during the November 18, 2026 work session; direct full-app regression testing and independent teammate-environment testing have not yet been completed.
