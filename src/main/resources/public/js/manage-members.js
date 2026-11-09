// Library Management System
// Member Management

const MEMBERS_STORAGE_KEY = "libraryAdminMembersV1";
const LOANS_STORAGE_KEY = "libraryDemoLoansV1";

// Sample members
const sampleMembers = [
    {
        id: 1001,
        firstName: "Alex",
        lastName: "Johnson",
        email: "alex@example.com",
        phone: "555-0100",
        joined: "2025-08-15",
        status: "active"
    },
    {
        id: 1002,
        firstName: "Sarah",
        lastName: "Williams",
        email: "sarah@example.com",
        phone: "555-0101",
        joined: "2025-09-10",
        status: "active"
    },
    {
        id: 1003,
        firstName: "Michael",
        lastName: "Brown",
        email: "michael@example.com",
        phone: "555-0102",
        joined: "2025-10-05",
        status: "active"
    },
    {
        id: 1004,
        firstName: "Emily",
        lastName: "Davis",
        email: "emily@example.com",
        phone: "555-0103",
        joined: "2025-11-12",
        status: "inactive"
    }
];

// Load members
function loadMembers() {
    const saved = localStorage.getItem(MEMBERS_STORAGE_KEY);

    if (saved !== null) {
        try {
            const parsed = JSON.parse(saved);

            if (Array.isArray(parsed)) {
                return parsed;
            }
        } catch (error) {
            console.error("Unable to load members:", error);
        }
    }

    return sampleMembers.map(member => ({ ...member }));
}

let members = loadMembers();

// DOM elements
const membersTable = document.getElementById("membersTable");
const searchInput = document.getElementById("searchInput");
const statusFilter = document.getElementById("statusFilter");
const memberModal = document.getElementById("memberModal");
const memberForm = document.getElementById("memberForm");
const memberIdInput = document.getElementById("memberId");
const modalTitle = document.getElementById("modalTitle");
const formMessage = document.getElementById("formMessage");

let lastFocusedElement = null;

// Save members
function saveMembers() {
    localStorage.setItem(
        MEMBERS_STORAGE_KEY,
        JSON.stringify(members)
    );
}

// Get local date string
function getTodayString() {
    const today = new Date();

    const year = today.getFullYear();
    const month = String(today.getMonth() + 1).padStart(2, "0");
    const day = String(today.getDate()).padStart(2, "0");

    return `${year}-${month}-${day}`;
}

// Format date
function formatDate(dateString) {
    const [year, month, day] =
        dateString.split("-").map(Number);

    return new Date(year, month - 1, day)
        .toLocaleDateString("en-US", {
            year: "numeric",
            month: "short",
            day: "numeric"
        });
}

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

    return [
        {
            id: 1,
            memberId: 1001,
            title: "Harry Potter and the Sorcerer's Stone",
            returnedDate: null
        },
        {
            id: 2,
            memberId: 1001,
            title: "Sapiens",
            returnedDate: null
        },
        {
            id: 3,
            memberId: 1001,
            title: "The Great Gatsby",
            returnedDate: "2026-09-20"
        }
    ];
}

// Resolve the member for a demo loan.
// Earlier loan records may not contain memberId.
function loanBelongsToMember(loan, member) {
    if (loan.memberId !== undefined && loan.memberId !== null) {
        return Number(loan.memberId) === member.id;
    }

    // Legacy demo loans belong to sample member 1001.
    return member.id === 1001;
}

// Count active loans
function getActiveLoans(member) {
    return loadLoans().filter(loan =>
        loanBelongsToMember(loan, member) &&
        loan.returnedDate === null
    ).length;
}

// Update statistics
function updateStatistics() {
    const active = members.filter(
        member => member.status === "active"
    );

    const inactive = members.filter(
        member => member.status === "inactive"
    );

    const withLoans = members.filter(
        member => getActiveLoans(member) > 0
    );

    document.getElementById("totalMembers").textContent =
        members.length;

    document.getElementById("activeMembers").textContent =
        active.length;

    document.getElementById("inactiveMembers").textContent =
        inactive.length;

    document.getElementById("membersWithLoans").textContent =
        withLoans.length;
}

// Render member table
function renderMembers() {
    const search = searchInput.value.trim().toLowerCase();
    const filter = statusFilter.value;

    const filteredMembers = members.filter(member => {
        const fullName =
            `${member.firstName} ${member.lastName}`.toLowerCase();

        const matchesSearch =
            fullName.includes(search) ||
            member.email.toLowerCase().includes(search) ||
            String(member.id).includes(search);

        const matchesStatus =
            filter === "all" || member.status === filter;

        return matchesSearch && matchesStatus;
    });

    membersTable.replaceChildren();

    document.getElementById("emptyMessage").hidden =
        filteredMembers.length > 0;

    filteredMembers.forEach(member => {
        const row = document.createElement("tr");

        const values = [
            `LIB-${member.id}`,
            `${member.firstName} ${member.lastName}`,
            member.email,
            member.phone || "N/A",
            formatDate(member.joined)
        ];

        values.forEach(value => {
            const cell = document.createElement("td");
            cell.textContent = value;
            row.appendChild(cell);
        });

        // Membership status
        const statusCell = document.createElement("td");

        const badge = document.createElement("span");
        badge.className =
            `status-badge ${member.status}`;

        badge.textContent =
            member.status === "active"
                ? "Active"
                : "Inactive";

        statusCell.appendChild(badge);
        row.appendChild(statusCell);

        // Loan count
        const loansCell = document.createElement("td");
        loansCell.textContent = getActiveLoans(member);
        row.appendChild(loansCell);

        // Actions
        const actionsCell = document.createElement("td");
        const actions = document.createElement("div");
        actions.className = "action-buttons";

        const editButton = document.createElement("button");
        editButton.type = "button";
        editButton.className = "edit-btn";
        editButton.textContent = "Edit";

        editButton.addEventListener("click", () => {
            openEditModal(member.id);
        });

        const statusButton = document.createElement("button");
        statusButton.type = "button";
        statusButton.className = "status-btn";

        statusButton.textContent =
            member.status === "active"
                ? "Deactivate"
                : "Activate";

        statusButton.addEventListener("click", () => {
            toggleMemberStatus(member.id);
        });

        const loansButton = document.createElement("button");
        loansButton.type = "button";
        loansButton.className = "loans-btn";
        loansButton.textContent = "Loans";

        loansButton.addEventListener("click", () => {
            viewMemberLoans(member.id);
        });

        actions.append(
            editButton,
            statusButton,
            loansButton
        );

        actionsCell.appendChild(actions);
        row.appendChild(actionsCell);

        membersTable.appendChild(row);
    });

    updateStatistics();
}

