const searchForm = document.getElementById("searchForm");
const searchInput = document.getElementById("bookSearch");
const searchMessage = document.getElementById("searchMessage");
const availableBooks = document.getElementById("availableBooks");

function parseDate(dateString) {
    if (!dateString) {
        return null;
    }

    const [year, month, day] = dateString.split("-").map(Number);
    return new Date(year, month - 1, day);
}

function formatDate(dateString) {
    const date = parseDate(dateString);

    if (!date) {
        return "N/A";
    }

    return date.toLocaleDateString("en-US", {
        year: "numeric",
        month: "short",
        day: "numeric"
    });
}

function getToday() {
    const today = new Date();

    return new Date(
        today.getFullYear(),
        today.getMonth(),
        today.getDate()
    );
}

function getDaysUntil(dateString) {
    const dueDate = parseDate(dateString);

    if (!dueDate) {
        return null;
    }

    return Math.round(
        (dueDate - getToday()) / (1000 * 60 * 60 * 24)
    );
}

async function loadAvailableBooks() {
    try {
        const response = await fetch("/api/books", {
            cache: "no-store"
        });

        if (!response.ok) {
            throw new Error("Unable to load books.");
        }

        const books = await response.json();

        const availableCount = books.reduce((total, book) => {
            return total + (Number(book.availableCopies) || 0);
        }, 0);

        availableBooks.textContent = availableCount.toLocaleString();

    } catch (error) {
        availableBooks.textContent = "N/A";
        console.error("Dashboard books error:", error);
    }
}

function findDashboardElement(possibleIds) {
    for (const id of possibleIds) {
        const element = document.getElementById(id);

        if (element) {
            return element;
        }
    }

    return null;
}

function updateStatistic(possibleIds, value) {
    const element = findDashboardElement(possibleIds);

    if (element) {
        element.textContent = value;
    }
}

function displayRecentActivity(loans) {
    const table = findDashboardElement([
        "recentActivity",
        "recentActivityTable",
        "activityTable",
        "recentActivityBody"
    ]);

    if (!table) {
        return;
    }

    table.replaceChildren();

    const recentLoans = [...loans]
        .sort((a, b) => {
            const dateA = a.returnedDate || a.borrowedDate;
            const dateB = b.returnedDate || b.borrowedDate;

            return dateB.localeCompare(dateA);
        })
        .slice(0, 5);

    if (recentLoans.length === 0) {
        const row = document.createElement("tr");
        const cell = document.createElement("td");

        cell.colSpan = 4;
        cell.textContent = "No borrowing activity yet.";

        row.appendChild(cell);
        table.appendChild(row);

        return;
    }

    recentLoans.forEach(loan => {
        const row = document.createElement("tr");

        const title = document.createElement("td");
        title.textContent = loan.title;

        const activity = document.createElement("td");
        activity.textContent = loan.returnedDate
            ? "Returned Book"
            : "Borrowed Book";

        const date = document.createElement("td");
        date.textContent = formatDate(
            loan.returnedDate || loan.borrowedDate
        );

        const status = document.createElement("td");

        if (loan.returnedDate) {
            status.textContent = "Returned";
        } else if (getDaysUntil(loan.dueDate) < 0) {
            status.textContent = "Overdue";
        } else {
            status.textContent = "Borrowed";
        }

        row.append(title, activity, date, status);
        table.appendChild(row);
    });
}

async function loadBorrowingData() {
    try {
        const response = await fetch("/api/my-books", {
            cache: "no-store"
        });

        if (response.status === 401) {
            window.location.href = "index.html";
            return;
        }

        if (!response.ok) {
            throw new Error("Unable to load borrowing data.");
        }

        const loans = await response.json();

        const currentLoans = loans.filter(loan => !loan.returnedDate);

        const overdueLoans = currentLoans.filter(loan => {
            const daysUntil = getDaysUntil(loan.dueDate);
            return daysUntil !== null && daysUntil < 0;
        });

        const dueSoonLoans = currentLoans.filter(loan => {
            const daysUntil = getDaysUntil(loan.dueDate);

            return daysUntil !== null &&
                daysUntil >= 0 &&
                daysUntil <= 7;
        });

        updateStatistic(
            ["borrowedBooks", "borrowedCount", "myBorrowedBooks"],
            currentLoans.length
        );

        updateStatistic(
            ["dueSoonBooks", "dueSoonCount", "dueSoon"],
            dueSoonLoans.length
        );

        updateStatistic(
            ["overdueBooks", "overdueCount", "myOverdueBooks"],
            overdueLoans.length
        );

        displayRecentActivity(loans);

    } catch (error) {
        console.error("Dashboard borrowing error:", error);

        updateStatistic(
            ["borrowedBooks", "borrowedCount", "myBorrowedBooks"],
            "N/A"
        );

        updateStatistic(
            ["dueSoonBooks", "dueSoonCount", "dueSoon"],
            "N/A"
        );

        updateStatistic(
            ["overdueBooks", "overdueCount", "myOverdueBooks"],
            "N/A"
        );
    }
}

searchForm.addEventListener("submit", function(event) {
    event.preventDefault();

    const searchTerm = searchInput.value.trim();

    if (!searchTerm) {
        searchMessage.textContent =
            "Please enter a book title, author, or ISBN.";
        return;
    }

    window.location.href =
        "catalog.html?search=" + encodeURIComponent(searchTerm);
});

async function loadDashboard() {
    await Promise.all([
        loadAvailableBooks(),
        loadBorrowingData()
    ]);
}

loadDashboard();