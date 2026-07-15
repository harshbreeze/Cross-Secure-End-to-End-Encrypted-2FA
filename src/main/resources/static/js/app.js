let passphrase = sessionStorage.getItem("gatekeep_passphrase") || null;
let entriesCache = []; // [{id, label, secretPlain}]
let tickHandle = null;

function el(id) { return document.getElementById(id); }

async function loadBranding() {
  try {
    const res = await fetch("/api/config");
    const data = await res.json();
    el("brand").textContent = data.sitename;
    el("page-title").textContent = data.sitename;
  } catch (e) { /* keep default */ }
}

async function requireLogin() {
  const res = await fetch("/api/auth/me");
  if (!res.ok) {
    window.location.href = "/login.html";
    return null;
  }
  return res.json();
}

async function init() {
  await loadBranding();
  const me = await requireLogin();
  if (!me) return;
  el("username-label").textContent = me.username;

  el("logout-btn").addEventListener("click", async () => {
    sessionStorage.removeItem("gatekeep_passphrase");
    await fetch("/api/auth/logout", { method: "POST" });
    window.location.href = "/login.html";
  });

  const vaultRes = await fetch("/api/vault");
  const vault = await vaultRes.json();

  if (passphrase) {
    // Re-verify a passphrase carried over from earlier in this tab session.
    const ok = vault.vaultInitialized
      ? vaultDecrypt(vault.verifier, passphrase) === VAULT_VERIFIER_PLAINTEXT
      : false;
    if (ok) {
      showVault();
      await loadEntries();
      return;
    }
    passphrase = null;
    sessionStorage.removeItem("gatekeep_passphrase");
  }

  showUnlockGate(vault.vaultInitialized);
}

function showUnlockGate(vaultInitialized) {
  el("unlock-section").classList.remove("d-none");
  el("vault-section").classList.add("d-none");

  if (vaultInitialized) {
    el("unlock-title").textContent = "Unlock your vault";
    el("unlock-help").textContent = "Enter your vault passphrase. It never leaves your browser.";
  } else {
    el("unlock-title").textContent = "Set a vault passphrase";
    el("unlock-help").textContent =
      "This encrypts your TOTP secrets before they leave your browser. " +
      "It is separate from your login password, and GateKeep cannot recover it if you forget it.";
  }

  const form = el("unlock-form");
  form.onsubmit = async (e) => {
    e.preventDefault();
    const entered = el("passphrase-input").value;
    el("unlock-alert").classList.add("d-none");

    if (vaultInitialized) {
      const res = await fetch("/api/vault");
      const vault = await res.json();
      const ok = vaultDecrypt(vault.verifier, entered) === VAULT_VERIFIER_PLAINTEXT;
      if (!ok) {
        el("unlock-alert").textContent = "Incorrect passphrase.";
        el("unlock-alert").classList.remove("d-none");
        return;
      }
    } else {
      const verifier = vaultEncrypt(VAULT_VERIFIER_PLAINTEXT, entered);
      const res = await fetch("/api/vault/init", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ verifier })
      });
      if (!res.ok) {
        const data = await res.json().catch(() => ({}));
        el("unlock-alert").textContent = data.error || "Could not set passphrase.";
        el("unlock-alert").classList.remove("d-none");
        return;
      }
    }

    passphrase = entered;
    sessionStorage.setItem("gatekeep_passphrase", entered);
    showVault();
    await loadEntries();
  };
}

function showVault() {
  el("unlock-section").classList.add("d-none");
  el("vault-section").classList.remove("d-none");
}

el("add-form").addEventListener("submit", async (e) => {
  e.preventDefault();
  const label = el("entry-label").value.trim();
  const secret = el("entry-secret").value.trim().replace(/\s+/g, "");
  el("add-alert").classList.add("d-none");

  if (!label || !secret) return;

  const encryptedSecret = vaultEncrypt(secret, passphrase);
  const res = await fetch("/api/totp", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ label, encryptedSecret })
  });

  if (res.ok) {
    el("entry-label").value = "";
    el("entry-secret").value = "";
    await loadEntries();
  } else {
    const data = await res.json().catch(() => ({}));
    el("add-alert").textContent = data.error || "Could not add entry.";
    el("add-alert").classList.remove("d-none");
  }
});

async function loadEntries() {
  const res = await fetch("/api/totp");
  const raw = await res.json();

  entriesCache = raw.map((e) => ({
    id: e.id,
    label: e.label,
    secretPlain: vaultDecrypt(e.encryptedSecret, passphrase)
  }));

  renderEntries();
  if (tickHandle) clearInterval(tickHandle);
  tickHandle = setInterval(renderEntries, 1000);
}

async function renderEntries() {
  const container = el("entries");
  el("empty-state").classList.toggle("d-none", entriesCache.length > 0);
  container.innerHTML = "";

  for (const entry of entriesCache) {
    const card = document.createElement("div");
    card.className = "card entry-card";

    if (!entry.secretPlain) {
      card.innerHTML = `
        <div class="card-body d-flex justify-content-between align-items-center">
          <div><strong>${escapeHtml(entry.label)}</strong><div class="text-danger small">Could not decrypt</div></div>
          <button class="btn btn-sm btn-outline-danger delete-btn" data-id="${entry.id}">Delete</button>
        </div>`;
      container.appendChild(card);
      attachDelete(card);
      continue;
    }

    const { code, secondsRemaining } = await generateTotpCode(entry.secretPlain);
    card.innerHTML = `
      <div class="card-body d-flex justify-content-between align-items-center">
        <div>
          <div class="text-muted small">${escapeHtml(entry.label)}</div>
          <div class="totp-code">${code.slice(0, 3)} ${code.slice(3)}</div>
        </div>
        <div class="d-flex align-items-center gap-2">
          <span class="badge text-bg-light">${secondsRemaining}s</span>
          <button class="btn btn-sm btn-outline-primary copy-btn" data-code="${code}">Copy</button>
          <button class="btn btn-sm btn-outline-danger delete-btn" data-id="${entry.id}">Delete</button>
        </div>
      </div>`;
    container.appendChild(card);
    attachDelete(card);
    card.querySelector(".copy-btn").addEventListener("click", (e) => {
      navigator.clipboard.writeText(e.target.dataset.code);
      e.target.textContent = "Copied!";
      setTimeout(() => (e.target.textContent = "Copy"), 1200);
    });
  }
}

function attachDelete(card) {
  const btn = card.querySelector(".delete-btn");
  btn.addEventListener("click", async () => {
    if (!confirm("Delete this entry?")) return;
    await fetch(`/api/totp/${btn.dataset.id}`, { method: "DELETE" });
    await loadEntries();
  });
}

function escapeHtml(str) {
  const div = document.createElement("div");
  div.textContent = str;
  return div.innerHTML;
}

init();
