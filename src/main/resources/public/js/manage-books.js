// Library Management System
// Role bridge: public member catalog; staff-only Add, Edit, Delete Book
// No sample books or localStorage: SQL Server is the source of truth.
"use strict";

let books = [];
let staffAuthenticated = false;
let genresLoaded = false;
let lastFocusedElement = null;

const booksTable = document.getElementById("booksTable");
const searchInput = document.getElementById("searchInput");
const availabilityFilter = document.getElementById("availabilityFilter");
const emptyMessage = document.getElementById("emptyMessage");
const addBookButton = document.getElementById("addBookBtn");
const bookModal = document.getElementById("bookModal");
const bookForm = document.getElementById("bookForm");
const formMessage = document.getElementById("formMessage");
const genreSelect = document.getElementById("bookCategory");

// Account access comes from LibraryUser + Role in SQL Server, not an environment password.
const staffPanel = document.createElement("section");
staffPanel.className = "content-card";
staffPanel.setAttribute("aria-label", "Account access");
const staffHeading = document.createElement("h2");
staffHeading.textContent = "Library account";
const staffDescription = document.createElement("p");
staffDescription.textContent = "Sign in with your library username and password.";
const staffLoginLink = document.createElement("a");
staffLoginLink.href = "/index.html";
staffLoginLink.textContent = "Sign in";
const staffLogoutButton = document.createElement("button");
staffLogoutButton.type = "button";
staffLogoutButton.className = "secondary-btn";
staffLogoutButton.textContent = "Sign out";
staffLogoutButton.hidden = true;
const staffMessage = document.createElement("p");
staffMessage.setAttribute("role", "status");
const memberCatalogLink = document.createElement("a");
memberCatalogLink.href = "/catalog.html";
memberCatalogLink.textContent = "Browse the catalog";
memberCatalogLink.style.display = "inline-block";
memberCatalogLink.style.marginRight = "1rem";
staffPanel.append(staffHeading, staffDescription, memberCatalogLink, staffLoginLink, staffLogoutButton, staffMessage);
document.querySelector(".page-header").after(staffPanel);
let currentRole = "Guest";
let currentUsername = "";

function updateStaffControls() {
    addBookButton.disabled = !(staffAuthenticated && genresLoaded);
    addBookButton.title = addBookButton.disabled
        ? "Sign in as an Employee or Admin to add books."
        : "Add a new book to SQL Server";
    staffLoginLink.hidden = currentRole !== "Guest";
    staffLogoutButton.hidden = currentRole === "Guest";
    staffDescription.textContent = currentRole === "Guest"
        ? "Browse as a guest, or sign in with a library account."
        : `Signed in as ${currentUsername} (${currentRole}). `
            + (staffAuthenticated ? "Inventory editing is available." : "Inventory editing requires Employee or Admin access.");
    renderBooks();
}

async function requestJson(url, options = {}) {
    const response = await fetch(url, {
        cache: "no-store",
        credentials: "same-origin",
        ...options
    });
    let result = null;
    try {
        result = await response.json();
    } catch (_) {
        // Non-JSON or empty responses are handled by the status check.
    }
    if (!response.ok) {
        throw new Error(result?.error || `Request failed (HTTP ${response.status}).`);
    }
    return result;
}

async function loadStaffStatus() {
    try {
        const status = await requestJson("/api/auth/status");
        currentRole = status.authenticated ? String(status.role) : "Guest";
        currentUsername = status.authenticated ? String(status.username) : "";
        staffAuthenticated = Boolean(status.canManageBooks);
        staffMessage.textContent = status.authenticated
            ? `Account: ${currentUsername}` : "Not signed in.";
    } catch (error) {
        staffAuthenticated = false;
        currentRole = "Guest";
        currentUsername = "";
        staffMessage.textContent = "Unable to check your session: " + error.message;
    }
    updateStaffControls();
}

staffLogoutButton.addEventListener("click", async () => {
    try {
        await requestJson("/api/auth/logout", { method: "POST" });
        currentRole = "Guest";
        currentUsername = "";
        staffAuthenticated = false;
        staffMessage.textContent = "Signed out.";
        updateStaffControls();
    } catch (error) {
        staffMessage.textContent = error.message;
    }
});

async function loadGenres() {
    try {
        const genres = await requestJson("/api/genres");
        if (!Array.isArray(genres)) throw new Error("Invalid genre response.");
        genreSelect.replaceChildren();
        genreSelect.add(new Option("Select Category", ""));
        for (const genre of genres) {
            genreSelect.add(new Option(genre.name, genre.id));
        }
        genresLoaded = genres.length > 0;
    } catch (error) {
        genresLoaded = false;
        console.error("Could not load genres:", error);
        staffMessage.textContent = "Unable to load genres: " + error.message;
    }
    updateStaffControls();
}

