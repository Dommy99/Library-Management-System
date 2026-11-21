const searchForm = document.getElementById("searchForm");
const searchInput = document.getElementById("bookSearch");
const searchMessage = document.getElementById("searchMessage");
const availableBooks = document.getElementById("availableBooks");

async function loadDashboard() {
    try {
        const response = await fetch("/api/books");

        if (!response.ok) {
            throw new Error("Unable to load books");
        }

        const books = await response.json();

        const availableCount = books.reduce((total, book) => {
            return total + (book.availableCopies || 0);
        }, 0);

        availableBooks.textContent = availableCount.toLocaleString();

    } catch (error) {
        availableBooks.textContent = "N/A";
        console.error("Dashboard error:", error);
    }
}

searchForm.addEventListener("submit", function(event) {
    event.preventDefault();

    const searchTerm = searchInput.value.trim();

    if (!searchTerm) {
        searchMessage.textContent = "Please enter a book title, author, or ISBN.";
        return;
    }

    window.location.href = "catalog.html?search=" + encodeURIComponent(searchTerm);
});

loadDashboard();