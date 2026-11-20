const signupForm = document.getElementById("signupForm");
const message = document.getElementById("message");
const signupButton = document.getElementById("signupButton");

function showMessage(text, type) {
    message.textContent = text;
    message.className = "message " + type;
}

signupForm.addEventListener("submit", async function (event) {
    event.preventDefault();

    const fullName = document.getElementById("fullName").value.trim();
    const email = document.getElementById("email").value.trim();
    const password = document.getElementById("password").value;
    const confirmPassword = document.getElementById("confirmPassword").value;
    const terms = document.getElementById("terms").checked;

    message.className = "message";
    message.textContent = "";

    if (!fullName || !email || !password || !confirmPassword) {
        showMessage("Please complete all fields.", "error");
        return;
    }

    if (password.length < 8) {
        showMessage("Password must be at least 8 characters.", "error");
        return;
    }

    if (password !== confirmPassword) {
        showMessage("Passwords do not match.", "error");
        return;
    }

    if (!terms) {
        showMessage("Please agree to the terms and conditions.", "error");
        return;
    }

    signupButton.disabled = true;
    signupButton.textContent = "Creating Account...";

    try {
        const response = await fetch("/api/register", {
            method: "POST",
            headers: {
                "Content-Type": "application/json"
            },
            body: JSON.stringify({
                fullName: fullName,
                email: email,
                password: password
            })
        });

        const result = await response.json();

        if (!response.ok) {
            showMessage(result.error || "Registration failed.", "error");
            return;
        }

        showMessage("Account created successfully! Redirecting to login...", "success");

        signupForm.reset();

        setTimeout(function () {
            window.location.href = "index.html";
        }, 2000);

    } catch (error) {
        showMessage("Unable to connect to the server.", "error");
    } finally {
        signupButton.disabled = false;
        signupButton.textContent = "Create Account";
    }
});