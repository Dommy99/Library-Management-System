SET QUOTED_IDENTIFIER ON;
GO

-- Library Management System
-- Microsoft SQL Server Database Schema
-- Run against a new, empty LibraryManagementSystem database.

CREATE SEQUENCE dbo.Seq_BookCopyID AS BIGINT START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE dbo.Seq_BookID AS BIGINT START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE dbo.Seq_BorrowTransactionID AS BIGINT START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE dbo.Seq_EmployeeID AS BIGINT START WITH 3 INCREMENT BY 1;
CREATE SEQUENCE dbo.Seq_FineID AS BIGINT START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE dbo.Seq_GenreID AS BIGINT START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE dbo.Seq_MemberID AS BIGINT START WITH 2 INCREMENT BY 1;
CREATE SEQUENCE dbo.Seq_RenewalID AS BIGINT START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE dbo.Seq_UserID AS BIGINT START WITH 6 INCREMENT BY 1;
GO

CREATE TABLE dbo.Role (
    roleID INT NOT NULL,
    roleName NVARCHAR(50) NOT NULL,
    roleDescription NVARCHAR(255),
    CONSTRAINT PK_Role PRIMARY KEY (roleID),
    CONSTRAINT UQ_Role_roleName UNIQUE (roleName)
);

CREATE TABLE dbo.Genre (
    genreName NVARCHAR(100) NOT NULL,
    genreID VARCHAR(20) NOT NULL
        CONSTRAINT DF_Genre_genreID
        DEFAULT ('G' + CONVERT(VARCHAR(20), NEXT VALUE FOR dbo.Seq_GenreID)),
    CONSTRAINT PK_Genre PRIMARY KEY (genreID),
    CONSTRAINT UQ_Genre_genreName UNIQUE (genreName)
);

CREATE TABLE dbo.LibraryUser (
    userName NVARCHAR(50) NOT NULL,
    firstName NVARCHAR(100) NOT NULL,
    lastName NVARCHAR(100) NOT NULL,
    email NVARCHAR(255) NOT NULL,
    phoneNumber NVARCHAR(25),
    passwordHash VARCHAR(255) NOT NULL,
    roleID INT NOT NULL,
    createdDate DATE NOT NULL
        CONSTRAINT DF_LibraryUser_createdDate DEFAULT (CONVERT(DATE, GETDATE())),
    accountStatus NVARCHAR(20) NOT NULL
        CONSTRAINT DF_LibraryUser_accountStatus DEFAULT ('Active'),
    userID VARCHAR(20) NOT NULL
        CONSTRAINT DF_LibraryUser_userID
        DEFAULT ('U' + CONVERT(VARCHAR(20), NEXT VALUE FOR dbo.Seq_UserID)),
    CONSTRAINT PK_LibraryUser PRIMARY KEY (userID),
    CONSTRAINT UQ_LibraryUser_email UNIQUE (email),
    CONSTRAINT UQ_LibraryUser_userName UNIQUE (userName),
    CONSTRAINT FK_LibraryUser_Role FOREIGN KEY (roleID) REFERENCES dbo.Role(roleID),
    CONSTRAINT CK_LibraryUser_accountStatus
        CHECK (accountStatus IN ('Active', 'Inactive'))
);

CREATE TABLE dbo.Book (
    title NVARCHAR(255) NOT NULL,
    author NVARCHAR(150) NOT NULL,
    ISBN VARCHAR(20) NOT NULL,
    bookID VARCHAR(20) NOT NULL
        CONSTRAINT DF_Book_bookID
        DEFAULT ('B' + CONVERT(VARCHAR(20), NEXT VALUE FOR dbo.Seq_BookID)),
    genreID VARCHAR(20) NOT NULL,
    CONSTRAINT PK_Book PRIMARY KEY (bookID),
    CONSTRAINT UQ_Book_ISBN UNIQUE (ISBN),
    CONSTRAINT FK_Book_Genre FOREIGN KEY (genreID) REFERENCES dbo.Genre(genreID)
);

