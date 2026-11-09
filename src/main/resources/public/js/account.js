// Library Management System
// My Account Page

const ACCOUNT_STORAGE_KEY = "libraryDemoAccountV1";
const LOANS_STORAGE_KEY = "libraryDemoLoansV1";

// Sample member information
const sampleAccount = {
    memberId: "LIB-1001",
    firstName: "Alex",
    lastName: "Johnson",
    email: "alex@example.com",
    phone: "555-0100",
    memberSince: "2025-08-15"
};

// Load account information
function loadAccount() {

    const saved = localStorage.getItem(ACCOUNT_STORAGE_KEY);

    if (saved !== null) {
        try {
            const parsed = JSON.parse(saved);

            if (
                parsed &&
                typeof parsed === "object" &&
                !Array.isArray(parsed)
            ) {
                return { ...sampleAccount, ...parsed };
            }
        } catch (error) {
            console.error("Unable to load account:", error);
        }
    }

    return { ...sampleAccount };
}

let account = loadAccount();

// Save account information
function saveAccount() {
    localStorage.setItem(
        ACCOUNT_STORAGE_KEY,
        JSON.stringify(account)
    );
}

// Display account information
function displayAccount() {

    document.getElementById("displayName").textContent =
        `${account.firstName} ${account.lastName}`;

    document.getElementById("displayEmail").textContent =
        account.email;

    document.getElementById("firstName").value =
        account.firstName;

    document.getElementById("lastName").value =
        account.lastName;

    document.getElementById("email").value =
        account.email;

    document.getElementById("phone").value =
        account.phone;

    document.getElementById("memberId").textContent =
        account.memberId;

    document.getElementById("memberSince").textContent =
        formatDate(account.memberSince);
}

// Format date
function formatDate(dateString) {

    const [year, month, day] =
        dateString.split("-").map(Number);

    return new Date(
        year,
        month - 1,
        day
    ).toLocaleDateString("en-US", {
        year: "numeric",
        month: "long",
        day: "numeric"
    });
}

// Load borrowing statistics
function displayBorrowingStatistics() {

    const savedLoans = localStorage.getItem(LOANS_STORAGE_KEY);

    // Match the initial sample data from borrowed.js
    let loans = [
        {
            dueDate: "2026-11-15",
            returnedDate: null
        },
        {
            dueDate: "2026-10-29",
            returnedDate: null
        },
        {
            dueDate: "2026-09-29",
            returnedDate: "2026-09-20"
        }
    ];

    if (savedLoans !== null) {
        try {
            const parsed = JSON.parse(savedLoans);

            if (Array.isArray(parsed)) {
                loans = parsed;
            }
        } catch (error) {
            console.error("Unable to load loans:", error);
        }
    }

    const currentLoans = loans.filter(
        loan => loan.returnedDate === null
    );

    const returnedLoans = loans.filter(
        loan => loan.returnedDate !== null
    );

    const today = new Date();
    today.setHours(0, 0, 0, 0);

    const overdueLoans = currentLoans.filter(loan => {

        const [year, month, day] =
            loan.dueDate.split("-").map(Number);

        const dueDate = new Date(year, month - 1, day);

        return dueDate < today;
    });

    document.getElementById("borrowedCount").textContent =
        currentLoans.length;

    document.getElementById("returnedCount").textContent =
        returnedLoans.length;

    document.getElementById("overdueCount").textContent =
        overdueLoans.length;
}

// Handle profile changes
document.getElementById("profileForm")
    .addEventListener("submit", function(event) {

        event.preventDefault();

        account.firstName =
            document.getElementById("firstName").value.trim();

        account.lastName =
            document.getElementById("lastName").value.trim();

        account.email =
            document.getElementById("email").value.trim();

        account.phone =
            document.getElementById("phone").value.trim();

        saveAccount();
        displayAccount();

        const message =
            document.getElementById("profileMessage");

        message.textContent =
            "Demo profile updated successfully.";

        message.style.color = "#15803d";
    });

// Handle password form
document.getElementById("passwordForm")
    .addEventListener("submit", function(event) {

        event.preventDefault();

        const newPassword =
            document.getElementById("newPassword").value;

        const confirmPassword =
            document.getElementById("confirmPassword").value;

        const message =
            document.getElementById("passwordMessage");

        if (newPassword !== confirmPassword) {

            message.textContent =
                "New passwords do not match.";

            message.style.color = "#b91c1c";
            return;
        }

        message.textContent =
            "Password changes are not connected to the backend yet.";

        message.style.color = "#b91c1c";

        // Clear password fields without storing credentials.
        document.getElementById("passwordForm").reset();
    });

// Initialize page
displayAccount();
displayBorrowingStatistics();