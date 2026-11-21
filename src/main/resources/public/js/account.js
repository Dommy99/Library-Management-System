"use strict";
// Member profile data comes from the database. Borrowing/profile edits are not yet wired.
const profileForm = document.getElementById("profileForm");
const passwordForm = document.getElementById("passwordForm");
const profileMessage = document.getElementById("profileMessage");
const passwordMessage = document.getElementById("passwordMessage");

function dateText(value) {
    if (!value) return "Unknown";
    const [year, month, day] = value.split("-").map(Number);
    if (!year || !month || !day) return value;
    return new Date(year, month - 1, day).toLocaleDateString("en-US", {
        year: "numeric", month: "long", day: "numeric"
    });
}

async function loadMemberAccount() {
    try {
        const response = await fetch("/api/auth/me", { credentials: "same-origin", cache: "no-store" });
        if (response.status === 401) {
            window.location.replace("/index.html");
            return;
        }
        const user = await response.json();
        if (!response.ok) throw new Error(user.error || "Unable to load account.");
        if (user.role !== "Member") {
            window.location.replace("/manage-books.html");
            return;
        }
        document.getElementById("displayName").textContent =
            [user.firstName, user.lastName].filter(Boolean).join(" ") || user.username;
        document.getElementById("displayEmail").textContent = user.email || "";
        for (const [id, value] of Object.entries({
            firstName: user.firstName, lastName: user.lastName,
            email: user.email, phone: user.phone
        })) {
            document.getElementById(id).value = value || "";
        }
        document.getElementById("memberId").textContent = user.memberID || "Unknown";
        document.getElementById("memberSince").textContent = dateText(user.memberSince);
        const membershipStatus = document.querySelector(".membership-details .active-status");
        if (membershipStatus) membershipStatus.textContent = user.membershipStatus || "Unknown";
        const badge = document.querySelector(".membership-badge");
        if (badge) badge.textContent = (user.membershipStatus || "Active") + " Member";
        profileMessage.textContent = "Profile details are read-only until account editing is connected.";
        passwordMessage.textContent = "Password changes are not connected yet.";
    } catch (error) {
        profileMessage.textContent = error.message;
    }
}

for (const input of profileForm.querySelectorAll("input")) input.readOnly = true;
const saveButton = profileForm.querySelector('button[type="submit"]');
if (saveButton) saveButton.disabled = true;
profileForm.addEventListener("submit", event => event.preventDefault());
const changePasswordButton = passwordForm.querySelector('button[type="submit"]');
if (changePasswordButton) changePasswordButton.disabled = true;
for (const input of passwordForm.querySelectorAll("input")) input.disabled = true;
passwordForm.addEventListener("submit", event => event.preventDefault());
for (const id of ["borrowedCount", "returnedCount", "overdueCount"]) {
    document.getElementById(id).textContent = "—";
}
// The original "Back to Login" link must actually end the session.
const backToLogin = document.querySelector('a.logout-btn[href="index.html"]');
if (backToLogin) {
    backToLogin.textContent = "🚪 Sign out";
    backToLogin.addEventListener("click", async event => {
        event.preventDefault();
        try {
            const response = await fetch("/api/auth/logout", {
                method: "POST", credentials: "same-origin", cache: "no-store"
            });
            if (!response.ok) throw new Error("Sign out failed.");
            window.location.assign("/index.html");
        } catch (error) {
            profileMessage.textContent = error.message;
        }
    });
}

loadMemberAccount();
