let loans = [];

function parseDate(dateString) {
    const [year, month, day] = dateString.split("-").map(Number);
    return new Date(year, month - 1, day);
}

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

function getToday() {
    const today = new Date();
    return new Date(
        today.getFullYear(),
        today.getMonth(),
        today.getDate()
    );
}

function isOverdue(loan) {
    return !loan.returnedDate && parseDate(loan.dueDate) < getToday();
}

async function loadLoans() {
    try {
        const response = await fetch("/api/my-books", {
            cache: "no-store"
        });

        if (response.status === 401) {
            window.location.href = "index.html";
            return;
        }

        if (!response.ok) {
            throw new Error("Unable to load your borrowed books.");
        }

        loans = await response.json();

        renderPage();

    } catch (error) {
        console.error(error);
        alert(error.message);
    }
}

function displayCurrentLoans() {
    const container = document.getElementById("currentLoans");
    const emptyMessage = document.getElementById("emptyLoans");

    container.replaceChildren();

    const currentLoans = loans.filter(loan => !loan.returnedDate);

    emptyMessage.hidden = currentLoans.length !== 0;

    currentLoans.forEach(loan => {
        const card = document.createElement("article");
        card.className = "loan-card";

        const title = document.createElement("h3");
        title.textContent = loan.title;

        const borrowed = document.createElement("p");
        borrowed.textContent = `Borrowed: ${formatDate(loan.borrowedDate)}`;

        const due = document.createElement("p");
        due.textContent = `Due Date: ${formatDate(loan.dueDate)}`;

        const status = document.createElement("span");
        status.className = isOverdue(loan)
            ? "loan-status overdue"
            : "loan-status on-time";

        status.textContent = isOverdue(loan) ? "Overdue" : "On Time";

        const renewals = document.createElement("p");
        renewals.textContent =
            `Renewals Remaining: ${loan.renewalsRemaining}`;

        const returnButton = document.createElement("button");
        returnButton.className = "return-button";
        returnButton.type = "button";
        returnButton.textContent = "Return Book";

        returnButton.addEventListener("click", () => {
            returnBook(loan);
        });

        const renewButton = document.createElement("button");
        renewButton.className = "return-button";
        renewButton.type = "button";
        renewButton.textContent = "Renew Book";

        renewButton.disabled =
            loan.renewalsRemaining <= 0 ||
            parseDate(loan.dueDate) <= getToday();

        renewButton.addEventListener("click", () => {
            renewBook(loan);
        });

        card.append(
            title,
            borrowed,
            due,
            status,
            renewals,
            returnButton,
            renewButton
        );

        container.appendChild(card);
    });
}

function displayHistory() {
    const table = document.getElementById("historyTable");
    const emptyMessage = document.getElementById("emptyHistory");

    table.replaceChildren();

    emptyMessage.hidden = loans.length !== 0;

    loans.forEach(loan => {
        const row = document.createElement("tr");

        const title = document.createElement("td");
        title.textContent = loan.title;

        const borrowed = document.createElement("td");
        borrowed.textContent = formatDate(loan.borrowedDate);

        const returned = document.createElement("td");
        returned.textContent = formatDate(loan.returnedDate);

        const status = document.createElement("td");

        if (loan.returnedDate) {
            status.textContent = "Returned";
            status.className = "returned-status";
        } else if (isOverdue(loan)) {
            status.textContent = "Overdue";
        } else {
            status.textContent = "Borrowed";
        }

        row.append(title, borrowed, returned, status);

        table.appendChild(row);
    });
}

function updateSummary() {
    const currentLoans = loans.filter(loan => !loan.returnedDate);
    const returnedLoans = loans.filter(loan => loan.returnedDate);
    const overdueLoans = currentLoans.filter(isOverdue);

    document.getElementById("borrowedCount").textContent =
        currentLoans.length;

    document.getElementById("overdueCount").textContent =
        overdueLoans.length;

    document.getElementById("returnedCount").textContent =
        returnedLoans.length;
}

async function returnBook(loan) {
    const confirmed = window.confirm(
        `Return "${loan.title}"?`
    );

    if (!confirmed) {
        return;
    }

    try {
        const response = await fetch("/api/return", {
            method: "POST",
            headers: {
                "Content-Type": "application/json"
            },
            body: JSON.stringify({
                bookCopyID: loan.bookCopyID
            })
        });

        const result = await response.json();

        if (!response.ok) {
            throw new Error(result.error || "Unable to return book.");
        }

        alert("Book returned successfully!");

        await loadLoans();

    } catch (error) {
        alert(error.message);
    }
}

async function renewBook(loan) {
    const confirmed = window.confirm(
        `Renew "${loan.title}" for another 21 days?`
    );

    if (!confirmed) {
        return;
    }

    try {
        const response = await fetch("/api/renew", {
            method: "POST",
            headers: {
                "Content-Type": "application/json"
            },
            body: JSON.stringify({
                bookCopyID: loan.bookCopyID
            })
        });

        const result = await response.json();

        if (!response.ok) {
            throw new Error(result.error || "Unable to renew book.");
        }

        alert("Book renewed successfully!");

        await loadLoans();

    } catch (error) {
        alert(error.message);
    }
}

function renderPage() {
    displayCurrentLoans();
    displayHistory();
    updateSummary();
}

loadLoans();