CREATE TABLE dbo.BookCopy (
    barcode NVARCHAR(50) NOT NULL,
    availabilityStatus NVARCHAR(20) NOT NULL
        CONSTRAINT DF_BookCopy_availabilityStatus DEFAULT ('Available'),
    bookCopyID VARCHAR(20) NOT NULL
        CONSTRAINT DF_BookCopy_bookCopyID
        DEFAULT ('BC' + CONVERT(VARCHAR(20), NEXT VALUE FOR dbo.Seq_BookCopyID)),
    bookID VARCHAR(20) NOT NULL,
    CONSTRAINT PK_BookCopy PRIMARY KEY (bookCopyID),
    CONSTRAINT UQ_BookCopy_barcode UNIQUE (barcode),
    CONSTRAINT FK_BookCopy_Book FOREIGN KEY (bookID) REFERENCES dbo.Book(bookID),
    CONSTRAINT CK_BookCopy_availabilityStatus
        CHECK (availabilityStatus IN ('Available', 'Borrowed', 'Unavailable'))
);

CREATE TABLE dbo.Member (
    maxBooksAllowed INT NOT NULL,
    registrationDate DATE NOT NULL
        CONSTRAINT DF_Member_registrationDate DEFAULT (CONVERT(DATE, GETDATE())),
    membershipStatus NVARCHAR(20) NOT NULL
        CONSTRAINT DF_Member_membershipStatus DEFAULT ('Active'),
    memberID VARCHAR(20) NOT NULL
        CONSTRAINT DF_Member_memberID
        DEFAULT ('M' + CONVERT(VARCHAR(20), NEXT VALUE FOR dbo.Seq_MemberID)),
    userID VARCHAR(20) NOT NULL,
    CONSTRAINT PK_Member PRIMARY KEY (memberID),
    CONSTRAINT UQ_Member_userID UNIQUE (userID),
    CONSTRAINT FK_Member_LibraryUser FOREIGN KEY (userID) REFERENCES dbo.LibraryUser(userID),
    CONSTRAINT CK_Member_maxBooksAllowed CHECK (maxBooksAllowed >= 0),
    CONSTRAINT CK_Member_membershipStatus
        CHECK (membershipStatus IN ('Active', 'Inactive', 'Suspended'))
);

CREATE TABLE dbo.Employee (
    position NVARCHAR(100) NOT NULL,
    hireDate DATE NOT NULL,
    employeeID VARCHAR(20) NOT NULL
        CONSTRAINT DF_Employee_employeeID
        DEFAULT ('E' + CONVERT(VARCHAR(20), NEXT VALUE FOR dbo.Seq_EmployeeID)),
    userID VARCHAR(20) NOT NULL,
    employeeStatus NVARCHAR(10) NOT NULL
        CONSTRAINT DF_Employee_employeeStatus DEFAULT ('Active'),
    CONSTRAINT PK_Employee PRIMARY KEY (employeeID),
    CONSTRAINT UQ_Employee_userID UNIQUE (userID),
    CONSTRAINT FK_Employee_LibraryUser FOREIGN KEY (userID) REFERENCES dbo.LibraryUser(userID),
    CONSTRAINT CK_Employee_employeeStatus
        CHECK (employeeStatus IN ('Active', 'Inactive'))
);

CREATE TABLE dbo.BorrowTransaction (
    borrowDate DATE NOT NULL
        CONSTRAINT DF_BorrowTransaction_borrowDate DEFAULT (CONVERT(DATE, GETDATE())),
    dueDate DATE NOT NULL,
    returnDate DATE,
    renewalCount INT NOT NULL
        CONSTRAINT DF_BorrowTransaction_renewalCount DEFAULT (0),
    renewalsRemaining INT NOT NULL
        CONSTRAINT DF_BorrowTransaction_renewalsRemaining DEFAULT (2),
    transactionStatus NVARCHAR(20) NOT NULL
        CONSTRAINT DF_BorrowTransaction_transactionStatus DEFAULT ('Borrowed'),
    transactionID VARCHAR(20) NOT NULL
        CONSTRAINT DF_BorrowTransaction_transactionID
        DEFAULT ('BT' + CONVERT(VARCHAR(20), NEXT VALUE FOR dbo.Seq_BorrowTransactionID)),
    bookCopyID VARCHAR(20) NOT NULL,
    memberID VARCHAR(20) NOT NULL,
    CONSTRAINT PK_BorrowTransaction PRIMARY KEY (transactionID),
    CONSTRAINT FK_BorrowTransaction_BookCopy
        FOREIGN KEY (bookCopyID) REFERENCES dbo.BookCopy(bookCopyID),
    CONSTRAINT FK_BorrowTransaction_Member
        FOREIGN KEY (memberID) REFERENCES dbo.Member(memberID),
    CONSTRAINT CK_BorrowTransaction_dates
        CHECK (dueDate >= borrowDate AND (returnDate IS NULL OR returnDate >= borrowDate)),
    CONSTRAINT CK_BorrowTransaction_renewalCount
        CHECK (renewalCount BETWEEN 0 AND 2),
    CONSTRAINT CK_BorrowTransaction_renewalsRemaining
        CHECK (renewalsRemaining BETWEEN 0 AND 2),
    CONSTRAINT CK_BorrowTransaction_renewalTotal
        CHECK (renewalCount + renewalsRemaining = 2),
    CONSTRAINT CK_BorrowTransaction_status
        CHECK (transactionStatus IN ('Borrowed', 'Overdue', 'Returned'))
);

