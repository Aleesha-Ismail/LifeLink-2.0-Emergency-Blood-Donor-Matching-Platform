// LifeLink 2.0 - frontend (no build step).
// JWT access + refresh tokens, i18n (EN/UR), SSE real-time events, toasts.

const KEYS = {
  access: "lifelink_access",
  refresh: "lifelink_refresh",
  role: "lifelink_role",
  email: "lifelink_email",
  name: "lifelink_name",
  lang: "lifelink_lang",
};

const Auth = {
  get access() { return localStorage.getItem(KEYS.access); },
  get refresh() { return localStorage.getItem(KEYS.refresh); },
  get role() { return localStorage.getItem(KEYS.role); },
  get email() { return localStorage.getItem(KEYS.email); },
  get name() { return localStorage.getItem(KEYS.name); },
  set(data) {
    localStorage.setItem(KEYS.access, data.accessToken);
    localStorage.setItem(KEYS.refresh, data.refreshToken);
    localStorage.setItem(KEYS.role, data.role || "");
    localStorage.setItem(KEYS.email, data.email || "");
    localStorage.setItem(KEYS.name, data.fullName || "");
  },
  clear() { Object.values(KEYS).filter((k) => k !== KEYS.lang).forEach((k) => localStorage.removeItem(k)); },
  isAuthenticated() { return !!this.access; },
};

const I18n = {
  lang: localStorage.getItem(KEYS.lang) || "en",
  messages: {},
  async load() {
    try {
      const res = await fetch("/api/i18n/messages?lang=" + encodeURIComponent(this.lang));
      if (res.ok) this.messages = await res.json();
    } catch (e) { /* English fallbacks below */ }
  },
  t(key, fallback) { return this.messages[key] || fallback || key; },
  setLang(lang) { localStorage.setItem(KEYS.lang, lang); },
};

// ---- Utilities --------------------------------------------------------------

function escapeHtml(value) {
  return String(value == null ? "" : value)
    .replaceAll("&", "&amp;").replaceAll("<", "&lt;").replaceAll(">", "&gt;")
    .replaceAll('"', "&quot;").replaceAll("'", "&#39;");
}

const BLOOD_LABELS = {
  A_POSITIVE: "A+", A_NEGATIVE: "A-", B_POSITIVE: "B+", B_NEGATIVE: "B-",
  AB_POSITIVE: "AB+", AB_NEGATIVE: "AB-", O_POSITIVE: "O+", O_NEGATIVE: "O-",
};
function bloodLabel(type) { return BLOOD_LABELS[type] || type || ""; }
function fmtDate(value) { return value ? new Date(value).toLocaleString() : ""; }
function badgeClass(value) { return String(value || "").toLowerCase(); }
function badge(value) {
  return `<span class="badge ${badgeClass(value)}">${escapeHtml(value)}</span>`;
}
function bloodBadge(type) {
  return `<span class="badge blood">${escapeHtml(bloodLabel(type))}</span>`;
}

function toast(message, type) {
  const holder = document.getElementById("toasts");
  if (!holder) return;
  const el = document.createElement("div");
  el.className = "toast " + (type || "");
  el.textContent = message;
  holder.appendChild(el);
  setTimeout(() => el.remove(), 4200);
}

function setStatus(message, ok) {
  document.querySelectorAll(".status").forEach((el) => {
    el.textContent = message || "";
    el.className = "status " + (ok ? "ok" : "err");
  });
}

// ---- API with automatic access-token refresh --------------------------------

let refreshInFlight = null;

async function refreshAccessToken() {
  if (!Auth.refresh) return false;
  if (!refreshInFlight) {
    refreshInFlight = fetch("/api/auth/refresh", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ refreshToken: Auth.refresh }),
    })
      .then(async (res) => {
        if (!res.ok) throw new Error("refresh failed");
        Auth.set(await res.json());
        return true;
      })
      .catch(() => { Auth.clear(); return false; })
      .finally(() => { refreshInFlight = null; });
  }
  return refreshInFlight;
}

