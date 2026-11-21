let books = [];

const booksTable = document.getElementById("booksTable");
const searchInput = document.getElementById("searchInput");
const availabilityFilter = document.getElementById("availabilityFilter");
const bookModal = document.getElementById("bookModal");
const bookForm = document.getElementById("bookForm");
const formMessage = document.getElementById("formMessage");
const modalTitle = document.getElementById("modalTitle");
const bookIdInput = document.getElementById("bookId");
const addBookBtn = document.getElementById("addBookBtn");
const categorySelect = document.getElementById("bookCategory");
const copiesInput = document.getElementById("bookCopies");

async function loadBooks() {
    try {
        const response = await fetch("/api/books");

        if (!response.ok) {
            throw new Error("Unable to load books.");
        }

        books = await response.json();
        renderBooks();

    } catch (error) {
        console.error(error);

        booksTable.replaceChildren();

        const row = document.createElement("tr");
        const cell = document.createElement("td");

        cell.colSpan = 7;
        cell.textContent = "Unable to load books from the database.";

        row.appendChild(cell);
        booksTable.appendChild(row);

        document.getElementById("emptyMessage").hidden = true;
    }
}

function updateStatistics() {
    const totalCopies = books.reduce(
        (sum, book) => sum + book.copies,
        0
    );

    const availableCopies = books.reduce(
        (sum, book) => sum + book.availableCopies,
        0
    );

    document.getElementById("totalBooks").textContent = books.length;
    document.getElementById("totalCopies").textContent = totalCopies;
    document.getElementById("availableBooks").textContent = availableCopies;
    document.getElementById("borrowedBooks").textContent =
        totalCopies - availableCopies;
}

function renderBooks() {
    const search = searchInput.value.trim().toLowerCase();
    const filter = availabilityFilter.value;

    const filteredBooks = books.filter(book => {
        const matchesSearch =
            book.title.toLowerCase().includes(search) ||
            book.author.toLowerCase().includes(search) ||
            book.isbn.toLowerCase().includes(search);

        let matchesAvailability = true;

        if (filter === "available") {
            matchesAvailability = book.availableCopies > 0;
        }

        if (filter === "unavailable") {
            matchesAvailability = book.availableCopies === 0;
        }

        return matchesSearch && matchesAvailability;
    });

    booksTable.replaceChildren();

    document.getElementById("emptyMessage").hidden =
        filteredBooks.length > 0;

    filteredBooks.forEach(book => {
        const row = document.createElement("tr");

        const values = [
            book.title,
            book.author,
            book.isbn,
            book.category,
            book.copies,
            book.availableCopies
        ];

        values.forEach(value => {
            const cell = document.createElement("td");
            cell.textContent = value;
            row.appendChild(cell);
        });

        const actionsCell = document.createElement("td");
        const actions = document.createElement("div");

        actions.className = "action-buttons";

        const editButton = document.createElement("button");
        editButton.textContent = "Edit";
        editButton.className = "edit-btn";
        editButton.type = "button";
        editButton.addEventListener("click", () => openEditModal(book));

        const deleteButton = document.createElement("button");
        deleteButton.textContent = "Delete";
        deleteButton.className = "delete-btn";
        deleteButton.type = "button";
        deleteButton.addEventListener("click", () => deleteBook(book));

        actions.append(editButton, deleteButton);
        actionsCell.appendChild(actions);

        row.appendChild(actionsCell);
        booksTable.appendChild(row);
    });

    updateStatistics();
}

async function deleteBook(book) {
    const confirmed = confirm(
        `Are you sure you want to permanently delete "${book.title}"?`
    );

    if (!confirmed) {
        return;
    }

    try {
        const response = await fetch("/api/books", {
            method: "DELETE",
            headers: {
                "Content-Type": "application/json"
            },
            body: JSON.stringify({
                id: book.id
            })
        });

        const result = await response.json();

        if (!response.ok) {
            throw new Error(result.error || "Unable to delete book.");
        }

        await loadBooks();

        alert("Book deleted successfully!");

    } catch (error) {
        alert(error.message);
    }
}

