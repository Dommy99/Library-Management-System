-- Library Management System
-- Sample data for a fresh SQL Server installation.
-- Run once after schema.sql.

SET QUOTED_IDENTIFIER ON;
GO

INSERT INTO dbo.Role (roleID, roleName, roleDescription)
VALUES
(1, 'Member', 'Library member account'),
(2, 'Employee', 'Library staff account'),
(3, 'Admin', 'Library system administrator account');

INSERT INTO dbo.Genre (genreID, genreName)
VALUES
('G1', 'Children''s Literature'),
('G2', 'Fantasy'),
('G3', 'Fiction'),
('G4', 'Horror'),
('G5', 'Memoir'),
('G6', 'Science'),
('G7', 'Self-Help'),
('G8', 'Thriller');

INSERT INTO dbo.Book (bookID, title, author, ISBN, genreID)
VALUES
('B1', 'The Great Gatsby', 'F. Scott Fitzgerald', '9780743273565', 'G3'),
('B2', 'Tuesdays with Morrie', 'Mitch Albom', '9780385484510', 'G5'),
('B3', 'A Brief History of Time', 'Stephen Hawking', '9780553053401', 'G6'),
('B4', 'The Hobbit', 'J.R.R. Tolkien', '9780547928227', 'G2'),
('B5', 'The Housemaid', 'Freida McFadden', '9781538742570', 'G8'),
('B6', 'Atomic Habits', 'James Clear', '9780735211292', 'G7'),
('B7', 'A Tale of Two Cities', 'Charles Dickens', '9780451530578', 'G3'),
('B8', 'Welcome to Dead House', 'R.L. Stine', '9780590453653', 'G4'),
('B9', 'Green Eggs and Ham', 'Dr. Seuss', '9780394800165', 'G1'),
('B10', 'The Catcher in the Rye', 'J.D. Salinger', '978-0316769488', 'G3');

INSERT INTO dbo.BookCopy
(bookCopyID, bookID, barcode, availabilityStatus)
VALUES
('BC1', 'B1', 'TEST-9780743273565-01', 'Available'),
('BC2', 'B1', 'TEST-9780743273565-02', 'Available'),
('BC3', 'B2', 'TEST-9780385484510-01', 'Available'),
('BC4', 'B2', 'TEST-9780385484510-02', 'Available'),
('BC5', 'B3', 'TEST-9780553053401-01', 'Available'),
('BC6', 'B3', 'TEST-9780553053401-02', 'Available'),
('BC7', 'B4', 'TEST-9780547928227-01', 'Available'),
('BC8', 'B4', 'TEST-9780547928227-02', 'Available'),
('BC9', 'B5', 'TEST-9781538742570-01', 'Available'),
('BC10', 'B5', 'TEST-9781538742570-02', 'Available'),
('BC11', 'B6', 'TEST-9780735211292-01', 'Available'),
('BC12', 'B6', 'TEST-9780735211292-02', 'Available'),
('BC13', 'B7', 'TEST-9780451530578-01', 'Available'),
('BC14', 'B7', 'TEST-9780451530578-02', 'Available'),
('BC15', 'B8', 'TEST-9780590453653-01', 'Available'),
('BC16', 'B8', 'TEST-9780590453653-02', 'Available'),
('BC17', 'B9', 'TEST-9780394800165-01', 'Available'),
('BC18', 'B9', 'TEST-9780394800165-02', 'Available');

-- Advance sequences past the explicitly inserted sample IDs.
ALTER SEQUENCE dbo.Seq_GenreID RESTART WITH 9;
ALTER SEQUENCE dbo.Seq_BookID RESTART WITH 11;
ALTER SEQUENCE dbo.Seq_BookCopyID RESTART WITH 19;
GO

-- Demo accounts
-- Passwords are BCrypt hashed.
-- Admin: LibraryAdmin2026!
-- Member: TestMember2026!

INSERT INTO dbo.LibraryUser
(userID, userName, firstName, lastName, email, passwordHash, roleID)
VALUES
(
    'U1',
    'libraryadmin@testlibrary.com',
    'Library',
    'Admin',
    'libraryadmin@testlibrary.com',
    '$2a$10$B5Er22r5WdtzNj3Qo17QkO.YFtYq5W/RzdodTxqb9vrTz2o385JnC',
    3
),
(
    'U2',
    'jordantaylor@testlibrary.com',
    'Jordan',
    'Taylor',
    'jordantaylor@testlibrary.com',
    '$2a$10$qym1pFPUyhYbCybF5ukWo.QpsPxy3t8bC9YWxjjjePBhgnG98psd6',
    1
);

INSERT INTO dbo.Member
(memberID, userID, maxBooksAllowed)
VALUES
('M1', 'U1', 4),
('M2', 'U2', 4);

-- Advance sequences to avoid duplicate IDs.
ALTER SEQUENCE dbo.Seq_UserID RESTART WITH 7;
ALTER SEQUENCE dbo.Seq_MemberID RESTART WITH 3;
GO

-- Administrator staff record
INSERT INTO dbo.Employee
(employeeID, userID, position, hireDate, employeeStatus)
VALUES
('E3', 'U1', 'Library Administrator', CAST(GETDATE() AS DATE), 'Active');

ALTER SEQUENCE dbo.Seq_EmployeeID RESTART WITH 4;
GO
