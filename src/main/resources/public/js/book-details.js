const params = new URLSearchParams(window.location.search);
const bookId = params.get("id");

const titleElement = document.getElementById("bookTitle");
const authorElement = document.getElementById("bookAuthor");
const genreElement = document.getElementById("bookGenre");
const isbnElement = document.getElementById("bookISBN");
const availabilityElement = document.getElementById("bookAvailability");
const descriptionElement = document.getElementById("bookDescription");
const borrowButton = document.getElementById("borrowButton");
const actionMessage = document.getElementById("actionMessage");

let selectedBook = null;
let loggedIn = false;

borrowButton.disabled = true;

async function checkLogin() {
    try {
        const response = await fetch("/api/me", {
            cache: "no-store"
        });

        loggedIn = response.ok;
    } catch (error) {
        loggedIn = false;
    }
}

async function loadBookDetails() {
    try {
        const response = await fetch("/api/books", {
            cache: "no-store"
        });

        if (!response.ok) {
            throw new Error("Unable to load books.");
        }

        const books = await response.json();

        selectedBook = books.find(book => String(book.id) === bookId);

        if (!selectedBook) {
            throw new Error("Book not found.");
        }

        titleElement.textContent = selectedBook.title;
        authorElement.textContent = `By ${selectedBook.author}`;
        genreElement.textContent = selectedBook.genre;
        isbnElement.textContent = selectedBook.isbn;

        descriptionElement.textContent =
            "Book description is not available.";

        availabilityElement.textContent = selectedBook.available
            ? `${selectedBook.availableCopies} copy/copies available`
            : "Currently unavailable";

        availabilityElement.className = selectedBook.available
            ? "available"
            : "unavailable";

        await checkLogin();

        if (!selectedBook.available) {
            borrowButton.textContent = "Unavailable";
            borrowButton.disabled = true;
            actionMessage.textContent = "No copies are currently available.";
            return;
        }

        if (!loggedIn) {
            borrowButton.textContent = "Sign In to Borrow";
            borrowButton.disabled = false;
            actionMessage.textContent =
                "You must sign in before borrowing a book.";
            return;
        }

        borrowButton.textContent = "Borrow Book";
        borrowButton.disabled = false;
        actionMessage.textContent = "";

    } catch (error) {
        titleElement.textContent = "Book Not Found";
        descriptionElement.textContent =
            "Unable to load book details from the database.";

        borrowButton.disabled = true;
        actionMessage.textContent = error.message;

        console.error(error);
    }
}

async function borrowBook() {
    if (!selectedBook) {
        return;
    }

    if (!loggedIn) {
        window.location.href = "index.html";
        return;
    }

    const confirmed = window.confirm(
        `Borrow "${selectedBook.title}" for 21 days?`
    );

    if (!confirmed) {
        return;
    }

    borrowButton.disabled = true;
    borrowButton.textContent = "Borrowing...";
    actionMessage.textContent = "";

    try {
        const response = await fetch("/api/borrow", {
            method: "POST",
            headers: {
                "Content-Type": "application/json"
            },
            body: JSON.stringify({
                bookID: selectedBook.id
            })
        });

        const result = await response.json();

        if (!response.ok) {
            throw new Error(result.error || "Unable to borrow book.");
        }

        actionMessage.textContent =
            "Book borrowed successfully! Your due date is 21 days from today.";

        borrowButton.textContent = "View My Borrowed Books";
        borrowButton.disabled = false;

        borrowButton.removeEventListener("click", borrowBook);

        borrowButton.addEventListener("click", () => {
            window.location.href = "borrowed.html";
        });

        const availabilityResponse = await fetch("/api/books", {
            cache: "no-store"
        });

        if (availabilityResponse.ok) {
            const updatedBooks = await availabilityResponse.json();

            const updatedBook = updatedBooks.find(
                book => String(book.id) === bookId
            );

            if (updatedBook) {
                availabilityElement.textContent =
                    `${updatedBook.availableCopies} copy/copies available`;

                availabilityElement.className = updatedBook.available
                    ? "available"
                    : "unavailable";
            }
        }

    } catch (error) {
        actionMessage.textContent = error.message;

        borrowButton.disabled = false;
        borrowButton.textContent = "Borrow Book";
    }
}

borrowButton.addEventListener("click", borrowBook);

loadBookDetails();