CREATE TABLE dbo.Fine (
    fineAmount DECIMAL(10,2) NOT NULL
        CONSTRAINT DF_Fine_fineAmount DEFAULT (0.00),
    daysOverdue INT NOT NULL
        CONSTRAINT DF_Fine_daysOverdue DEFAULT (0),
    dateCalculated DATE NOT NULL
        CONSTRAINT DF_Fine_dateCalculated DEFAULT (CONVERT(DATE, GETDATE())),
    datePaid DATE,
    fineStatus NVARCHAR(20) NOT NULL
        CONSTRAINT DF_Fine_fineStatus DEFAULT ('No Fine'),
    fineID VARCHAR(20) NOT NULL
        CONSTRAINT DF_Fine_fineID
        DEFAULT ('F' + CONVERT(VARCHAR(20), NEXT VALUE FOR dbo.Seq_FineID)),
    transactionID VARCHAR(20) NOT NULL,
    CONSTRAINT PK_Fine PRIMARY KEY (fineID),
    CONSTRAINT UQ_Fine_transactionID UNIQUE (transactionID),
    CONSTRAINT FK_Fine_BorrowTransaction
        FOREIGN KEY (transactionID) REFERENCES dbo.BorrowTransaction(transactionID),
    CONSTRAINT CK_Fine_amountStatus
        CHECK (
            (fineStatus = 'No Fine' AND fineAmount = 0)
            OR
            (fineStatus IN ('Paid', 'Unpaid') AND fineAmount > 0)
        ),
    CONSTRAINT CK_Fine_daysOverdue CHECK (daysOverdue >= 0),
    CONSTRAINT CK_Fine_fineAmount CHECK (fineAmount >= 0),
    CONSTRAINT CK_Fine_paidDate
        CHECK (
            (fineStatus = 'Paid' AND datePaid IS NOT NULL)
            OR
            (fineStatus <> 'Paid' AND datePaid IS NULL)
        ),
    CONSTRAINT CK_Fine_status
        CHECK (fineStatus IN ('No Fine', 'Paid', 'Unpaid'))
);

CREATE TABLE dbo.Renewal (
    renewalDate DATE NOT NULL,
    newDueDate DATE NOT NULL,
    renewalID VARCHAR(20) NOT NULL
        CONSTRAINT DF_Renewal_renewalID
        DEFAULT ('R' + CONVERT(VARCHAR(20), NEXT VALUE FOR dbo.Seq_RenewalID)),
    transactionID VARCHAR(20) NOT NULL,
    CONSTRAINT PK_Renewal PRIMARY KEY (renewalID),
    CONSTRAINT FK_Renewal_BorrowTransaction
        FOREIGN KEY (transactionID) REFERENCES dbo.BorrowTransaction(transactionID),
    CONSTRAINT CK_Renewal_dates CHECK (newDueDate > renewalDate)
);
GO

CREATE INDEX IX_Book_author ON dbo.Book(author);
CREATE INDEX IX_Book_genreID ON dbo.Book(genreID);
CREATE INDEX IX_Book_title ON dbo.Book(title);

CREATE INDEX IX_BorrowTransaction_bookCopyID
    ON dbo.BorrowTransaction(bookCopyID);

CREATE INDEX IX_BorrowTransaction_memberID
    ON dbo.BorrowTransaction(memberID);

CREATE UNIQUE INDEX UX_BorrowTransaction_ActiveBookCopy
    ON dbo.BorrowTransaction(bookCopyID)
    WHERE returnDate IS NULL;

CREATE INDEX IX_Renewal_transactionID
    ON dbo.Renewal(transactionID);
GO