async function api(path, options, retry) {
  const opts = Object.assign({}, options || {});
  const headers = Object.assign({ "Content-Type": "application/json" }, opts.headers || {});
  if (Auth.access) headers.Authorization = "Bearer " + Auth.access;
  opts.headers = headers;

  const res = await fetch(path, opts);
  if (res.status === 401 && retry !== false && Auth.refresh) {
    if (await refreshAccessToken()) return api(path, options, false);
  }
  if (res.status === 204) return null;

  const text = await res.text();
  let body = null;
  if (text) {
    try { body = JSON.parse(text); } catch (e) { body = text; }
  }
  if (!res.ok) {
    const msg = (body && (body.detail || body.message || body.error)) || res.statusText;
    const err = new Error(msg);
    err.status = res.status;
    err.body = body;
    throw err;
  }
  return body;
}

// ---- Navigation & i18n -------------------------------------------------------

function requireAuth(allowedRoles) {
  if (!Auth.isAuthenticated()) {
    window.location.href = "login.html";
    return false;
  }
  if (allowedRoles && Auth.role && !allowedRoles.includes(Auth.role)) {
    setStatus(I18n.t("message.forbidden", "Forbidden"), false);
    return false;
  }
  return true;
}

function navLink(href, key, active) {
  const isActive = active && href.startsWith(active) ? " active" : "";
  return `<a class="navlink${isActive}" href="${href}">${escapeHtml(I18n.t(key))}</a>`;
}

function renderNav(active) {
  const holder = document.getElementById("nav");
  if (!holder) return;
  const parts = [`<header class="nav">`];
  parts.push(`<a class="brand" href="index.html">${escapeHtml(I18n.t("app.title", "LifeLink 2.0"))}</a>`);
  if (Auth.isAuthenticated()) {
    parts.push(navLink("donor.html", "nav.donor", active));
    parts.push(navLink("request.html", "nav.request", active));
    if (Auth.role === "ADMIN") parts.push(navLink("admin.html", "nav.admin", active));
    parts.push(`<span class="user-chip">${escapeHtml(Auth.email || "")}</span>`);
  } else {
    parts.push(navLink("login.html", "nav.login", active));
  }
  parts.push(`<button type="button" class="ghost small" id="langToggle">${I18n.lang === "en" ? "اردو" : "English"}</button>`);
  if (Auth.isAuthenticated()) {
    parts.push(`<button type="button" class="ghost small" id="navLogout">${escapeHtml(I18n.t("nav.logout", "Logout"))}</button>`);
  }
  parts.push(`</header>`);
  holder.innerHTML = parts.join("");

  const langBtn = document.getElementById("langToggle");
  if (langBtn) {
    langBtn.addEventListener("click", () => {
      I18n.setLang(I18n.lang === "en" ? "ur" : "en");
      window.location.reload();
    });
  }
  const logout = document.getElementById("navLogout");
  if (logout) {
    logout.addEventListener("click", async () => {
      if (Auth.refresh) {
        try {
          await api("/api/auth/logout", { method: "POST", body: JSON.stringify({ refreshToken: Auth.refresh }) });
        } catch (e) { /* revoking is best-effort */ }
      }
      Auth.clear();
      window.location.href = "index.html";
    });
  }
}

async function initI18n() {
  await I18n.load();
  document.documentElement.lang = I18n.lang;
  document.documentElement.dir = I18n.lang === "ur" ? "rtl" : "ltr";
  document.querySelectorAll("[data-i18n]").forEach((el) => {
    const key = el.getAttribute("data-i18n");
    const text = I18n.t(key, el.textContent.trim());
    if (el.tagName === "INPUT" || el.tagName === "TEXTAREA") {
      el.placeholder = text;
    } else {
      el.textContent = text;
    }
  });
}

// ---- Real-time events (SSE) ---------------------------------------------------

function connectEvents(onEvent) {
  if (!Auth.access || typeof EventSource === "undefined") return;
  const source = new EventSource("/api/events?access_token=" + encodeURIComponent(Auth.access));
  source.onmessage = (event) => {
    try {
      const data = JSON.parse(event.data);
      if (data.type === "REQUEST_CREATED") {
        toast(I18n.t("message.newRequestEvent", "New blood request") + " (" + bloodLabel(data.bloodType) + ")", "info");
      } else if (data.type === "MATCH_UPDATED") {
        toast(I18n.t("message.matchEvent", "Match updated") + ": " + data.status, "info");
      }
      if (onEvent) onEvent(data);
    } catch (e) { /* ignore malformed events */ }
  };
  source.onerror = () => { /* EventSource retries automatically */ };
}