function openAddModal() {
    bookForm.reset();
    bookIdInput.value = "";
    modalTitle.textContent = "Add New Book";
    formMessage.textContent = "";
    copiesInput.disabled = false;
    bookModal.hidden = false;

    document.getElementById("bookTitle").focus();
}

function openEditModal(book) {
    bookForm.reset();

    bookIdInput.value = book.id;
    document.getElementById("bookTitle").value = book.title;
    document.getElementById("bookAuthor").value = book.author;
    document.getElementById("bookISBN").value = book.isbn;
    categorySelect.value = book.genreID;
    copiesInput.value = book.copies;

    copiesInput.disabled = true;

    modalTitle.textContent = "Edit Book";
    formMessage.textContent = "";
    bookModal.hidden = false;

    document.getElementById("bookTitle").focus();
}

function closeModal() {
    bookModal.hidden = true;
    bookForm.reset();
    bookIdInput.value = "";
    copiesInput.disabled = false;
    formMessage.textContent = "";
}

async function loadGenres() {
    try {
        const response = await fetch("/api/books");

        if (!response.ok) {
            throw new Error("Unable to load categories.");
        }

        const data = await response.json();
        const genres = new Map();

        data.forEach(book => {
            if (book.genreID && book.category) {
                genres.set(book.genreID, book.category);
            }
        });

        categorySelect.replaceChildren();

        const placeholder = document.createElement("option");
        placeholder.value = "";
        placeholder.textContent = "Select a category";
        categorySelect.appendChild(placeholder);

        genres.forEach((name, id) => {
            const option = document.createElement("option");
            option.value = id;
            option.textContent = name;
            categorySelect.appendChild(option);
        });

        categorySelect.value = "";

    } catch (error) {
        console.error(error);
        addBookBtn.disabled = true;
        addBookBtn.title = "Unable to load book categories.";
    }
}

async function handleBookSubmit(event) {
    event.preventDefault();

    const id = bookIdInput.value;
    const title = document.getElementById("bookTitle").value.trim();
    const author = document.getElementById("bookAuthor").value.trim();
    const isbn = document.getElementById("bookISBN").value.trim();
    const genreID = categorySelect.value;
    const copies = Number(copiesInput.value);

    if (!title || !author || !isbn || !genreID) {
        formMessage.textContent = "Please complete all fields.";
        return;
    }

    if (!id && (!Number.isInteger(copies) || copies < 0 || copies > 1000)) {
        formMessage.textContent =
            "Enter a valid number of copies (0–1000).";
        return;
    }

    const duplicate = books.some(
        book => book.isbn === isbn && book.id !== id
    );

    if (duplicate) {
        formMessage.textContent =
            "A book with this ISBN already exists.";
        return;
    }

    const submitButton = bookForm.querySelector('button[type="submit"]');

    if (submitButton) {
        submitButton.disabled = true;
    }

    try {
        const response = await fetch("/api/books", {
            method: id ? "PUT" : "POST",
            headers: {
                "Content-Type": "application/json"
            },
            body: JSON.stringify(
                id
                    ? { id, title, author, isbn, genreID }
                    : { title, author, isbn, genreID, copies }
            )
        });

        const result = await response.json();

        if (!response.ok) {
            throw new Error(result.error || "Unable to save book.");
        }

        closeModal();
        await loadBooks();

    } catch (error) {
        formMessage.textContent = error.message;

    } finally {
        if (submitButton) {
            submitButton.disabled = false;
        }
    }
}

addBookBtn.disabled = false;
addBookBtn.title = "";

addBookBtn.addEventListener("click", openAddModal);

document.getElementById("closeModalBtn")
    .addEventListener("click", closeModal);

document.getElementById("cancelBtn")
    .addEventListener("click", closeModal);

bookForm.addEventListener("submit", handleBookSubmit);

searchInput.addEventListener("input", renderBooks);
availabilityFilter.addEventListener("change", renderBooks);

bookModal.addEventListener("click", event => {
    if (event.target === bookModal) {
        closeModal();
    }
});

document.addEventListener("keydown", event => {
    if (event.key === "Escape" && !bookModal.hidden) {
        closeModal();
    }
});

loadBooks();
loadGenres();