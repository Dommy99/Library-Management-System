// Library Management System
// Dashboard functionality

const searchForm = document.getElementById("searchForm");
const searchInput = document.getElementById("bookSearch");
const searchMessage = document.getElementById("searchMessage");

searchForm.addEventListener("submit", function(event) {
    event.preventDefault();

    const searchTerm = searchInput.value.trim();

    if (searchTerm === "") {
        searchMessage.textContent = "Please enter a book title, author, or ISBN.";
        return;
    }

    // Book search will be connected to the Java backend later.
    searchMessage.textContent =
        `Search for "${searchTerm}" will be available when the catalog is connected.`;
});