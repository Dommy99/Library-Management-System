// Library Management System
// Book Details Page

// Temporary sample data
const books = [
    {
        id: 1,
        title: "The Great Gatsby",
        author: "F. Scott Fitzgerald",
        genre: "Fiction",
        isbn: "9780743273565",
        available: true,
        description: "A classic novel exploring wealth, ambition, and the American Dream."
    },
    {
        id: 2,
        title: "1984",
        author: "George Orwell",
        genre: "Science Fiction",
        isbn: "9780451524935",
        available: true,
        description: "A dystopian novel about surveillance, government control, and individual freedom."
    },
    {
        id: 3,
        title: "Harry Potter and the Sorcerer's Stone",
        author: "J.K. Rowling",
        genre: "Fantasy",
        isbn: "9780590353427",
        available: false,
        description: "A young wizard discovers his magical heritage and begins his journey at Hogwarts."
    },
    {
        id: 4,
        title: "To Kill a Mockingbird",
        author: "Harper Lee",
        genre: "Fiction",
        isbn: "9780061120084",
        available: true,
        description: "A story examining justice, prejudice, and morality in the American South."
    },
    {
        id: 5,
        title: "The Hound of the Baskervilles",
        author: "Arthur Conan Doyle",
        genre: "Mystery",
        isbn: "9780140437867",
        available: true,
        description: "Sherlock Holmes investigates a mysterious death connected to a legendary hound."
    },
    {
        id: 6,
        title: "Sapiens",
        author: "Yuval Noah Harari",
        genre: "Nonfiction",
        isbn: "9780062316097",
        available: false,
        description: "An exploration of human history, from early civilizations to modern societies."
    }
];

// Get selected book ID from URL
const params = new URLSearchParams(window.location.search);
const bookId = Number(params.get("id"));

// Find selected book
const selectedBook = books.find(book => book.id === bookId);

// Page elements
const titleElement = document.getElementById("bookTitle");
const authorElement = document.getElementById("bookAuthor");
const genreElement = document.getElementById("bookGenre");
const isbnElement = document.getElementById("bookISBN");
const availabilityElement = document.getElementById("bookAvailability");
const descriptionElement = document.getElementById("bookDescription");
const borrowButton = document.getElementById("borrowButton");
const actionMessage = document.getElementById("actionMessage");

// Display selected book
if (selectedBook) {

    titleElement.textContent = selectedBook.title;
    authorElement.textContent = `By ${selectedBook.author}`;
    genreElement.textContent = selectedBook.genre;
    isbnElement.textContent = selectedBook.isbn;
    descriptionElement.textContent = selectedBook.description;

    availabilityElement.textContent = selectedBook.available
        ? "Available"
        : "Checked Out";

    availabilityElement.className = selectedBook.available
        ? "available"
        : "unavailable";

    borrowButton.disabled = !selectedBook.available;

    if (!selectedBook.available) {
        borrowButton.textContent = "Currently Unavailable";
    }

} else {

    titleElement.textContent = "Book Not Found";
    descriptionElement.textContent =
        "The requested book could not be found.";

    borrowButton.disabled = true;
}

// Borrow button
borrowButton.addEventListener("click", function() {

    if (!selectedBook || !selectedBook.available) {
        return;
    }

    // Actual borrowing will be handled by the Java backend.
    actionMessage.textContent =
        `Borrowing "${selectedBook.title}" will be available when the backend is connected.`;
});