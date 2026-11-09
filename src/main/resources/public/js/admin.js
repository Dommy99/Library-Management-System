// Library Management System
// Admin Dashboard

const LOANS_STORAGE_KEY = "libraryDemoLoansV1";

// Sample library inventory
const sampleBooks = [
    { id: 1, title: "The Great Gatsby" },
    { id: 2, title: "1984" },
    { id: 3, title: "Harry Potter and the Sorcerer's Stone" },
    { id: 4, title: "To Kill a Mockingbird" },
    { id: 5, title: "The Hound of the Baskervilles" },
    { id: 6, title: "Sapiens" }
];

// Sample registered members
const sampleMembers = [
    { id: 1, name: "Alex Johnson" },
    { id: 2, name: "Sarah Williams" },
    { id: 3, name: "Michael Brown" },
    { id: 4, name: "Emily Davis" }
];

// Sample loan records
const sampleLoans = [
    {
        id: 1,
        title: "Harry Potter and the Sorcerer's Stone",
        member: "Alex Johnson",
        borrowedDate: "2026-10-15",
        dueDate: "2026-11-15",
        returnedDate: null
    },
    {
        id: 2,
        title: "Sapiens",
        member: "Alex Johnson",
        borrowedDate: "2026-10-01",
        dueDate: "2026-10-29",
        returnedDate: null
    },
    {
        id: 3,
        title: "The Great Gatsby",
        member: "Alex Johnson",
        borrowedDate: "2026-09-01",
        dueDate: "2026-09-29",
        returnedDate: "2026-09-20"
    }
];

// Load demonstration loans
function loadLoans() {

    const saved = localStorage.getItem(LOANS_STORAGE_KEY);

    if (saved !== null) {
        try {
            const parsed = JSON.parse(saved);

            if (Array.isArray(parsed)) {
                return parsed;
            }
        } catch (error) {
            console.error("Unable to load loans:", error);
        }
    }

    return sampleLoans.map(loan => ({ ...loan }));
}

const loans = loadLoans();

// Parse local calendar dates
function parseDate(dateString) {
    const [year, month, day] =
        dateString.split("-").map(Number);

    return new Date(year, month - 1, day);
}

// Format dates
function formatDate(dateString) {

    return parseDate(dateString).toLocaleDateString("en-US", {
        year: "numeric",
        month: "short",
        day: "numeric"
    });
}

// Get current date
function getToday() {

    const today = new Date();

    return new Date(
        today.getFullYear(),
        today.getMonth(),
        today.getDate()
    );
}

// Calculate overdue status
function isOverdue(loan) {

    return (
        loan.returnedDate === null &&
        parseDate(loan.dueDate) < getToday()
    );
}

// Display dashboard statistics
function displayStatistics() {

    const activeLoans = loans.filter(
        loan => loan.returnedDate === null
    );

    const overdueLoans = activeLoans.filter(isOverdue);

    document.getElementById("totalBooks").textContent =
        sampleBooks.length;

    document.getElementById("totalMembers").textContent =
        sampleMembers.length;

    document.getElementById("activeLoans").textContent =
        activeLoans.length;

    document.getElementById("overdueBooks").textContent =
        overdueLoans.length;
}

// Display recent activity
function displayRecentActivity() {

    const table = document.getElementById("activityTable");

    table.replaceChildren();

    const activities = [];

    loans.forEach(loan => {

        activities.push({
            member: loan.member || "Demo Member",
            title: loan.title,
            action: "Borrowed",
            date: loan.borrowedDate
        });

        if (loan.returnedDate !== null) {
            activities.push({
                member: loan.member || "Demo Member",
                title: loan.title,
                action: "Returned",
                date: loan.returnedDate
            });
        }
    });

    activities.sort(
        (a, b) => parseDate(b.date) - parseDate(a.date)
    );

    activities.slice(0, 5).forEach(activity => {

        const row = document.createElement("tr");

        const member = document.createElement("td");
        member.textContent = activity.member;

        const title = document.createElement("td");
        title.textContent = activity.title;

        const action = document.createElement("td");
        action.textContent = activity.action;

        const date = document.createElement("td");
        date.textContent = formatDate(activity.date);

        row.append(member, title, action, date);

        table.appendChild(row);
    });
}

// Display overdue books
function displayOverdueBooks() {

    const table = document.getElementById("overdueTable");

    const emptyMessage =
        document.getElementById("noOverdueMessage");

    table.replaceChildren();

    const overdueLoans = loans.filter(isOverdue);

    emptyMessage.hidden = overdueLoans.length !== 0;

    const today = getToday();

    overdueLoans.forEach(loan => {

        const row = document.createElement("tr");

        const title = document.createElement("td");
        title.textContent = loan.title;

        const member = document.createElement("td");
        member.textContent = loan.member || "Demo Member";

        const dueDate = document.createElement("td");
        dueDate.textContent = formatDate(loan.dueDate);

        const daysOverdue = document.createElement("td");

        const millisecondsPerDay = 1000 * 60 * 60 * 24;

        const days = Math.round(
            (today - parseDate(loan.dueDate)) /
            millisecondsPerDay
        );

        daysOverdue.textContent = `${days} day(s)`;
        daysOverdue.className = "overdue-text";

        row.append(title, member, dueDate, daysOverdue);

        table.appendChild(row);
    });
}

// Initialize dashboard
displayStatistics();
displayRecentActivity();
displayOverdueBooks();