// ---- Modal -------------------------------------------------------------------

function openModal(title, bodyHtml) {
  closeModal();
  const backdrop = document.createElement("div");
  backdrop.className = "modal-backdrop";
  backdrop.id = "modalBackdrop";
  backdrop.innerHTML = `
    <div class="modal">
      <div class="card-header">
        <h2>${escapeHtml(title)}</h2>
        <button type="button" class="ghost small" id="modalClose">✕</button>
      </div>
      <div id="modalBody">${bodyHtml}</div>
    </div>`;
  document.body.appendChild(backdrop);
  document.getElementById("modalClose").addEventListener("click", closeModal);
  backdrop.addEventListener("click", (e) => { if (e.target === backdrop) closeModal(); });
  return backdrop;
}

function closeModal() {
  const existing = document.getElementById("modalBackdrop");
  if (existing) existing.remove();
}

function renderPager(container, pageData, onPage) {
  if (!container || !pageData || !pageData.page) return;
  const { number, totalPages } = pageData.page;
  container.innerHTML = `
    <button type="button" class="secondary small" id="prevPage" ${number <= 0 ? "disabled" : ""}>‹</button>
    <span class="muted">${number + 1} / ${Math.max(totalPages, 1)}</span>
    <button type="button" class="secondary small" id="nextPage" ${number >= totalPages - 1 ? "disabled" : ""}>›</button>`;
  const prev = container.querySelector("#prevPage");
  const next = container.querySelector("#nextPage");
  if (prev) prev.addEventListener("click", () => onPage(number - 1));
  if (next) next.addEventListener("click", () => onPage(number + 1));
}

// ---- Login page ----------------------------------------------------------------

async function initLogin() {
  const form = document.getElementById("loginForm");
  if (!form) return;
  const status = document.getElementById("status");

  form.addEventListener("submit", async (e) => {
    e.preventDefault();
    const email = document.getElementById("email").value.trim();
    const password = document.getElementById("password").value;
    try {
      const data = await api("/api/auth/login", { method: "POST", body: JSON.stringify({ email, password }) });
      Auth.set(data);
      setStatus(I18n.t("message.loginSuccess", "Login successful"), true);
      setTimeout(() => (window.location.href = "index.html"), 400);
    } catch (err) {
      setStatus(err.message, false);
    }
  });

  const regBtn = document.getElementById("registerBtn");
  if (regBtn) {
    regBtn.addEventListener("click", async () => {
      const email = document.getElementById("email").value.trim();
      const password = document.getElementById("password").value;
      try {
        const data = await api("/api/auth/register", { method: "POST", body: JSON.stringify({ email, password }) });
        Auth.set(data);
        setStatus(I18n.t("message.registerSuccess", "Registration successful"), true);
        setTimeout(() => (window.location.href = "index.html"), 400);
      } catch (err) {
        setStatus(err.message, false);
      }
    });
  }

  const requestResetBtn = document.getElementById("requestResetBtn");
  if (requestResetBtn) {
    requestResetBtn.addEventListener("click", async () => {
      const email = document.getElementById("resetEmail").value.trim();
      try {
        const data = await api("/api/auth/password-reset", { method: "POST", body: JSON.stringify({ email }) });
        setStatus(data.message, true);
        if (data.devToken) {
          document.getElementById("resetToken").value = data.devToken;
          setStatus(data.message + " (dev token filled in)", true);
        }
      } catch (err) {
        setStatus(err.message, false);
      }
    });
  }

  const confirmResetBtn = document.getElementById("confirmResetBtn");
  if (confirmResetBtn) {
    confirmResetBtn.addEventListener("click", async () => {
      const token = document.getElementById("resetToken").value.trim();
      const newPassword = document.getElementById("newPassword").value;
      try {
        await api("/api/auth/password-reset/confirm", {
          method: "POST", body: JSON.stringify({ token, newPassword }),
        });
        setStatus(I18n.t("message.passwordUpdated", "Password updated. Please log in."), true);
      } catch (err) {
        setStatus(err.message, false);
      }
    });
  }
  if (status) status.textContent = "";
}

// ---- Donor page ------------------------------------------------------------------