// Open modal
function openModal() {
    lastFocusedElement = document.activeElement;
    memberModal.hidden = false;
    document.getElementById("firstName").focus();
}

// Close modal
function closeModal() {
    memberModal.hidden = true;
    memberForm.reset();
    memberIdInput.value = "";
    formMessage.textContent = "";

    if (lastFocusedElement) {
        lastFocusedElement.focus();
    }
}

// Add member
function openAddModal() {
    memberForm.reset();
    memberIdInput.value = "";
    modalTitle.textContent = "Add New Member";
    formMessage.textContent = "";
    openModal();
}

// Edit member
function openEditModal(id) {
    const member = members.find(member => member.id === id);

    if (!member) {
        return;
    }

    memberIdInput.value = member.id;

    document.getElementById("firstName").value =
        member.firstName;

    document.getElementById("lastName").value =
        member.lastName;

    document.getElementById("email").value =
        member.email;

    document.getElementById("phone").value =
        member.phone;

    document.getElementById("memberStatus").value =
        member.status;

    modalTitle.textContent = "Edit Member";
    formMessage.textContent = "";

    openModal();
}

// Save member
function handleMemberSubmit(event) {
    event.preventDefault();

    const id = memberIdInput.value;

    const firstName =
        document.getElementById("firstName").value.trim();

    const lastName =
        document.getElementById("lastName").value.trim();

    const email =
        document.getElementById("email").value.trim();

    const phone =
        document.getElementById("phone").value.trim();

    const status =
        document.getElementById("memberStatus").value;

    if (!firstName || !lastName || !email) {
        formMessage.textContent =
            "Please complete all required fields.";
        return;
    }

    // Check duplicate email
    const duplicate = members.some(member =>
        member.email.toLowerCase() === email.toLowerCase() &&
        String(member.id) !== id
    );

    if (duplicate) {
        formMessage.textContent =
            "A member with this email already exists.";
        return;
    }

    if (id) {
        const member = members.find(
            member => String(member.id) === id
        );

        if (!member) {
            return;
        }

        member.firstName = firstName;
        member.lastName = lastName;
        member.email = email;
        member.phone = phone;
        member.status = status;

    } else {
        const newId = members.length
            ? Math.max(...members.map(member => member.id)) + 1
            : 1001;

        members.push({
            id: newId,
            firstName,
            lastName,
            email,
            phone,
            joined: getTodayString(),
            status
        });
    }

    saveMembers();
    renderMembers();
    closeModal();
}

// Toggle membership status
function toggleMemberStatus(id) {
    const member = members.find(member => member.id === id);

    if (!member) {
        return;
    }

    const newStatus =
        member.status === "active" ? "inactive" : "active";

    const confirmed = window.confirm(
        `${newStatus === "inactive" ? "Deactivate" : "Activate"} ` +
        `${member.firstName} ${member.lastName}?`
    );

    if (!confirmed) {
        return;
    }

    member.status = newStatus;

    saveMembers();
    renderMembers();
}

// View member loans
function viewMemberLoans(id) {
    const member = members.find(member => member.id === id);

    if (!member) {
        return;
    }

    const memberLoans = loadLoans().filter(loan =>
        loanBelongsToMember(loan, member)
    );

    if (memberLoans.length === 0) {
        window.alert(
            `${member.firstName} ${member.lastName} has no loan records.`
        );
        return;
    }

    const loanDetails = memberLoans.map(loan => {
        const status =
            loan.returnedDate === null ? "Active" : "Returned";

        return `${loan.title} - ${status}`;
    }).join("\n");

    window.alert(
        `Loans for ${member.firstName} ${member.lastName}:\n\n` +
        loanDetails
    );
}

// Event listeners
document.getElementById("addMemberBtn")
    .addEventListener("click", openAddModal);

document.getElementById("closeModalBtn")
    .addEventListener("click", closeModal);

document.getElementById("cancelBtn")
    .addEventListener("click", closeModal);

memberForm.addEventListener("submit", handleMemberSubmit);

searchInput.addEventListener("input", renderMembers);

statusFilter.addEventListener("change", renderMembers);

memberModal.addEventListener("click", event => {
    if (event.target === memberModal) {
        closeModal();
    }
});

document.addEventListener("keydown", event => {
    if (event.key === "Escape" && !memberModal.hidden) {
        closeModal();
    }
});

// Initialize page
renderMembers();