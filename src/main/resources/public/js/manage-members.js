let members = [];

const membersTable = document.getElementById("membersTable");
const searchInput = document.getElementById("searchInput");
const statusFilter = document.getElementById("statusFilter");
const addMemberBtn = document.getElementById("addMemberBtn");
const emptyMessage = document.getElementById("emptyMessage");

const memberModal = document.getElementById("memberModal");
const memberForm = document.getElementById("memberForm");
const formMessage = document.getElementById("formMessage");
const saveMemberBtn = document.getElementById("saveMemberBtn");

const memberIdInput = document.getElementById("memberId");
const passwordInput = document.getElementById("password");
const passwordGroup = document.getElementById("passwordGroup");
const modalTitle = document.getElementById("modalTitle");

let lastFocusedElement = null;
let loansModal = null;
let loansRequestNumber = 0;

async function loadMembers() {
    try {
        const response = await fetch("/api/admin/members", {
            cache: "no-store"
        });

        if (response.status === 401 || response.status === 403) {
            window.location.href = "index.html";
            return;
        }

        if (!response.ok) {
            throw new Error("Unable to load members.");
        }

        const data = await response.json();

        members = data.members.map(member => ({
            ...member,
            status: member.status.toLowerCase()
        }));

        updateStatistics(data);
        renderMembers();

    } catch (error) {
        console.error(error);

        membersTable.replaceChildren();

        const row = document.createElement("tr");
        const cell = document.createElement("td");

        cell.colSpan = 8;
        cell.textContent = "Unable to load members from the database.";

        row.appendChild(cell);
        membersTable.appendChild(row);

        emptyMessage.hidden = true;
    }
}

function formatDate(dateString) {
    if (!dateString) {
        return "N/A";
    }

    const [year, month, day] = dateString.split("-").map(Number);

    return new Date(year, month - 1, day)
        .toLocaleDateString("en-US", {
            year: "numeric",
            month: "short",
            day: "numeric"
        });
}

function updateStatistics(data) {
    document.getElementById("totalMembers").textContent =
        data.totalMembers;

    document.getElementById("activeMembers").textContent =
        data.activeMembers;

    document.getElementById("inactiveMembers").textContent =
        data.inactiveMembers;

    document.getElementById("membersWithLoans").textContent =
        data.membersWithLoans;
}

function createActionButton(label, className, handler) {
    const button = document.createElement("button");

    button.type = "button";
    button.className = className;
    button.textContent = label;

    button.addEventListener("click", handler);

    return button;
}

