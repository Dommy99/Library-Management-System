// Library Management System
// My Borrowed Books

const STORAGE_KEY = "libraryDemoLoansV1";

// Sample loan data
const sampleLoans = [
    {
        id: 1,
        title: "Harry Potter and the Sorcerer's Stone",
        author: "J.K. Rowling",
        borrowedDate: "2026-10-15",
        dueDate: "2026-11-15",
        returnedDate: null
    },
    {
        id: 2,
        title: "Sapiens",
        author: "Yuval Noah Harari",
        borrowedDate: "2026-10-01",
        dueDate: "2026-10-29",
        returnedDate: null
    },
    {
        id: 3,
        title: "The Great Gatsby",
        author: "F. Scott Fitzgerald",
        borrowedDate: "2026-09-01",
        dueDate: "2026-09-29",
        returnedDate: "2026-09-20"
    }
];

// Load saved loans or initialize sample data
function loadLoans() {
    const saved = localStorage.getItem(STORAGE_KEY);

    if (saved !== null) {
        try {
            const parsed = JSON.parse(saved);

            if (Array.isArray(parsed)) {
                return parsed;
            }
        } catch (error) {
            console.error("Unable to load saved loans:", error);
        }
    }

    return sampleLoans.map(loan => ({ ...loan }));
}

let loans = loadLoans();

// Save loans
function saveLoans() {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(loans));
}

// Parse dates as local calendar dates
function parseDate(dateString) {
    const [year, month, day] = dateString.split("-").map(Number);
    return new Date(year, month - 1, day);
}

// Format dates
function formatDate(dateString) {
    if (!dateString) {
        return "Not Returned";
    }

    return parseDate(dateString).toLocaleDateString("en-US", {
        year: "numeric",
        month: "short",
        day: "numeric"
    });
}

// Get today's date without time
function getToday() {
    const today = new Date();

    return new Date(
        today.getFullYear(),
        today.getMonth(),
        today.getDate()
    );
}

// Determine whether a loan is overdue
function isOverdue(loan) {
    return (
        loan.returnedDate === null &&
        parseDate(loan.dueDate) < getToday()
    );
}

// Display current loans
function displayCurrentLoans() {

    const container = document.getElementById("currentLoans");
    const emptyMessage = document.getElementById("emptyLoans");

    container.replaceChildren();

    const currentLoans = loans.filter(
        loan => loan.returnedDate === null
    );

    emptyMessage.hidden = currentLoans.length !== 0;

    currentLoans.forEach(loan => {

        const card = document.createElement("article");
        card.className = "loan-card";

        const title = document.createElement("h3");
        title.textContent = loan.title;

        const author = document.createElement("p");
        author.textContent = `By ${loan.author}`;

        const borrowed = document.createElement("p");
        borrowed.textContent =
            `Borrowed: ${formatDate(loan.borrowedDate)}`;

        const due = document.createElement("p");
        due.textContent =
            `Due Date: ${formatDate(loan.dueDate)}`;

        const status = document.createElement("span");
        status.className = isOverdue(loan)
            ? "loan-status overdue"
            : "loan-status on-time";

        status.textContent = isOverdue(loan)
            ? "Overdue"
            : "On Time";

        const button = document.createElement("button");
        button.className = "return-button";
        button.type = "button";
        button.textContent = "Return Book";

        button.addEventListener("click", () => {
            returnBook(loan.id);
        });

        card.append(
            title,
            author,
            borrowed,
            due,
            status,
            button
        );

        container.appendChild(card);
    });
}

// Display borrowing history
function displayHistory() {

    const table = document.getElementById("historyTable");
    const emptyMessage = document.getElementById("emptyHistory");

    table.replaceChildren();

    const returnedLoans = loans.filter(
        loan => loan.returnedDate !== null
    );

    emptyMessage.hidden = returnedLoans.length !== 0;

    returnedLoans.forEach(loan => {

        const row = document.createElement("tr");

        const title = document.createElement("td");
        title.textContent = loan.title;

        const borrowed = document.createElement("td");
        borrowed.textContent = formatDate(loan.borrowedDate);

        const returned = document.createElement("td");
        returned.textContent = formatDate(loan.returnedDate);

        const status = document.createElement("td");
        status.className = "returned-status";
        status.textContent = "Returned";

        row.append(title, borrowed, returned, status);

        table.appendChild(row);
    });
}

// Update summary cards
function updateSummary() {

    const currentLoans = loans.filter(
        loan => loan.returnedDate === null
    );

    const returnedLoans = loans.filter(
        loan => loan.returnedDate !== null
    );

    const overdueLoans = currentLoans.filter(isOverdue);

    document.getElementById("borrowedCount").textContent =
        currentLoans.length;

    document.getElementById("overdueCount").textContent =
        overdueLoans.length;

    document.getElementById("returnedCount").textContent =
        returnedLoans.length;
}

// Simulate returning a book
function returnBook(loanId) {

    const loan = loans.find(
        item => item.id === loanId
    );

    if (!loan || loan.returnedDate !== null) {
        return;
    }

    const confirmed = window.confirm(
        `Return "${loan.title}"?`
    );

    if (!confirmed) {
        return;
    }

    const today = new Date();

    const year = today.getFullYear();
    const month = String(today.getMonth() + 1).padStart(2, "0");
    const day = String(today.getDate()).padStart(2, "0");

    loan.returnedDate = `${year}-${month}-${day}`;

    saveLoans();
    renderPage();
}

// Refresh all sections
function renderPage() {
    displayCurrentLoans();
    displayHistory();
    updateSummary();
}

// Initial page load
renderPage();