async function loadBooksFromDatabase() {
    try {
        const data = await requestJson("/api/books");
        if (!Array.isArray(data)) throw new Error("Unexpected books response.");
        books = data.map(book => ({
            id: String(book.id),
            title: String(book.title ?? ""),
            author: String(book.author ?? ""),
            isbn: String(book.isbn ?? ""),
            category: String(book.category ?? "Unknown"),
            genreID: String(book.genreID ?? ""),
            copies: Number(book.copies) || 0,
            available: Number(book.availableCopies) || 0
        }));
        renderBooks();
    } catch (error) {
        console.error("Database loading error:", error);
        books = [];
        renderBooks();
        emptyMessage.textContent = "Unable to load books from SQL Server: " + error.message;
        emptyMessage.hidden = false;
    }
}

function updateStatistics() {
    const copies = books.reduce((sum, book) => sum + book.copies, 0);
    const available = books.reduce((sum, book) => sum + book.available, 0);
    document.getElementById("totalBooks").textContent = books.length;
    document.getElementById("totalCopies").textContent = copies;
    document.getElementById("availableBooks").textContent = available;
    document.getElementById("borrowedBooks").textContent = Math.max(0, copies - available);
}

// "Not available" includes borrowed and other unavailable copies.
// Make the existing statistics heading accurate without modifying the HTML file.
const unavailableHeading = document.getElementById("borrowedBooks").previousElementSibling;
if (unavailableHeading && unavailableHeading.tagName === "H3") {
    unavailableHeading.textContent = "Unavailable Copies";
}

function renderBooks() {
    const search = searchInput.value.trim().toLowerCase();
    const filter = availabilityFilter.value;
    const filtered = books.filter(book => {
        const matchesSearch = [book.title, book.author, book.isbn, book.category]
            .some(value => value.toLowerCase().includes(search));
        const matchesStatus = filter === "all"
            || (filter === "available" && book.available > 0)
            || (filter === "unavailable" && book.available === 0);
        return matchesSearch && matchesStatus;
    });

    booksTable.replaceChildren();
    emptyMessage.textContent = books.length === 0
        ? "No books found."
        : "No books match your search or filter.";
    emptyMessage.hidden = filtered.length > 0;

    for (const book of filtered) {
        const row = document.createElement("tr");
        for (const value of [
            book.title, book.author, book.isbn, book.category, book.copies, book.available
        ]) {
            const cell = document.createElement("td");
            cell.textContent = value;
            row.appendChild(cell);
        }

        const actionsCell = document.createElement("td");
        const actions = document.createElement("div");
        actions.className = "action-buttons";
        const editButton = document.createElement("button");
        editButton.type = "button";
        editButton.textContent = "Edit";
        editButton.className = "edit-btn";
        editButton.disabled = !(staffAuthenticated && genresLoaded);
        editButton.title = editButton.disabled
            ? "Sign in as an Employee or Admin to edit books."
            : "Edit book details and copy count";
        editButton.addEventListener("click", () => openEditModal(book.id));

        const deleteButton = document.createElement("button");
        deleteButton.type = "button";
        deleteButton.textContent = "Delete";
        deleteButton.className = "delete-btn";
        deleteButton.disabled = !staffAuthenticated;
        deleteButton.title = deleteButton.disabled
            ? "Sign in as an Employee or Admin to delete books."
            : "Permanently delete this title and its eligible copies";
        deleteButton.addEventListener("click", () => deleteBook(book.id));
        actions.append(editButton, deleteButton);
        actionsCell.appendChild(actions);
        row.appendChild(actionsCell);
        booksTable.appendChild(row);
    }
    updateStatistics();
}

function openAddModal() {
    if (!staffAuthenticated || !genresLoaded) return;
    lastFocusedElement = document.activeElement;
    bookForm.reset();
    document.getElementById("bookId").value = "";
    document.getElementById("modalTitle").textContent = "Add New Book";
    formMessage.textContent = "";
    bookModal.hidden = false;
    document.getElementById("bookTitle").focus();
}

function openEditModal(id) {
    if (!staffAuthenticated || !genresLoaded) return;
    const book = books.find(item => item.id === id);
    if (!book) return;

    lastFocusedElement = document.activeElement;
    bookForm.reset();
    document.getElementById("bookId").value = book.id;
    document.getElementById("bookTitle").value = book.title;
    document.getElementById("bookAuthor").value = book.author;
    document.getElementById("bookISBN").value = book.isbn;
    genreSelect.value = book.genreID;
    document.getElementById("bookCopies").value = String(book.copies);
    document.getElementById("modalTitle").textContent = "Edit Book";
    formMessage.textContent = "";
    bookModal.hidden = false;
    document.getElementById("bookTitle").focus();
}

