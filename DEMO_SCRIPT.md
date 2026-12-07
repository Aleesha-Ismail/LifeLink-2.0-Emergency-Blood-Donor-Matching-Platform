# LifeLink 2.0 — 2-Minute Demo Script

> Goal: show the full flow — demo login, donor profile, emergency request,
> ranked matching, match acceptance/completion, analytics and the audit trail.

## Before you start
- Start the stack: `docker compose up --build` (seeds demo data via the `dev` profile).
- Open http://localhost:8080/ in a browser.
- Open http://localhost:8080/swagger-ui.html in a second tab (optional).
- Demo accounts (password `Password123!` for all):
  `admin@lifelink.test`, `hospital@lifelink.test`, `donor@lifelink.test`,
  `donor2@lifelink.test`.

## 0:00–0:15 — Landing
- Show the landing page and the three entry points.
- Point out the language toggle in the nav (English / اردو, RTL layout).

## 0:15–0:35 — Hospital login
- Click **Login**, sign in as `hospital@lifelink.test`.
- Note: "Login is written to the audit log and issues a short-lived access token
  plus a rotating refresh token."

## 0:35–0:55 — Create an emergency request
- Go to **Requests** and create one: O+, quantity 1, urgency CRITICAL,
  coordinates `24.8607 / 67.0011` (Karachi).
- The request appears with status OPEN and streams to other tabs via SSE.

## 0:55–1:25 — Ranked matching
- Click **Find donors** on the request row.
- Show the candidate list ranked by Haversine distance, with eligibility.
- Click **Propose** next to the O- donor.

## 1:25–1:45 — Donor accepts, hospital completes
- Log out, log in as `donor@lifelink.test`, open **Donors** → **My matches**,
  click **Accept**.
- Log back in as `hospital@lifelink.test`, open **Matches** for the request,
  click **Complete**.
- Point out: the request auto-fulfils, and the donor is now in cooldown /
  unavailable (90-day eligibility rule).

## 1:45–2:00 — Analytics, audit & wrap-up
- Log in as `admin@lifelink.test`: show **Analytics** tiles, inventory units,
  users (no password hashes exposed) and the **Audit log** entries.
- Wrap-up: faster matching, closed-loop accountability, deployable
  (Docker / Render / Fly.io), bilingual UI.

## Quick API reference (for the presenter)
- `POST /api/auth/login` , `POST /api/auth/refresh`
- `POST /api/donors` , `GET /api/donors?bloodType=O_NEGATIVE`
- `POST /api/requests` , `GET /api/requests?status=OPEN`
- `GET /api/matches/requests/{requestId}/candidates?radiusKm=50`
- `POST /api/matches` , `POST /api/matches/{id}/accept`
- `POST /api/matches/{id}/complete`
- `GET /api/admin/analytics` , `GET /api/admin/audit-logs`
- `GET /api/events` (SSE) , `GET /api/i18n/messages?lang=ur`
