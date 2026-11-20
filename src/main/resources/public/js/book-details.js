// Stage 1 integration: load the selected book from the real database-backed API.
const params = new URLSearchParams(window.location.search);
const bookId = params.get("id"); // SQL Server IDs such as B1 are STRINGS.
const titleElement = document.getElementById("bookTitle");
const authorElement = document.getElementById("bookAuthor");
const genreElement = document.getElementById("bookGenre");
const isbnElement = document.getElementById("bookISBN");
const availabilityElement = document.getElementById("bookAvailability");
const descriptionElement = document.getElementById("bookDescription");
const borrowButton = document.getElementById("borrowButton");
const actionMessage = document.getElementById("actionMessage");
borrowButton.disabled = true; // No authenticated checkout API has been implemented.

async function loadBookDetails() {
    try {
        const response = await fetch("/api/books", {cache: "no-store"});
        if (!response.ok) throw new Error(`HTTP ${response.status}`);
        const books = await response.json();
        const selectedBook = books.find(book => String(book.id) === bookId);
        if (!selectedBook) throw new Error("Book not found");
        titleElement.textContent = selectedBook.title;
        authorElement.textContent = `By ${selectedBook.author}`;
        genreElement.textContent = selectedBook.genre;
        isbnElement.textContent = selectedBook.isbn;
        descriptionElement.textContent = "Book description is not stored in the current backend.";
        availabilityElement.textContent = selectedBook.available
            ? `${selectedBook.availableCopies} copy/copies available` : "Currently unavailable";
        availabilityElement.className = selectedBook.available ? "available" : "unavailable";
        borrowButton.textContent = "Checkout not connected yet";
        actionMessage.textContent = "Catalog data is live. Checkout functionality needs an authenticated web API.";
    } catch (error) {
        titleElement.textContent = "Book Not Found / Database Unavailable";
        descriptionElement.textContent = "Unable to load book details from the Java backend.";
        actionMessage.textContent = "Check /api/health and the book ID.";
        console.error(error);
    }
}
loadBookDetails();