async function initDonor() {
  renderNav("donor");
  if (!requireAuth(["DONOR", "HOSPITAL", "ADMIN"])) return;

  let page = 0;
  const tableBody = document.querySelector("#donorTable tbody");
  const pager = document.getElementById("pager");

  async function loadDonors() {
    const bloodType = document.getElementById("bloodTypeFilter").value;
    const params = new URLSearchParams({ page, size: 10, sort: "id" });
    if (bloodType) params.set("bloodType", bloodType);
    try {
      const data = await api("/api/donors?" + params.toString());
      const donors = data.content || [];
      tableBody.innerHTML = donors.length
        ? donors.map((d) => `<tr>
            <td>${d.id}</td>
            <td>${escapeHtml(d.email)}</td>
            <td>${bloodBadge(d.bloodType)}</td>
            <td>${d.available ? badge("AVAILABLE") : badge("UNAVAILABLE")}</td>
            <td>${d.eligible ? "✓" : "⏳"}</td>
            <td>${d.latitude != null ? d.latitude.toFixed(4) : ""}, ${d.longitude != null ? d.longitude.toFixed(4) : ""}</td>
          </tr>`).join("")
        : `<tr><td colspan="6" class="muted">${escapeHtml(I18n.t("message.noData", "No data"))}</td></tr>`;
      renderPager(pager, data, (p) => { page = p; loadDonors(); });
    } catch (err) {
      setStatus(err.message, false);
    }
  }

  const form = document.getElementById("donorForm");
  const profileCard = document.getElementById("donorProfileCard");
  if (profileCard) profileCard.classList.toggle("hidden", Auth.role !== "DONOR");

  if (Auth.role === "DONOR") {
    try {
      const mine = await api("/api/donors/me");
      if (mine) {
        document.getElementById("bloodType").value = mine.bloodType;
        document.getElementById("latitude").value = mine.latitude;
        document.getElementById("longitude").value = mine.longitude;
        document.getElementById("available").checked = !!mine.available;
        document.getElementById("availabilityRow").classList.remove("hidden");
      }
    } catch (err) { /* no profile yet */ }

    const toggle = document.getElementById("availabilityToggle");
    if (toggle) {
      toggle.addEventListener("click", async () => {
        const donor = await api("/api/donors/me");
        if (!donor) {
          setStatus(I18n.t("message.noData", "Save your profile first"), false);
          return;
        }
        try {
          const updated = await api("/api/donors/me/availability?available=" + !donor.available, { method: "PATCH" });
          document.getElementById("available").checked = !!updated.available;
          setStatus(I18n.t("message.profileSaved", "Saved"), true);
          loadDonors();
        } catch (err) { setStatus(err.message, false); }
      });
    }

    form.addEventListener("submit", async (e) => {
      e.preventDefault();
      const payload = {
        bloodType: document.getElementById("bloodType").value,
        latitude: parseFloat(document.getElementById("latitude").value),
        longitude: parseFloat(document.getElementById("longitude").value),
        available: document.getElementById("available").checked,
      };
      try {
        await api("/api/donors", { method: "POST", body: JSON.stringify(payload) });
        setStatus(I18n.t("message.profileSaved", "Donor profile saved"), true);
        document.getElementById("availabilityRow").classList.remove("hidden");
        loadDonors();
      } catch (err) { setStatus(err.message, false); }
    });
  }

  // Match inbox (donor view)
  const matchBody = document.querySelector("#matchTable tbody");
  if (matchBody) {
    async function loadMatches() {
      try {
        const matches = await api("/api/matches/mine");
        matchBody.innerHTML = matches.length
          ? matches.map((m) => `<tr>
              <td>#${m.id}</td>
              <td>#${m.requestId}</td>
              <td>${badge(m.status)}</td>
              <td>${m.distanceKm != null ? m.distanceKm.toFixed(1) + " km" : ""}</td>
              <td>${m.status === "PROPOSED"
                ? `<button class="small" data-accept="${m.id}">${escapeHtml(I18n.t("action.accept", "Accept"))}</button>
                   <button class="secondary small" data-decline="${m.id}">${escapeHtml(I18n.t("action.decline", "Decline"))}</button>`
                : m.status === "ACCEPTED"
                  ? `<button class="secondary small" data-cancel="${m.id}">${escapeHtml(I18n.t("action.cancel", "Cancel"))}</button>`
                  : ""}</td>
            </tr>`).join("")
          : `<tr><td colspan="5" class="muted">${escapeHtml(I18n.t("message.noData", "No data"))}</td></tr>`;

        matchBody.querySelectorAll("[data-accept]").forEach((btn) =>
          btn.addEventListener("click", () => act(`/api/matches/${btn.dataset.accept}/accept`)));
        matchBody.querySelectorAll("[data-decline]").forEach((btn) =>
          btn.addEventListener("click", () => act(`/api/matches/${btn.dataset.decline}/decline`)));
        matchBody.querySelectorAll("[data-cancel]").forEach((btn) =>
          btn.addEventListener("click", () => act(`/api/matches/${btn.dataset.cancel}/cancel`)));
      } catch (err) {
        if (err.status !== 401) setStatus(err.message, false);
      }
    }
    async function act(path) {
      try {
        await api(path, { method: "POST" });
        toast(I18n.t("message.matchUpdated", "Match updated"), "success");
        loadMatches();
      } catch (err) { toast(err.message, "error"); }
    }
    await loadMatches();
  }

  document.getElementById("bloodTypeFilter").addEventListener("change", () => { page = 0; loadDonors(); });
  document.getElementById("refreshBtn").addEventListener("click", loadDonors);
  connectEvents((data) => { if (data.type === "REQUEST_CREATED") loadDonors(); });
  await loadDonors();
}

