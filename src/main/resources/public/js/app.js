const loginForm = document.getElementById("loginForm");
const message = document.getElementById("message");

loginForm.addEventListener("submit", async function(event) {
    event.preventDefault();

    const username = document.getElementById("username").value.trim();
    const password = document.getElementById("password").value;

    if (!username || !password) {
        message.textContent = "Please enter your email and password.";
        return;
    }

    const button = loginForm.querySelector("button");
    button.disabled = true;
    button.textContent = "Signing In...";
    message.textContent = "";

    try {
        const response = await fetch("/api/login", {
            method: "POST",
            headers: {
                "Content-Type": "application/json"
            },
            body: JSON.stringify({
                username: username,
                password: password
            })
        });

        const result = await response.json();

        if (!response.ok) {
            message.textContent = result.error || "Login failed.";
            return;
        }

        if (result.roleID === 3) {
            window.location.href = "admin.html";
        } else if (result.roleID === 2) {
            window.location.href = "admin.html";
        } else {
            window.location.href = "dashboard.html";
        }

    } catch (error) {
        message.textContent = "Unable to connect to the server.";
    } finally {
        button.disabled = false;
        button.textContent = "Sign In";
    }
});