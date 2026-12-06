// LifeLink 2.0 - minimal front-end (no build step).
// Uses fetch with a JWT stored in localStorage.

const TOKEN_KEY = "lifelink_token";
const ROLE_KEY = "lifelink_role";
const EMAIL_KEY = "lifelink_email";

const Auth = {
  get token() {
    return localStorage.getItem(TOKEN_KEY);
  },
  get role() {
    return localStorage.getItem(ROLE_KEY);
  },
  get email() {
    return localStorage.getItem(EMAIL_KEY);
  },
  set(token, role, email) {
    localStorage.setItem(TOKEN_KEY, token);
    localStorage.setItem(ROLE_KEY, role || "");
    localStorage.setItem(EMAIL_KEY, email || "");
  },
  clear() {
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(ROLE_KEY);
    localStorage.removeItem(EMAIL_KEY);
  },
  isAuthenticated() {
    return !!this.token;
  },
};

function authHeaders(extra) {
  const headers = Object.assign({ "Content-Type": "application/json" }, extra || {});
  if (Auth.token) {
    headers["Authorization"] = "Bearer " + Auth.token;
  }
  return headers;
}

async function api(path, options) {
  const opts = options || {};
  opts.headers = authHeaders(opts.headers);
  const res = await fetch(path, opts);
  let body = null;
  const text = await res.text();
  if (text) {
    try {
      body = JSON.parse(text);
    } catch (e) {
      body = text;
    }
  }
  if (!res.ok) {
    const msg = (body && (body.message || body.error)) || res.statusText;
    throw new Error(msg || "Request failed (" + res.status + ")");
  }
  return body;
}

function setStatus(el, message, ok) {
  if (!el) return;
  el.textContent = message || "";
  el.className = "status " + (ok ? "ok" : "err");
}

function requireAuth(allowedRoles) {
  if (!Auth.isAuthenticated()) {
    window.location.href = "login.html";
    return false;
  }
  if (allowedRoles && Auth.role && !allowedRoles.includes(Auth.role)) {
    // Not permitted for this page; send to login to re-auth.
    setStatus(document.getElementById("status"), "Not authorised for this page", false);
    return false;
  }
  return true;
}

function renderNav(active) {
  const parts = ['<header class="nav">'];
  parts.push('<a class="brand" href="index.html">LifeLink 2.0</a>');
  if (Auth.isAuthenticated()) {
    parts.push('<a href="donor.html">Donor</a>');
    parts.push('<a href="request.html">Request</a>');
    if (Auth.role === "ADMIN") {
      parts.push('<a href="admin.html">Admin</a>');
    }
    parts.push('<a href="#" id="navLogout">Logout</a>');
  } else {
    parts.push('<a href="login.html">Login</a>');
  }
  parts.push("</header>");
  const holder = document.getElementById("nav");
  if (holder) {
    holder.innerHTML = parts.join("");
    const out = document.getElementById("navLogout");
    if (out) {
      out.addEventListener("click", function (e) {
        e.preventDefault();
        Auth.clear();
        window.location.href = "index.html";
      });
    }
  }
}

// ---- Page-specific wiring -------------------------------------------------

async function initLogin() {
  const form = document.getElementById("loginForm");
  const status = document.getElementById("status");
  if (!form) return;

  // If already logged in, offer to skip.
  form.addEventListener("submit", async function (e) {
    e.preventDefault();
    const email = document.getElementById("email").value.trim();
    const password = document.getElementById("password").value;
    try {
      const data = await api("/api/auth/login", {
        method: "POST",
        body: JSON.stringify({ email: email, password: password }),
      });
      Auth.set(data.token, data.role, data.email);
      setStatus(status, "Login successful", true);
      setTimeout(() => (window.location.href = "index.html"), 500);
    } catch (err) {
      setStatus(status, err.message, false);
    }
  });

  const regBtn = document.getElementById("registerBtn");
  if (regBtn) {
    regBtn.addEventListener("click", async function () {
      const email = document.getElementById("email").value.trim();
      const password = document.getElementById("password").value;
      try {
        const data = await api("/api/auth/register", {
          method: "POST",
          body: JSON.stringify({ email: email, password: password }),
        });
        Auth.set(data.token, data.role, data.email);
        setStatus(status, "Registration successful", true);
        setTimeout(() => (window.location.href = "index.html"), 500);
      } catch (err) {
        setStatus(status, err.message, false);
      }
    });
  }
}

