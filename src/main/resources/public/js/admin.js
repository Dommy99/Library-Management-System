function formatDate(dateString) {
    if (!dateString) {
        return "—";
    }

    const [year, month, day] = dateString.split("-").map(Number);

    return new Date(year, month - 1, day).toLocaleDateString("en-US", {
        year: "numeric",
        month: "short",
        day: "numeric"
    });
}

function displayStatistics(data) {
    document.getElementById("totalBooks").textContent = data.totalBooks;
    document.getElementById("totalMembers").textContent = data.totalMembers;
    document.getElementById("activeLoans").textContent = data.activeLoans;
    document.getElementById("overdueBooks").textContent = data.overdueBooks;
}

function createCell(value) {
    const cell = document.createElement("td");
    cell.textContent = value ?? "—";
    return cell;
}

function displayRecentActivity(activities) {
    const table = document.getElementById("activityTable");

    table.replaceChildren();

    const sortedActivities = [...activities].sort(
        (a, b) => b.date.localeCompare(a.date)
    );

    if (sortedActivities.length === 0) {
        const row = document.createElement("tr");
        const cell = createCell("No recent activity.");

        cell.colSpan = 4;
        row.appendChild(cell);
        table.appendChild(row);

        return;
    }

    sortedActivities.slice(0, 5).forEach(activity => {
        const row = document.createElement("tr");

        row.append(
            createCell(activity.member),
            createCell(activity.title),
            createCell(activity.action),
            createCell(formatDate(activity.date))
        );

        table.appendChild(row);
    });
}

function displayOverdueBooks(loans) {
    const table = document.getElementById("overdueTable");
    const emptyMessage = document.getElementById("noOverdueMessage");

    table.replaceChildren();

    emptyMessage.hidden = loans.length !== 0;

    loans.forEach(loan => {
        const row = document.createElement("tr");

        const daysOverdue = createCell(`${loan.daysOverdue} day(s)`);

        daysOverdue.className = "overdue-text";

        row.append(
            createCell(loan.title),
            createCell(loan.member),
            createCell(formatDate(loan.dueDate)),
            daysOverdue
        );

        table.appendChild(row);
    });
}

async function loadDashboard() {
    try {
        const response = await fetch("/api/admin/dashboard", {
            method: "GET",
            credentials: "same-origin",
            cache: "no-store"
        });

        if (response.status === 401) {
            window.location.href = "index.html";
            return;
        }

        if (response.status === 403) {
            alert("Administrator access is required.");
            window.location.href = "index.html";
            return;
        }

        const data = await response.json();

        if (!response.ok) {
            throw new Error(data.error || "Unable to load dashboard.");
        }

        displayStatistics(data);
        displayRecentActivity(data.recentActivity || []);
        displayOverdueBooks(data.overdueLoans || []);

    } catch (error) {
        console.error("Dashboard error:", error);

        document.getElementById("totalBooks").textContent = "—";
        document.getElementById("totalMembers").textContent = "—";
        document.getElementById("activeLoans").textContent = "—";
        document.getElementById("overdueBooks").textContent = "—";

        alert("Unable to load administrator dashboard information.");
    }
}

loadDashboard();