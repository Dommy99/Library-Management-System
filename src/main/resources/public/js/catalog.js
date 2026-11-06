// Library Management System
// Book Catalog

// Temporary sample data.
// Replace with Java API responses when backend integration is ready.

const books = [
    {
        id: 1,
        title: "The Great Gatsby",
        author: "F. Scott Fitzgerald",
        genre: "Fiction",
        isbn: "9780743273565",
        available: true
    },
    {
        id: 2,
        title: "1984",
        author: "George Orwell",
        genre: "Science Fiction",
        isbn: "9780451524935",
        available: true
    },
    {
        id: 3,
        title: "Harry Potter and the Sorcerer's Stone",
        author: "J.K. Rowling",
        genre: "Fantasy",
        isbn: "9780590353427",
        available: false
    },
    {
        id: 4,
        title: "To Kill a Mockingbird",
        author: "Harper Lee",
        genre: "Fiction",
        isbn: "9780061120084",
        available: true
    },
    {
        id: 5,
        title: "The Hound of the Baskervilles",
        author: "Arthur Conan Doyle",
        genre: "Mystery",
        isbn: "9780140437867",
        available: true
    },
    {
        id: 6,
        title: "Sapiens",
        author: "Yuval Noah Harari",
        genre: "Nonfiction",
        isbn: "9780062316097",
        available: false
    }
];

const booksGrid = document.getElementById("booksGrid");
const searchInput = document.getElementById("bookSearch");
const genreFilter = document.getElementById("genreFilter");
const availabilityFilter = document.getElementById("availabilityFilter");
const resultsCount = document.getElementById("resultsCount");
const emptyMessage = document.getElementById("emptyMessage");

// Display books on the page
function displayBooks(bookList) {

    booksGrid.replaceChildren();

    resultsCount.textContent =
        `${bookList.length} book(s) found`;

    emptyMessage.hidden = bookList.length !== 0;

    bookList.forEach(book => {

        const card = document.createElement("article");
        card.className = "book-card";

        const cover = document.createElement("div");
        cover.className = "book-cover";
        cover.textContent = "📚";

        const info = document.createElement("div");
        info.className = "book-info";

        const title = document.createElement("h3");
        title.textContent = book.title;

        const author = document.createElement("p");
        author.className = "book-author";
        author.textContent = `By ${book.author}`;

        const genre = document.createElement("p");
        genre.className = "book-genre";
        genre.textContent = `Genre: ${book.genre}`;

        const isbn = document.createElement("p");
        isbn.className = "book-isbn";
        isbn.textContent = `ISBN: ${book.isbn}`;

        const status = document.createElement("span");
        status.className = book.available
            ? "book-status available"
            : "book-status unavailable";

        status.textContent = book.available
            ? "Available"
            : "Checked Out";

        const button = document.createElement("button");
        button.className = "book-button";
        button.type = "button";
        button.textContent = book.available
            ? "View Details"
            : "Currently Unavailable";

        button.disabled = !book.available;

        button.addEventListener("click", () => {
            // Book details page will be implemented next.
            window.alert(
                `Book details for "${book.title}" are coming soon.`
            );
        });

        info.append(
            title,
            author,
            genre,
            isbn,
            status,
            button
        );

        card.append(cover, info);
        booksGrid.appendChild(card);
    });
}

// Search and filter books
function filterBooks() {

    const searchTerm = searchInput.value.trim().toLowerCase();
    const selectedGenre = genreFilter.value;
    const selectedAvailability = availabilityFilter.value;

    const filteredBooks = books.filter(book => {

        const matchesSearch =
            book.title.toLowerCase().includes(searchTerm) ||
            book.author.toLowerCase().includes(searchTerm) ||
            book.isbn.includes(searchTerm);

        const matchesGenre =
            selectedGenre === "all" ||
            book.genre === selectedGenre;

        const matchesAvailability =
            selectedAvailability === "all" ||
            (selectedAvailability === "available" && book.available) ||
            (selectedAvailability === "unavailable" && !book.available);

        return matchesSearch &&
            matchesGenre &&
            matchesAvailability;
    });

    displayBooks(filteredBooks);
}

// Event listeners
searchInput.addEventListener("input", filterBooks);
genreFilter.addEventListener("change", filterBooks);
availabilityFilter.addEventListener("change", filterBooks);

// Initial page load
displayBooks(books);