function showError(message) {
  const alertEl = document.getElementById("alert");
  alertEl.textContent = message;
  alertEl.classList.remove("d-none");
}

async function loadBranding() {
  try {
    const res = await fetch("/api/config");
    const data = await res.json();
    document.getElementById("brand").textContent = data.sitename;
    document.getElementById("page-title").textContent = data.sitename;
  } catch (e) {
    // Fall back to the default text already in the HTML.
  }
}
loadBranding();

const loginForm = document.getElementById("login-form");
if (loginForm) {
  loginForm.addEventListener("submit", async (e) => {
    e.preventDefault();
    const username = document.getElementById("username").value.trim();
    const password = document.getElementById("password").value;

    const res = await fetch("/api/auth/login", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ username, password })
    });

    if (res.ok) {
      window.location.href = "/index.html";
    } else {
      const data = await res.json().catch(() => ({}));
      showError(data.error || "Invalid username or password");
    }
  });
}

const signupForm = document.getElementById("signup-form");
if (signupForm) {
  signupForm.addEventListener("submit", async (e) => {
    e.preventDefault();
    const username = document.getElementById("username").value.trim();
    const password = document.getElementById("password").value;

    const res = await fetch("/api/auth/signup", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ username, password })
    });

    if (res.ok) {
      window.location.href = "/login.html";
    } else {
      const data = await res.json().catch(() => ({}));
      showError(data.error || "Could not create account");
    }
  });
}
