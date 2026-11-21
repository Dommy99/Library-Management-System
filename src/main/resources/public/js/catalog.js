let books = [];

const booksGrid = document.getElementById("booksGrid");
const searchInput = document.getElementById("bookSearch");
const genreFilter = document.getElementById("genreFilter");
const availabilityFilter = document.getElementById("availabilityFilter");
const resultsCount = document.getElementById("resultsCount");
const emptyMessage = document.getElementById("emptyMessage");

function displayBooks(bookList) {
    booksGrid.replaceChildren();

    resultsCount.textContent = `${bookList.length} book(s) found`;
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
            ? `${book.availableCopies} available`
            : "Checked out / unavailable";

        const button = document.createElement("button");
        button.className = "book-button";
        button.type = "button";
        button.textContent = "View Details";

        button.addEventListener("click", () => {
            window.location.href = `book-details.html?id=${encodeURIComponent(book.id)}`;
        });

        info.append(title, author, genre, isbn, status, button);
        card.append(cover, info);
        booksGrid.appendChild(card);
    });
}

function filterBooks() {
    const searchTerm = searchInput.value.trim().toLowerCase();
    const selectedGenre = genreFilter.value;
    const selectedAvailability = availabilityFilter.value;

    const filteredBooks = books.filter(book => {
        const matchesSearch = [book.title, book.author, book.isbn]
            .some(value =>
                String(value || "").toLowerCase().includes(searchTerm)
            );

        const matchesGenre =
            selectedGenre === "all" || book.genre === selectedGenre;

        const matchesAvailability =
            selectedAvailability === "all" ||
            (selectedAvailability === "available" && book.available) ||
            (selectedAvailability === "unavailable" && !book.available);

        return matchesSearch && matchesGenre && matchesAvailability;
    });

    displayBooks(filteredBooks);
}

async function loadBooksFromServer() {
    resultsCount.textContent = "Loading books from database...";
    emptyMessage.hidden = true;

    try {
        const response = await fetch("/api/books", {
            cache: "no-store"
        });

        if (!response.ok) {
            throw new Error(`Backend returned HTTP ${response.status}`);
        }

        books = await response.json();

        if (!Array.isArray(books)) {
            throw new Error("Invalid API response");
        }

        const selected = genreFilter.value;

        genreFilter.replaceChildren();
        genreFilter.add(new Option("All Genres", "all"));

        [...new Set(books.map(book => book.genre).filter(Boolean))]
            .sort()
            .forEach(name => {
                genreFilter.add(new Option(name, name));
            });

        if ([...genreFilter.options].some(option => option.value === selected)) {
            genreFilter.value = selected;
        }

        filterBooks();

    } catch (error) {
        console.error("Failed to load SQL Server catalog:", error);

        booksGrid.replaceChildren();
        resultsCount.textContent = "Could not connect to the library database.";
        emptyMessage.hidden = false;
        emptyMessage.textContent =
            "Check /api/health and confirm SQL Server is running.";
    }
}

const urlParams = new URLSearchParams(window.location.search);
const dashboardSearch = urlParams.get("search");

if (dashboardSearch) {
    searchInput.value = dashboardSearch;
}

searchInput.addEventListener("input", filterBooks);
genreFilter.addEventListener("change", filterBooks);
availabilityFilter.addEventListener("change", filterBooks);

loadBooksFromServer();