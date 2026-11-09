// Library Management System
// Book Management

const STORAGE_KEY = "libraryAdminBooksV1";

// Sample inventory
const sampleBooks = [
    {
        id: 1,
        title: "The Great Gatsby",
        author: "F. Scott Fitzgerald",
        isbn: "9780743273565",
        category: "Fiction",
        copies: 5,
        available: 3
    },
    {
        id: 2,
        title: "1984",
        author: "George Orwell",
        isbn: "9780451524935",
        category: "Fiction",
        copies: 4,
        available: 2
    },
    {
        id: 3,
        title: "Harry Potter and the Sorcerer's Stone",
        author: "J.K. Rowling",
        isbn: "9780590353427",
        category: "Fantasy",
        copies: 6,
        available: 4
    },
    {
        id: 4,
        title: "To Kill a Mockingbird",
        author: "Harper Lee",
        isbn: "9780061120084",
        category: "Fiction",
        copies: 3,
        available: 3
    },
    {
        id: 5,
        title: "The Hound of the Baskervilles",
        author: "Arthur Conan Doyle",
        isbn: "9780140437867",
        category: "Mystery",
        copies: 4,
        available: 2
    },
    {
        id: 6,
        title: "Sapiens",
        author: "Yuval Noah Harari",
        isbn: "9780062316097",
        category: "History",
        copies: 5,
        available: 4
    }
];

// Load books from localStorage
function loadBooks() {

    const saved = localStorage.getItem(STORAGE_KEY);

    if (saved !== null) {
        try {
            const parsed = JSON.parse(saved);

            if (Array.isArray(parsed)) {
                return parsed;
            }
        } catch (error) {
            console.error("Unable to load books:", error);
        }
    }

    return sampleBooks.map(book => ({ ...book }));
}

let books = loadBooks();

// DOM Elements
const booksTable = document.getElementById("booksTable");

const searchInput = document.getElementById("searchInput");

const availabilityFilter =
    document.getElementById("availabilityFilter");

const bookModal = document.getElementById("bookModal");

const bookForm = document.getElementById("bookForm");

const formMessage = document.getElementById("formMessage");

const modalTitle = document.getElementById("modalTitle");

const bookIdInput = document.getElementById("bookId");

let lastFocusedElement = null;

// Save books
function saveBooks() {

    localStorage.setItem(
        STORAGE_KEY,
        JSON.stringify(books)
    );
}

// Update statistics
function updateStatistics() {

    const totalCopies = books.reduce(
        (sum, book) => sum + book.copies,
        0
    );

    const availableCopies = books.reduce(
        (sum, book) => sum + book.available,
        0
    );

    document.getElementById("totalBooks").textContent =
        books.length;

    document.getElementById("totalCopies").textContent =
        totalCopies;

    document.getElementById("availableBooks").textContent =
        availableCopies;

    document.getElementById("borrowedBooks").textContent =
        totalCopies - availableCopies;
}

// Render books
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
            matchesAvailability = book.available > 0;
        }

        if (filter === "unavailable") {
            matchesAvailability = book.available === 0;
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
            book.available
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

        editButton.addEventListener("click", () => {
            openEditModal(book.id);
        });

        const deleteButton = document.createElement("button");
        deleteButton.textContent = "Delete";
        deleteButton.className = "delete-btn";
        deleteButton.type = "button";

        deleteButton.addEventListener("click", () => {
            deleteBook(book.id);
        });

        actions.append(editButton, deleteButton);
        actionsCell.appendChild(actions);

        row.appendChild(actionsCell);
        booksTable.appendChild(row);
    });

    updateStatistics();
}

// Open modal
function openModal() {

    lastFocusedElement = document.activeElement;

    bookModal.hidden = false;

    document.getElementById("bookTitle").focus();
}

// Close modal
function closeModal() {

    bookModal.hidden = true;

    bookForm.reset();

    bookIdInput.value = "";

    formMessage.textContent = "";

    if (lastFocusedElement) {
        lastFocusedElement.focus();
    }
}

// Add book
function openAddModal() {

    bookForm.reset();

    bookIdInput.value = "";

    modalTitle.textContent = "Add New Book";

    formMessage.textContent = "";

    openModal();
}

// Edit book
function openEditModal(id) {

    const book = books.find(book => book.id === id);

    if (!book) {
        return;
    }

    bookIdInput.value = book.id;

    document.getElementById("bookTitle").value =
        book.title;

    document.getElementById("bookAuthor").value =
        book.author;

    document.getElementById("bookISBN").value =
        book.isbn;

    document.getElementById("bookCategory").value =
        book.category;

    document.getElementById("bookCopies").value =
        book.copies;

    modalTitle.textContent = "Edit Book";

    formMessage.textContent = "";

    openModal();
}

// Save form
function handleBookSubmit(event) {

    event.preventDefault();

    const id = bookIdInput.value;

    const title =
        document.getElementById("bookTitle").value.trim();

    const author =
        document.getElementById("bookAuthor").value.trim();

    const isbn =
        document.getElementById("bookISBN").value.trim();

    const category =
        document.getElementById("bookCategory").value;

    const copies = Number(
        document.getElementById("bookCopies").value
    );

    if (!title || !author || !isbn || !category) {
        formMessage.textContent =
            "Please complete all fields.";
        return;
    }

    if (!Number.isInteger(copies) ||
        copies < 0 ||
        copies > 100000) {

        formMessage.textContent =
            "Enter a valid number of copies.";
        return;
    }

    // Check duplicate ISBN
    const duplicate = books.some(book =>
        book.isbn === isbn &&
        String(book.id) !== id
    );

    if (duplicate) {
        formMessage.textContent =
            "A book with this ISBN already exists.";
        return;
    }

    if (id) {

        // Update existing book
        const book = books.find(
            book => String(book.id) === id
        );

        if (!book) {
            return;
        }

        const borrowedCopies =
            book.copies - book.available;

        if (copies < borrowedCopies) {
            formMessage.textContent =
                "Total copies cannot be less than borrowed copies.";
            return;
        }

        book.title = title;
        book.author = author;
        book.isbn = isbn;
        book.category = category;
        book.copies = copies;
        book.available = copies - borrowedCopies;

    } else {

        // Create new book
        const newId = books.length
            ? Math.max(...books.map(book => book.id)) + 1
            : 1;

        books.push({
            id: newId,
            title,
            author,
            isbn,
            category,
            copies,
            available: copies
        });
    }

    saveBooks();
    renderBooks();
    closeModal();
}

// Delete book
function deleteBook(id) {

    const book = books.find(book => book.id === id);

    if (!book) {
        return;
    }

    const borrowedCopies =
        book.copies - book.available;

    if (borrowedCopies > 0) {
        alert(
            "This book has borrowed copies and cannot be deleted."
        );
        return;
    }

    const confirmed = confirm(
        `Are you sure you want to delete "${book.title}"?`
    );

    if (!confirmed) {
        return;
    }

    books = books.filter(book => book.id !== id);

    saveBooks();
    renderBooks();
}

// Event listeners
document.getElementById("addBookBtn")
    .addEventListener("click", openAddModal);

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

// Initialize
renderBooks();