// ---- Request page ------------------------------------------------------------------

async function initRequest() {
  renderNav("request");
  if (!requireAuth(["DONOR", "HOSPITAL", "ADMIN"])) return;

  let page = 0;
  const tableBody = document.querySelector("#requestTable tbody");
  const pager = document.getElementById("pager");
  const canManage = Auth.role === "HOSPITAL" || Auth.role === "ADMIN";
  const formCard = document.getElementById("requestFormCard");
  if (formCard) formCard.classList.toggle("hidden", !canManage);

  async function loadRequests() {
    const params = new URLSearchParams({ page, size: 10, sort: "createdAt,desc" });
    const status = document.getElementById("statusFilter").value;
    const urgency = document.getElementById("urgencyFilter").value;
    if (status) params.set("status", status);
    if (urgency) params.set("urgency", urgency);
    try {
      const data = await api("/api/requests?" + params.toString());
      const requests = data.content || [];
      tableBody.innerHTML = requests.length
        ? requests.map((r) => `<tr>
            <td>#${r.id}</td>
            <td>${bloodBadge(r.bloodType)}</td>
            <td>${r.quantity}</td>
            <td>${badge(r.urgency)}</td>
            <td>${badge(r.status)}</td>
            <td>${escapeHtml(r.requesterEmail)}</td>
            <td class="muted">${fmtDate(r.createdAt)}</td>
            <td>
              ${canManage ? `<button class="small secondary" data-candidates="${r.id}">${escapeHtml(I18n.t("action.findDonors", "Find donors"))}</button>` : ""}
              ${canManage ? `<button class="small ghost" data-matches="${r.id}">${escapeHtml(I18n.t("action.matches", "Matches"))}</button>` : ""}
              ${r.status === "OPEN" && (canManage || r.requesterEmail === Auth.email)
                ? `<button class="small ghost" data-cancel="${r.id}">${escapeHtml(I18n.t("action.cancel", "Cancel"))}</button>` : ""}
            </td>
          </tr>`).join("")
        : `<tr><td colspan="8" class="muted">${escapeHtml(I18n.t("message.noData", "No data"))}</td></tr>`;
      renderPager(pager, data, (p) => { page = p; loadRequests(); });

      tableBody.querySelectorAll("[data-candidates]").forEach((btn) =>
        btn.addEventListener("click", () => showCandidates(btn.dataset.candidates)));
      tableBody.querySelectorAll("[data-matches]").forEach((btn) =>
        btn.addEventListener("click", () => showMatches(btn.dataset.matches)));
      tableBody.querySelectorAll("[data-cancel]").forEach((btn) =>
        btn.addEventListener("click", async () => {
          try {
            await api("/api/requests/" + btn.dataset.cancel, { method: "DELETE" });
            toast(I18n.t("message.requestCancelled", "Request cancelled"), "success");
            loadRequests();
          } catch (err) { toast(err.message, "error"); }
        }));
    } catch (err) {
      setStatus(err.message, false);
    }
  }

  async function showCandidates(requestId) {
    try {
      const radius = 100;
      const donors = await api(`/api/matches/requests/${requestId}/candidates?radiusKm=${radius}`);
      const rows = donors.length
        ? donors.map((d) => `<tr>
            <td>${d.donorId}</td>
            <td>${escapeHtml(d.email)}</td>
            <td>${bloodBadge(d.bloodType)}</td>
            <td>${d.distanceKm.toFixed(1)} km</td>
            <td>${d.eligible ? "✓" : "⏳"}</td>
            <td>${canManage ? `<button class="small" data-propose="${d.donorId}">${escapeHtml(I18n.t("action.propose", "Propose"))}</button>` : ""}</td>
          </tr>`).join("")
        : `<tr><td colspan="6" class="muted">${escapeHtml(I18n.t("message.noMatches", "No compatible donors in radius"))}</td></tr>`;
      const backdrop = openModal(
        `${I18n.t("label.donor", "Donors")} - ${I18n.t("label.request", "Request")} #${requestId} (${radius} km)`,
        `<div class="table-wrap"><table><thead><tr>
           <th>ID</th><th>Email</th><th>${I18n.t("label.bloodType", "Blood")}</th>
           <th>${I18n.t("label.distance", "Distance")}</th><th>${I18n.t("label.eligible", "Eligible")}</th><th></th>
         </tr></thead><tbody>${rows}</tbody></table></div>`);
      backdrop.querySelectorAll("[data-propose]").forEach((btn) =>
        btn.addEventListener("click", async () => {
          try {
            await api("/api/matches", {
              method: "POST",
              body: JSON.stringify({ requestId: Number(requestId), donorId: Number(btn.dataset.propose) }),
            });
            toast(I18n.t("message.matchProposed", "Match proposed"), "success");
            btn.disabled = true;
          } catch (err) { toast(err.message, "error"); }
        }));
    } catch (err) { toast(err.message, "error"); }
  }

  async function showMatches(requestId) {
    try {
      const matches = await api("/api/matches/request/" + requestId);
      const rows = matches.length
        ? matches.map((m) => `<tr>
            <td>#${m.id}</td>
            <td>${escapeHtml(m.donorEmail)}</td>
            <td>${badge(m.status)}</td>
            <td>${m.distanceKm != null ? m.distanceKm.toFixed(1) + " km" : ""}</td>
            <td>
              ${m.status === "ACCEPTED" && canManage ? `<button class="small" data-complete="${m.id}">${escapeHtml(I18n.t("action.complete", "Complete"))}</button>` : ""}
              ${(m.status === "PROPOSED" || m.status === "ACCEPTED") && canManage ? `<button class="secondary small" data-cancel-match="${m.id}">${escapeHtml(I18n.t("action.cancel", "Cancel"))}</button>` : ""}
            </td>
          </tr>`).join("")
        : `<tr><td colspan="5" class="muted">${escapeHtml(I18n.t("message.noData", "No data"))}</td></tr>`;
      const backdrop = openModal(
        `${I18n.t("action.matches", "Matches")} - #${requestId}`,
        `<div class="table-wrap"><table><thead><tr>
           <th>ID</th><th>${I18n.t("label.donor", "Donor")}</th><th>${I18n.t("label.status", "Status")}</th>
           <th>${I18n.t("label.distance", "Distance")}</th><th></th>
         </tr></thead><tbody>${rows}</tbody></table></div>`);
      const act = async (path) => {
        try {
          await api(path, { method: "POST" });
          toast(I18n.t("message.matchUpdated", "Match updated"), "success");
          closeModal();
          showMatches(requestId);
          loadRequests();
        } catch (err) { toast(err.message, "error"); }
      };
      backdrop.querySelectorAll("[data-complete]").forEach((b) =>
        b.addEventListener("click", () => act(`/api/matches/${b.dataset.complete}/complete`)));
      backdrop.querySelectorAll("[data-cancel-match]").forEach((b) =>
        b.addEventListener("click", () => act(`/api/matches/${b.dataset.cancelMatch}/cancel`)));
    } catch (err) { toast(err.message, "error"); }
  }

  const form = document.getElementById("requestForm");
  if (form && canManage) {
    form.addEventListener("submit", async (e) => {
      e.preventDefault();
      const payload = {
        bloodType: document.getElementById("bloodType").value,
        quantity: parseInt(document.getElementById("quantity").value, 10),
        urgency: document.getElementById("urgency").value,
        latitude: parseFloat(document.getElementById("latitude").value),
        longitude: parseFloat(document.getElementById("longitude").value),
      };
      try {
        await api("/api/requests", { method: "POST", body: JSON.stringify(payload) });
        toast(I18n.t("message.requestCreated", "Blood request created"), "success");
        form.reset();
        loadRequests();
      } catch (err) { setStatus(err.message, false); }
    });
  }

  document.getElementById("statusFilter").addEventListener("change", () => { page = 0; loadRequests(); });
  document.getElementById("urgencyFilter").addEventListener("change", () => { page = 0; loadRequests(); });
  document.getElementById("refreshBtn").addEventListener("click", loadRequests);
  connectEvents(() => loadRequests());
  await loadRequests();
}