async function initDonor() {
  renderNav("donor");
  if (!requireAuth(["DONOR", "HOSPITAL", "ADMIN"])) return;
  const status = document.getElementById("status");

  const listBody = document.querySelector("#donorTable tbody");
  async function load() {
    try {
      const donors = await api("/api/donors");
      if (!donors.length) {
        listBody.innerHTML = '<tr><td colspan="5">No donors available</td></tr>';
        return;
      }
      listBody.innerHTML = donors
        .map(
          (d) =>
            "<tr><td>" +
            d.id +
            "</td><td>" +
            d.email +
            "</td><td>" +
            d.bloodType +
            "</td><td>" +
            (d.available ? "Yes" : "No") +
            "</td><td>" +
            (d.latitude != null ? d.latitude.toFixed(4) : "") +
            ", " +
            (d.longitude != null ? d.longitude.toFixed(4) : "") +
            "</td></tr>"
        )
        .join("");
    } catch (err) {
      setStatus(status, err.message, false);
    }
  }

  const form = document.getElementById("donorForm");
  if (form && Auth.role === "DONOR") {
    form.addEventListener("submit", async function (e) {
      e.preventDefault();
      const payload = {
        bloodType: document.getElementById("bloodType").value,
        latitude: parseFloat(document.getElementById("latitude").value),
        longitude: parseFloat(document.getElementById("longitude").value),
        available: document.getElementById("available").checked,
      };
      try {
        await api("/api/donors", { method: "POST", body: JSON.stringify(payload) });
        setStatus(status, "Donor profile saved", true);
        await load();
      } catch (err) {
        setStatus(status, err.message, false);
      }
    });
  }

  const refresh = document.getElementById("refreshBtn");
  if (refresh) refresh.addEventListener("click", load);
  await load();
}

async function initRequest() {
  renderNav("request");
  if (!requireAuth(["DONOR", "HOSPITAL", "ADMIN"])) return;
  const status = document.getElementById("status");
  const listBody = document.querySelector("#requestTable tbody");

  async function load() {
    try {
      const reqs = await api("/api/requests");
      if (!reqs.length) {
        listBody.innerHTML = '<tr><td colspan="6">No requests</td></tr>';
        return;
      }
      listBody.innerHTML = reqs
        .map(
          (r) =>
            "<tr><td>" +
            r.id +
            "</td><td>" +
            r.bloodType +
            "</td><td>" +
            r.quantity +
            "</td><td>" +
            r.urgency +
            "</td><td>" +
            r.status +
            "</td><td>" +
            (Auth.role === "HOSPITAL" || Auth.role === "ADMIN"
              ? '<button class="secondary" data-cancel="' + r.id + '">Cancel</button>'
              : "") +
            "</td></tr>"
        )
        .join("");
      listBody.querySelectorAll("[data-cancel]").forEach((btn) => {
        btn.addEventListener("click", async () => {
          try {
            await api("/api/requests/" + btn.getAttribute("data-cancel"), { method: "DELETE" });
            setStatus(status, "Request cancelled", true);
            await load();
          } catch (err) {
            setStatus(status, err.message, false);
          }
        });
      });
    } catch (err) {
      setStatus(status, err.message, false);
    }
  }

  const form = document.getElementById("requestForm");
  if (form && (Auth.role === "HOSPITAL" || Auth.role === "ADMIN")) {
    form.addEventListener("submit", async function (e) {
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
        setStatus(status, "Blood request created", true);
        form.reset();
        await load();
      } catch (err) {
        setStatus(status, err.message, false);
      }
    });
  }

  const refresh = document.getElementById("refreshBtn");
  if (refresh) refresh.addEventListener("click", load);
  await load();
}

async function initAdmin() {
  renderNav("admin");
  if (!requireAuth(["ADMIN"])) return;
  const status = document.getElementById("status");

  async function loadUsers() {
    const body = document.querySelector("#userTable tbody");
    try {
      const users = await api("/api/admin/users");
      body.innerHTML = users
        .map((u) => "<tr><td>" + u.id + "</td><td>" + u.email + "</td><td>" + u.role + "</td></tr>")
        .join("");
    } catch (err) {
      setStatus(status, err.message, false);
    }
  }

  async function loadAudit() {
    const body = document.querySelector("#auditTable tbody");
    try {
      const logs = await api("/api/admin/audit-logs");
      if (!logs.length) {
        body.innerHTML = '<tr><td colspan="5">No audit entries</td></tr>';
        return;
      }
      body.innerHTML = logs
        .map(
          (l) =>
            "<tr><td>" +
            l.id +
            "</td><td>" +
            (l.actor || "") +
            "</td><td>" +
            l.action +
            "</td><td>" +
            l.entityType +
            (l.entityId != null ? " #" + l.entityId : "") +
            "</td><td>" +
            (l.timestamp || "") +
            "</td></tr>"
        )
        .join("");
    } catch (err) {
      setStatus(status, err.message, false);
    }
  }

  const refresh = document.getElementById("refreshBtn");
  if (refresh) {
    refresh.addEventListener("click", async () => {
      await Promise.all([loadUsers(), loadAudit()]);
    });
  }
  await Promise.all([loadUsers(), loadAudit()]);
}

// ---- Bootstrap ------------------------------------------------------------

document.addEventListener("DOMContentLoaded", function () {
  renderNav();
  if (document.getElementById("loginForm")) initLogin();
  if (document.getElementById("donorTable")) initDonor();
  if (document.getElementById("requestTable")) initRequest();
  if (document.getElementById("userTable")) initAdmin();
});