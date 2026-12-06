# Project Proposal for Aleesha Ismail
## Student Exchange Program Application

### Candidate Snapshot
- **Level:** Early undergraduate (BS Software Engineering, COMSATS, started Feb 2025; completed CS50x including all 10 problem sets)
- **Strengths:** SQL & relational DB design (Oracle APEX), C++, Java, OOP, data structures, backend logic, academic/technical writing, mentoring & communication
- **Interests:** Teaching/mentoring, open-source software, competitive programming
- **Existing projects:** Messaging app (CS50x), LifeLink blood bank (Oracle APEX), bank management (C++), course management (Java), phone book (C++ data structures)
- **Scholarship:** Department Topper merit scholarship

### Recommended Project
**"LifeLink 2.0 — Open-Source Emergency Blood Donor Matching Platform"**

Evolve her existing LifeLink (Oracle APEX) course project into a production-grade, open-source, full-stack web application that matches blood donors to emergency requests in real time. This directly extends work she has already done (so she owns the domain), raises it to industry standards, and produces a portfolio piece with measurable social impact — ideal for an exchange application.

### Why This Project Fits Her Level
- Builds on proven skills (SQL, Java, OOP, DB design) rather than forcing a new stack from scratch.
- Each milestone is achievable for a first/second-year student working part-time.
- Leaves room to demonstrate growth: from a single-user course app to a multi-user, tested, deployed, documented system.
- Aligns with her volunteer/mentoring profile (healthcare access, community service).

### Scope & Features
1. **Donor & Request Registry** — CRUD for donors (blood type, location, availability) and emergency blood requests.
2. **Smart Matching Engine** — Match by ABO/Rh compatibility + geographic proximity (Haversine distance).
3. **Real-time Alerts** — WebSocket/push notifications to compatible donors when a request is raised.
4. **Role-based Access** — Donor, Hospital/Requester, Admin roles with JWT auth.
5. **Admin Dashboard** — Inventory stats, request fulfillment metrics, donor activity.
6. **Audit & History** — Immutable log of requests, matches, and outcomes.
7. **REST API** — Documented with OpenAPI/Swagger for third-party integration.
8. **Internationalization (i18n)** — English + Urdu at minimum (appeals to exchange reviewers).
9. **Testing** — Unit + integration tests; CI pipeline (GitHub Actions).
10. **Deployment** — Dockerized, deployed to a free tier (Render/Fly.io), with a live demo link.

### Suggested Tech Stack
- **Backend:** Java 17 + Spring Boot 3, Spring Security, Spring Data JPA
- **Database:** PostgreSQL (migrate from Oracle APEX; demonstrates portability)
- **Frontend:** React + TypeScript (or Thymeleaf if keeping Java-only)
- **Real-time:** WebSocket (STOMP)
- **Infra:** Docker, GitHub Actions CI, Render/Fly.io deployment
- **Docs:** OpenAPI, README, architecture diagram, contribution guide

### Deliverables for the Exchange Application
- Public GitHub repo with clean commit history and a professional README
- Live deployed demo + short (2-min) demo video
- Technical write-up (1–2 pages) describing problem, design decisions, challenges, and impact
- Unit/integration test reports and CI badge
- Reflection on what she learned (mentoring/communication skills highlighted)

### Milestone Plan (8–10 weeks, part-time)
| Week | Milestone |
|------|-----------|
| 1 | Requirements, ER diagram, schema (PostgreSQL), repo setup |
| 2 | Auth + donor/request CRUD REST endpoints |
| 3 | Matching engine + compatibility matrix |
| 4 | WebSocket real-time alerts |
| 5 | Frontend (donor portal + request form) |
| 6 | Admin dashboard + audit logs |
| 7 | i18n (EN/UR), tests, CI |
| 8 | Docker + deployment + demo video |
| 9–10 | Polish, documentation, application write-up |

### Skills Demonstrated to Reviewers
Backend engineering, database design & migration, REST API design, real-time systems, security (auth), testing, DevOps (Docker/CI/CD), open-source collaboration, technical writing, social impact, and cross-cultural readiness (i18n).

### Next Step
If Aleesha wants, I can scaffold the Spring Boot + PostgreSQL project skeleton (entities, repositories, controllers, Dockerfile, CI) so she can start coding immediately. Just confirm the preferred frontend (React vs server-rendered) and whether to keep Oracle or migrate to PostgreSQL.
