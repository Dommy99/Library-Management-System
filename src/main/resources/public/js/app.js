"use strict";
// Sign in with Jai's SQL Server LibraryUser accounts, not demo credentials.
const loginForm = document.getElementById("loginForm");
const message = document.getElementById("message");
const signInButton = loginForm.querySelector('button[type="submit"]');

loginForm.addEventListener("submit", async event => {
    event.preventDefault();
    const username = document.getElementById("username").value.trim();
    const passwordInput = document.getElementById("password");
    if (!username || !passwordInput.value) {
        message.textContent = "Please enter your username and password.";
        return;
    }
    signInButton.disabled = true;
    message.textContent = "Signing in...";
    try {
        const response = await fetch("/api/auth/login", {
            method: "POST",
            credentials: "same-origin",
            cache: "no-store",
            headers: { "Content-Type": "application/x-www-form-urlencoded;charset=UTF-8" },
            body: new URLSearchParams({ username, password: passwordInput.value }).toString()
        });
        const result = await response.json();
        if (!response.ok) throw new Error(result.error || "Unable to sign in.");
        passwordInput.value = "";
        if (result.role === "Member") {
            window.location.assign("/account.html");
        } else if (result.role === "Employee" || result.role === "Admin") {
            window.location.assign("/manage-books.html");
        } else {
            throw new Error("This account role is not supported.");
        }
    } catch (error) {
        passwordInput.value = "";
        message.textContent = error.message;
    } finally {
        signInButton.disabled = false;
    }
});
