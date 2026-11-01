# Library Management System

Three-person collaborative class project. This is a **starter scaffold**, not a finished library application.

## Stack
- Frontend: HTML, CSS, vanilla JavaScript (no framework required)
- Backend: Java 17 built-in HTTP server
- Database: SQLite using JDBC
- Build tool: Maven

CSS styles pages; HTML provides the markup and JavaScript handles interaction.

## Run locally
Install JDK 17+ and Maven, then run from the repository root:

```bash
mvn compile exec:java
```

Open **http://localhost:8080**. Test **http://localhost:8080/api/health** to check the server.

The app creates `data/library.db` automatically. This local database is ignored by Git.

## Layout
- `src/main/java/com/library/` — Java server and database setup
- `src/main/resources/public/` — HTML, CSS, and JS frontend
- `database/schema.sql` — starter SQL schema for reference
- `docs/` — requirements, diagrams, wireframes
- `.github/` — collaboration guidance

## Current functionality
- Serves a starter dashboard page
- Responds to `/api/health`
- Creates starter `books`, `members`, and `loans` SQLite tables

**Not implemented:** authentication, catalog CRUD, searching, circulation workflows, validation, tests, and role permissions. Align entities and fields with the course ER diagram before building these features.

## Collaboration
Invite two collaborators in repository **Settings → Collaborators**. Each teammate should clone the repository and create a personal feature branch from `main`, then open a pull request for review. See `.github/CONTRIBUTING.md`.

## Team
- Member 1: TBD
- Member 2: TBD
- Member 3: TBD
