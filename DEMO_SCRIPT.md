# LifeLink 2.0 — 2-Minute Demo Script

> Goal: show the full flow — register/login, donor profile, emergency request,
> matching, and the audit trail — in about two minutes.

## Before you start
- Start the stack: `docker compose up --build` (or run the jar against Postgres).
- Open http://localhost:8080/ in a browser.
- Open http://localhost:8080/swagger-ui.html in a second tab (optional, for the
  API view).

## 0:00–0:15 — Landing
- Show the landing page: "LifeLink 2.0 — Emergency Blood Donor Matching Platform."
- Point out the three entry points: Login/Register, Browse Donors, Blood Requests.

## 0:15–0:35 — Register & Login
- Click **Login / Register**.
- Enter an email + password and click **Register** (creates a DONOR account and
  stores a JWT in the browser).
- Note: "Registration and login are both written to the audit log."

## 0:35–0:55 — Donor profile
- Go to **Donor**, fill blood type (e.g. O_NEGATIVE), latitude/longitude, and
  click **Save Profile**.
- The donor appears in the directory table.

## 0:55–1:20 — Emergency request
- Go to **Request**, create a request: blood type, quantity, urgency (CRITICAL),
  and coordinates near the donor.
- The new request appears in the table with status OPEN.
- (Optional) Open Swagger and call `GET /api/matches/requests/{id}` to show
  ranked, distance-sorted compatible donors.

## 1:20–1:45 — Audit trail
- Go to **Admin** (admin account) and show the **Audit Logs** table.
- Point out the entries: REGISTER, LOGIN, CREATE (request), and PROPOSE_MATCH.

## 1:45–2:00 — Localisation & wrap-up
- Mention i18n: the API serves English and Urdu (`Accept-Language: ur`).
- Close with the value: faster matching, full accountability, deployable
  (Docker / Render / Fly.io).

## Quick API reference (for the presenter)
- `POST /api/auth/register` , `POST /api/auth/login`
- `POST /api/donors` , `GET /api/donors`
- `POST /api/requests` , `GET /api/requests` , `DELETE /api/requests/{id}`
- `GET /api/matches/requests/{requestId}?radiusKm=50` ,
  `POST /api/matches`
- `GET /api/admin/users` , `GET /api/admin/audit-logs`