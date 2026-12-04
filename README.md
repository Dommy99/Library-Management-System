# Library Management System

## Project Overview

The Library Management System is a three-person collaborative software development project designed to manage library books, members, and borrowing transactions.

The application provides separate interfaces for library members and administrators. It uses a Java backend, Microsoft SQL Server database, and a web-based frontend.

## Technology Stack

- Backend: Java 21
- Frontend: HTML, CSS, JavaScript
- Database: Microsoft SQL Server
- Database Connectivity: JDBC
- Build Tool: Apache Maven
- Authentication: BCrypt password hashing
- Data Format: JSON
- Development Environment: IntelliJ IDEA
- Version Control: Git and GitHub

## Features

### Member Features

- Create a library account
- Log in and log out
- Browse the book catalog
- Search books by title, author, or ISBN
- View book details and availability
- Borrow available books
- View currently borrowed books
- Renew borrowed books
- Return borrowed books
- View borrowing history
- View account information

### Administrator Features

- Administrator login
- View dashboard statistics
- Monitor library borrowing activity
- View overdue loans
- View recent transactions
- Add books
- Edit book information
- Delete books
- Search and filter books
- View registered members
- Add new members
- Edit member information
- Activate and deactivate members
- Suspend member accounts
- View individual member borrowing histories

## Borrowing Rules

- Members may borrow up to four books simultaneously.
- Standard borrowing periods are 21 days.
- Books may be renewed up to two times.
- Only available book copies may be borrowed.
- Inactive memberships cannot borrow books.

## Project Structure

- `src/main/java/com/librarymanagement/` - Java application source code
- `src/main/resources/public/` - HTML pages, CSS stylesheets, and JavaScript
- `database/` - Database-related files
- `docs/` - Project documentation
- `pom.xml` - Maven project configuration

## Requirements

Before running the application, install:

1. Java Development Kit (JDK) 21
2. Apache Maven
3. Microsoft SQL Server
4. Git (optional)

Docker may be used to run Microsoft SQL Server locally.

## Database Configuration

The application requires a Microsoft SQL Server database named:

`LibraryManagementSystem`

The JDBC connection is configured using the `LIBRARY_DB_URL` environment variable.

Example:

```bash
export LIBRARY_DB_URL='jdbc:sqlserver://localhost:1433;databaseName=LibraryManagementSystem;user=sa;password=YOUR_PASSWORD;encrypt=true;trustServerCertificate=true;'
```

Replace `YOUR_PASSWORD` with the password for your SQL Server instance.

The database must contain the required application tables and data before starting the application.

Note: `database/schema.sql` contains the current Microsoft SQL Server schema. Run it before `database/seed.sql` when initializing a new database.

## Running the Application

### 1. Start SQL Server

Ensure Microsoft SQL Server is running and the database is accessible.

### 2. Configure the Database Connection

Set the `LIBRARY_DB_URL` environment variable in your terminal.

### 3. Compile the Project

```bash
mvn clean compile
```

### 4. Start the Application

```bash
mvn exec:java
```

### 5. Open the Application

Visit:

http://localhost:8080/index.html

### 6. Verify Database Connectivity

Visit:

http://localhost:8080/api/health

A successful response should indicate that the application is connected to the database.

## Quick Setup (Windows and macOS)

Requirements: Java 21, Maven, Docker Desktop, and Git.

1. Clone the repository and open the project directory.
2. Start Docker Desktop.
3. Run: docker compose up -d
4. Initialize the database using the instructions below.
5. Configure LIBRARY_DB_URL.
6. Run: mvn clean compile
7. Run: mvn exec:java
8. Open the application at localhost:8080/index.html.

### Initialize the Database

On macOS, run:

    ./scripts/init-database.sh

On Windows, open Git Bash and run:

    bash scripts/init-database.sh

The script creates the database, tables, and sample records.
It will not overwrite an existing database.

### Database Connection

macOS Terminal:

    export LIBRARY_DB_URL="jdbc:sqlserver://localhost:1433;databaseName=LibraryManagementSystem;user=sa;password=LibraryTest123!;encrypt=true;trustServerCertificate=true;"

Windows PowerShell:

    $env:LIBRARY_DB_URL = "jdbc:sqlserver://localhost:1433;databaseName=LibraryManagementSystem;user=sa;password=LibraryTest123!;encrypt=true;trustServerCertificate=true;"

Set the variable in the same terminal used to launch Maven.

### Demo Accounts

Administrator:
Email: libraryadmin@testlibrary.com
Password: LibraryAdmin2026!

Member:
Email: jordantaylor@testlibrary.com
Password: TestMember2026!

These credentials are for local development only.

---

## Application Pages

### Member Pages

- `index.html` - Login
- `signup.html` - Registration
- `dashboard.html` - Member dashboard
- `catalog.html` - Book catalog
- `book-details.html` - Book details
- `borrowed.html` - Borrowed books
- `account.html` - Member account

### Administrator Pages

- `admin.html` - Administrator dashboard
- `manage-books.html` - Book management
- `manage-members.html` - Member management

## Testing

The application has been compiled successfully using Maven.

Command:

```bash
mvn clean test
```

The current project does not include automated test cases. Functionality has been evaluated through manual testing.

## Version Control

The project uses Git and GitHub for collaborative development.

Development branches include:

- `main`
- `frontend`
- `backend`
- `database`

## Project Status

The core member and administrator functionality has been implemented.

Final integration, testing, and submission preparation remain.

## Team

Dominique Akers
Jaimie Sigler
Natasha Humphrey 