function closeModal() {
    bookModal.hidden = true;
    bookForm.reset();
    formMessage.textContent = "";
    if (lastFocusedElement) lastFocusedElement.focus();
}

async function handleBookSubmit(event) {
    event.preventDefault();
    if (!staffAuthenticated) {
        formMessage.textContent = "Employee or Admin sign-in required.";
        return;
    }

    const bookID = document.getElementById("bookId").value.trim();
    const title = document.getElementById("bookTitle").value.trim();
    const author = document.getElementById("bookAuthor").value.trim();
    const isbn = document.getElementById("bookISBN").value.trim();
    const genreID = genreSelect.value;
    const copies = Number(document.getElementById("bookCopies").value);
    if (!title || !author || !isbn || !genreID) {
        formMessage.textContent = "Please complete all fields.";
        return;
    }
    if (!Number.isInteger(copies) || copies < 0 || copies > 100000) {
        formMessage.textContent = "Enter a valid number of copies (0–100000).";
        return;
    }
    if (books.some(book => book.isbn === isbn && book.id !== bookID)) {
        formMessage.textContent = "A book with that ISBN already exists.";
        return;
    }

    const submitButton = bookForm.querySelector('button[type="submit"]');
    submitButton.disabled = true;
    formMessage.textContent = bookID
        ? "Updating book in SQL Server..."
        : "Saving to SQL Server...";
    try {
        const result = await requestJson("/api/books", {
            method: bookID ? "PUT" : "POST",
            headers: { "Content-Type": "application/x-www-form-urlencoded;charset=UTF-8" },
            body: new URLSearchParams({
                ...(bookID ? { id: bookID } : {}),
                title, author, isbn, genreID, copies: String(copies)
            }).toString()
        });
        closeModal();
        await loadBooksFromDatabase();
        staffMessage.textContent = bookID
            ? `Book ${result.id} updated successfully.`
            : `Book ${result.id} added successfully.`;
    } catch (error) {
        formMessage.textContent = error.message;
        if (error.message.includes("Sign in") || error.message.includes("access required")) await loadStaffStatus();
    } finally {
        submitButton.disabled = false;
    }
}


// Permanently delete only titles that the server confirms are safe to remove.
// The API blocks deletion if any copy is unavailable or has borrowing history.
async function deleteBook(id) {
    if (!staffAuthenticated) {
        staffMessage.textContent = "Employee or Admin sign-in required.";
        return;
    }
    const book = books.find(item => item.id === id);
    if (!book) return;

    const approved = confirm(
        `Permanently delete "${book.title}" and all its eligible copies?\n\n` +
        `This action cannot be undone. Books with borrowing history cannot be deleted.`
    );
    if (!approved) return;

    // Disable the row while the request is processing, preventing double clicks.
    const tableButtons = booksTable.querySelectorAll("button");
    tableButtons.forEach(button => { button.disabled = true; });
    staffMessage.textContent = `Deleting "${book.title}" from SQL Server...`;
    try {
        await requestJson("/api/books", {
            method: "DELETE",
            headers: { "Content-Type": "application/x-www-form-urlencoded;charset=UTF-8" },
            body: new URLSearchParams({ id }).toString()
        });
        await loadBooksFromDatabase();
        staffMessage.textContent = `Book "${book.title}" deleted successfully.`;
    } catch (error) {
        staffMessage.textContent = `Delete failed: ${error.message}`;
        if (error.message.includes("Sign in") || error.message.includes("access required")) await loadStaffStatus();
        renderBooks();
    }
}

addBookButton.addEventListener("click", openAddModal);
document.getElementById("closeModalBtn").addEventListener("click", closeModal);
document.getElementById("cancelBtn").addEventListener("click", closeModal);
bookForm.addEventListener("submit", handleBookSubmit);
searchInput.addEventListener("input", renderBooks);
availabilityFilter.addEventListener("change", renderBooks);
bookModal.addEventListener("click", event => {
    if (event.target === bookModal) closeModal();
});
document.addEventListener("keydown", event => {
    if (event.key === "Escape" && !bookModal.hidden) closeModal();
});

// Initialize: inventory stays read-only until staff authentication succeeds.
addBookButton.disabled = true;
bookModal.hidden = true;
loadStaffStatus();
loadGenres();
loadBooksFromDatabase();