function renderMembers() {
    const search = searchInput.value.trim().toLowerCase();
    const filter = statusFilter.value;

    const filteredMembers = members.filter(member => {
        const fullName =
            `${member.firstName} ${member.lastName}`.toLowerCase();

        const matchesSearch =
            fullName.includes(search) ||
            member.email.toLowerCase().includes(search) ||
            String(member.id).toLowerCase().includes(search);

        const matchesStatus =
            filter === "all" || member.status === filter;

        return matchesSearch && matchesStatus;
    });

    membersTable.replaceChildren();

    emptyMessage.hidden = filteredMembers.length > 0;

    filteredMembers.forEach(member => {
        const row = document.createElement("tr");

        const values = [
            member.id,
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

        const statusCell = document.createElement("td");
        const badge = document.createElement("span");

        badge.className = `status-badge ${member.status}`;

        badge.textContent =
            member.status.charAt(0).toUpperCase() +
            member.status.slice(1);

        statusCell.appendChild(badge);
        row.appendChild(statusCell);

        const loansCell = document.createElement("td");
        loansCell.textContent = member.activeLoans;
        row.appendChild(loansCell);

        const actionsCell = document.createElement("td");
        const actions = document.createElement("div");

        actions.className = "action-buttons";

        if (member.roleID === 1) {
            const editButton = createActionButton(
                "Edit",
                "edit-btn",
                () => openEditModal(member)
            );

            const statusButton = createActionButton(
                member.status === "active"
                    ? "Deactivate"
                    : "Activate",
                "status-btn",
                () => toggleMemberStatus(member)
            );

            const suspendButton = createActionButton(
                member.status === "suspended"
                    ? "Unsuspend"
                    : "Suspend",
                "status-btn",
                () => toggleSuspension(member)
            );

            actions.append(
                editButton,
                statusButton,
                suspendButton
            );

        } else {
            const protectedLabel = document.createElement("span");

            protectedLabel.textContent = "Protected account";
            protectedLabel.title =
                "Staff and administrator accounts cannot be edited here.";

            actions.appendChild(protectedLabel);
        }

        const loansButton = createActionButton(
            "Loans",
            "loans-btn",
            () => openLoansModal(member)
        );

        actions.appendChild(loansButton);

        actionsCell.appendChild(actions);
        row.appendChild(actionsCell);

        membersTable.appendChild(row);
    });
}

function openAddModal() {
    memberForm.reset();

    lastFocusedElement = document.activeElement;

    memberIdInput.value = "";
    modalTitle.textContent = "Add New Member";

    passwordGroup.hidden = false;
    passwordInput.required = true;

    formMessage.textContent = "";
    memberModal.hidden = false;

    document.getElementById("firstName").focus();
}

function openEditModal(member) {
    memberForm.reset();

    lastFocusedElement = document.activeElement;

    memberIdInput.value = member.id;

    document.getElementById("firstName").value =
        member.firstName;

    document.getElementById("lastName").value =
        member.lastName;

    document.getElementById("email").value =
        member.email;

    document.getElementById("phone").value =
        member.phone || "";

    modalTitle.textContent = "Edit Member";

    passwordGroup.hidden = true;
    passwordInput.required = false;
    passwordInput.value = "";

    formMessage.textContent = "";
    memberModal.hidden = false;

    document.getElementById("firstName").focus();
}

function closeModal() {
    memberModal.hidden = true;

    memberForm.reset();
    formMessage.textContent = "";

    if (lastFocusedElement) {
        lastFocusedElement.focus();
    }
}

async function sendMemberRequest(method, body) {
    const response = await fetch("/api/admin/members", {
        method,
        headers: {
            "Content-Type": "application/json"
        },
        body: JSON.stringify(body)
    });

    if (response.status === 401 || response.status === 403) {
        throw new Error(
            "You do not have permission to perform this action."
        );
    }

    const result = await response.json();

    if (!response.ok) {
        throw new Error(
            result.error || "Unable to complete the operation."
        );
    }

    return result;
}

async function handleMemberSubmit(event) {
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

    const password = passwordInput.value;

    if (!firstName || !lastName || !email) {
        formMessage.textContent =
            "Please complete all required fields.";
        return;
    }

    if (!id && password.length < 8) {
        formMessage.textContent =
            "Password must contain at least 8 characters.";
        return;
    }

    const duplicate = members.some(member =>
        member.email.toLowerCase() === email.toLowerCase() &&
        member.id !== id
    );

    if (duplicate) {
        formMessage.textContent =
            "An account with this email already exists.";
        return;
    }

    saveMemberBtn.disabled = true;

    formMessage.textContent =
        id ? "Updating member..." : "Creating member...";

    try {
        if (id) {
            await sendMemberRequest("PUT", {
                id,
                firstName,
                lastName,
                email,
                phone
            });

        } else {
            await sendMemberRequest("POST", {
                firstName,
                lastName,
                email,
                phone,
                password
            });
        }

        closeModal();
        await loadMembers();

        window.alert(
            id
                ? "Member updated successfully!"
                : "Member created successfully!"
        );

    } catch (error) {
        formMessage.textContent = error.message;

    } finally {
        saveMemberBtn.disabled = false;
    }
}

async function updateStatus(member, status) {
    const confirmed = window.confirm(
        `Change ${member.firstName} ${member.lastName}'s status to ${status}?`
    );

    if (!confirmed) {
        return;
    }

    try {
        await sendMemberRequest("PATCH", {
            id: member.id,
            status
        });

        await loadMembers();

        window.alert(
            `Membership status changed to ${status}.`
        );

    } catch (error) {
        window.alert(error.message);
    }
}

function toggleMemberStatus(member) {
    updateStatus(
        member,
        member.status === "active" ? "Inactive" : "Active"
    );
}

function toggleSuspension(member) {
    updateStatus(
        member,
        member.status === "suspended" ? "Active" : "Suspended"
    );
}

function createLoansModal() {
    const modal = document.createElement("div");

    modal.id = "loansModal";
    modal.className = "modal";
    modal.hidden = true;

    modal.innerHTML = `
        <div class="modal-content"
             role="dialog"
             aria-modal="true"
             aria-labelledby="loansModalTitle"
             style="width: min(1100px, 95vw); max-width: 1100px;">

            <div class="modal-header">
                <h2 id="loansModalTitle">Borrowing History</h2>

                <button type="button"
                        id="closeLoansModalBtn"
                        class="close-btn"
                        aria-label="Close borrowing history">
                    &times;
                </button>
            </div>

            <div id="loansMemberInfo"></div>

            <div id="loansStatistics"
                 style="display: flex; flex-wrap: wrap; gap: 16px; margin: 20px 0;">
            </div>

            <div class="table-container"
                 style="overflow-x: auto; max-height: 55vh; overflow-y: auto;">

                <table>
                    <thead>
                        <tr>
                            <th>Book</th>
                            <th>Author</th>
                            <th>Borrowed</th>
                            <th>Due</th>
                            <th>Returned</th>
                            <th>Status</th>
                            <th>Renewals</th>
                        </tr>
                    </thead>

                    <tbody id="loansTable"></tbody>
                </table>
            </div>

            <p id="loansMessage"
               role="status"
               aria-live="polite"></p>
        </div>
    `;

    document.body.appendChild(modal);

    document.getElementById("closeLoansModalBtn")
        .addEventListener("click", closeLoansModal);

    modal.addEventListener("click", event => {
        if (event.target === modal) {
            closeLoansModal();
        }
    });

    return modal;
}

function closeLoansModal() {
    if (!loansModal) {
        return;
    }

    loansRequestNumber++;
    loansModal.hidden = true;

    if (lastFocusedElement) {
        lastFocusedElement.focus();
    }
}

function addTextCell(row, value) {
    const cell = document.createElement("td");

    cell.textContent = value == null ? "N/A" : String(value);

    row.appendChild(cell);
}

function addLoanStatistic(container, label, value) {
    const card = document.createElement("div");

    card.style.padding = "12px 18px";
    card.style.border = "1px solid #ddd";
    card.style.borderRadius = "8px";

    const heading = document.createElement("div");
    heading.textContent = label;
    heading.style.fontSize = "13px";

    const number = document.createElement("strong");
    number.textContent = String(value);
    number.style.fontSize = "22px";

    card.append(heading, number);
    container.appendChild(card);
}

function renderLoans(data) {
    document.getElementById("loansModalTitle").textContent =
        `Borrowing History — ${data.member.name}`;

    const memberInfo = document.getElementById("loansMemberInfo");
    memberInfo.replaceChildren();

    const details = document.createElement("p");

    details.textContent =
        `Member ID: ${data.member.id} | ` +
        `Email: ${data.member.email} | ` +
        `Status: ${data.member.status}`;

    memberInfo.appendChild(details);

    const statistics = document.getElementById("loansStatistics");
    statistics.replaceChildren();

    addLoanStatistic(statistics, "Total Loans", data.totalLoans);
    addLoanStatistic(statistics, "Active", data.activeLoans);
    addLoanStatistic(statistics, "Overdue", data.overdueLoans);
    addLoanStatistic(statistics, "Returned", data.returnedLoans);

    const table = document.getElementById("loansTable");
    table.replaceChildren();

    for (const loan of data.loans) {
        const row = document.createElement("tr");

        addTextCell(row, loan.title);
        addTextCell(row, loan.author);
        addTextCell(row, formatDate(loan.borrowDate));
        addTextCell(row, formatDate(loan.dueDate));
        addTextCell(
            row,
            loan.returnDate ? formatDate(loan.returnDate) : "Not returned"
        );

        const statusCell = document.createElement("td");
        const badge = document.createElement("span");

        badge.className =
            `status-badge ${loan.status.toLowerCase()}`;

        badge.textContent = loan.status;

        statusCell.appendChild(badge);
        row.appendChild(statusCell);

        addTextCell(row, loan.renewalCount);

        table.appendChild(row);
    }

    const message = document.getElementById("loansMessage");

    message.textContent =
        data.loans.length === 0
            ? "This member has no borrowing history."
            : "";
}

async function openLoansModal(member) {
    if (!loansModal) {
        loansModal = createLoansModal();
    }

    lastFocusedElement = document.activeElement;

    loansModal.hidden = false;

    document.getElementById("loansModalTitle").textContent =
        `Borrowing History — ${member.firstName} ${member.lastName}`;

    document.getElementById("loansMemberInfo").replaceChildren();
    document.getElementById("loansStatistics").replaceChildren();
    document.getElementById("loansTable").replaceChildren();

    document.getElementById("loansMessage").textContent =
        "Loading borrowing history...";

    document.getElementById("closeLoansModalBtn").focus();

    const requestNumber = ++loansRequestNumber;

    try {
        const response = await fetch(
            `/api/admin/member-loans?memberID=${encodeURIComponent(member.id)}`,
            { cache: "no-store" }
        );

        if (response.status === 401 || response.status === 403) {
            window.location.href = "index.html";
            return;
        }

        const data = await response.json();

        if (!response.ok) {
            throw new Error(
                data.error || "Unable to load borrowing history."
            );
        }

        if (requestNumber !== loansRequestNumber) {
            return;
        }

        renderLoans(data);

    } catch (error) {
        if (requestNumber === loansRequestNumber) {
            document.getElementById("loansMessage").textContent =
                error.message;
        }
    }
}

addMemberBtn.addEventListener("click", openAddModal);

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
    if (event.key !== "Escape") {
        return;
    }

    if (loansModal && !loansModal.hidden) {
        closeLoansModal();
    } else if (!memberModal.hidden) {
        closeModal();
    }
});

loadMembers();