// ---- Admin page --------------------------------------------------------------------

async function initAdmin() {
  renderNav("admin");
  if (!requireAuth(["ADMIN"])) return;

  async function loadAnalytics() {
    try {
      const data = await api("/api/admin/analytics");
      const tiles = [
        ["statUsers", data.users],
        ["statDonors", data.donors],
        ["statAvailable", data.availableDonors],
        ["statHospitals", data.hospitals],
        ["statOpen", data.openRequests],
        ["statFulfilled", data.fulfilledRequests],
        ["statProposed", data.proposedMatches],
        ["statCompleted", data.completedMatches],
      ];
      tiles.forEach(([id, value]) => {
        const el = document.getElementById(id);
        if (el) el.textContent = value;
      });
      const grid = document.getElementById("inventoryGrid");
      if (grid && data.inventoryUnits) {
        grid.innerHTML = Object.entries(data.inventoryUnits)
          .map(([type, units]) => `<div class="stat">
              <span class="value">${units}</span>
              <span class="label">${escapeHtml(bloodLabel(type))}</span>
            </div>`).join("");
      }
    } catch (err) { setStatus(err.message, false); }
  }

  async function loadUsers() {
    const body = document.querySelector("#userTable tbody");
    try {
      const data = await api("/api/admin/users?size=50&sort=id");
      body.innerHTML = (data.content || []).map((u) => `<tr>
          <td>${u.id}</td><td>${escapeHtml(u.email)}</td><td>${escapeHtml(u.fullName || "")}</td>
          <td>${badge(u.role)}</td><td>${u.enabled ? "✓" : "✕"}</td><td class="muted">${fmtDate(u.createdAt)}</td>
        </tr>`).join("") || `<tr><td colspan="6" class="muted">${escapeHtml(I18n.t("message.noData", "No data"))}</td></tr>`;
    } catch (err) { setStatus(err.message, false); }
  }

  async function loadAudit() {
    const body = document.querySelector("#auditTable tbody");
    try {
      const data = await api("/api/admin/audit-logs?size=50&sort=id,desc");
      body.innerHTML = (data.content || []).map((l) => `<tr>
          <td>${l.id}</td><td>${escapeHtml(l.actor || "")}</td><td>${escapeHtml(l.action)}</td>
          <td>${escapeHtml(l.entityType)}${l.entityId != null ? " #" + l.entityId : ""}</td>
          <td class="muted">${fmtDate(l.timestamp)}</td>
        </tr>`).join("") || `<tr><td colspan="5" class="muted">${escapeHtml(I18n.t("message.noData", "No data"))}</td></tr>`;
    } catch (err) { setStatus(err.message, false); }
  }

  document.getElementById("refreshBtn").addEventListener("click", () => {
    loadAnalytics(); loadUsers(); loadAudit();
  });
  connectEvents(() => { loadAnalytics(); });
  await Promise.all([loadAnalytics(), loadUsers(), loadAudit()]);
}

// ---- Bootstrap -----------------------------------------------------------------------

document.addEventListener("DOMContentLoaded", async () => {
  await initI18n();
  renderNav();
  if (document.getElementById("loginForm")) await initLogin();
  if (document.getElementById("donorTable")) await initDonor();
  if (document.getElementById("requestTable")) await initRequest();
  if (document.getElementById("userTable")) await initAdmin();
});
