# Cafe Ordering System

## Overview
- A web app for a single cafe. Customers scan the QR code on their table, browse the menu (coffee, cold drinks, food), customise items and place an order without logging in.
- Orders go to the kitchen or front of house and are printed as dockets.
- Staff and the owner (admin) will log in to handle orders and update the menu, including marking items sold out. *(planned: no admin or staff pages exist yet)*
- Current state: the frontend works against mock menu data and checkout does not submit anywhere. The backend is being built step by step.

## Repository layout
- `frontend/`: React 19 + Vite customer app. See `frontend/README.md` for its structure.
- `backend/`: Spring Boot 4.1 + Java 21 + Spring Modulith API, MySQL 8.4, Flyway.
- `docs/api-contract.md`: the contract between frontend and backend (endpoints, request/response shapes, error codes). Both sides follow it and neither changes it alone. When code and contract disagree, ask before changing either.

## Commands
Frontend (inside `frontend/`, copy `.env.example` to `.env.local` first):
- `npm run dev`: dev server; proxies `/api` to `http://localhost:8080`
- `npm run lint`
- `npm run build`

Backend (inside `backend/`):
- `docker compose up -d`: start MySQL on port 3306 (database/user/password: `cafe`)
- `./mvnw spring-boot:run`: run the API on port 8080 (needs MySQL running)
- `./mvnw test`: run tests (needs Docker; Testcontainers starts its own MySQL)

## Backend architecture
- Modular monolith: one deployable app, split into modules with Spring Modulith. The long-term goal is "monolith now, microservices later".
- Every package directly under `com.mycafe` is one module (planned: `menu`, `order`, `auth`, later `inventory`, `loyalty`).
- Code is organised by feature, not by layer: no top-level `controller/`, `service/`, `repository/` packages. Each module holds its own controller, service, entities and repository.
- A module's root package is its public API. Its `internal/` package must not be used by other modules.
- Modules communicate through events (e.g. `order` publishes `OrderPlaced`), not by calling into each other's internals.
- Events are stored in the `event_publication` table (Event Publication Registry), so a failed listener can be retried without losing the order.

## Rules
- Never edit a Flyway migration that has already run; Flyway checksums each file. Change the schema with a new `backend/src/main/resources/db/migration/V<n>__<description>.sql`.
- Keep `spring.jpa.hibernate.ddl-auto: validate`. Flyway creates tables; Hibernate only checks that entities match them.
- No table named `option` (reserved word in MySQL); use `option_item`.
- Money is `BigDecimal` / `DECIMAL(10,2)` and travels in JSON as a string with two decimals (`"6.50"`). Currency is AUD.
- The client sends ids only. The server looks up every price and computes every total; prices in a request are never trusted.
- `VITE_USE_MOCK_MENU` is an explicit switch. Never fall back to mock data silently when the API fails.
- Repo text (code, comments, commit messages, docs) is in English.

## Domain decisions
- Customers order as guests. Only staff and admin log in. `phone` on an order is optional (for loyalty later).
- An order item stores a snapshot of name, price and chosen options, and still keeps `product_id` for reporting, so later menu edits never change past orders.
- Order statuses: `RECEIVED`, `IN_PROGRESS`, `READY`, `COMPLETED`, `CANCELLED`.
- Option groups belong to one product (copied per product, not shared), so editing one item never changes another. Group codes are unique per product, option codes unique per group.
- `POST /api/orders` takes an `idempotencyKey`; a repeat key returns the existing order with 200 instead of creating a second one.
- Rate limit on placing orders: about 5/min per IP and 3/min per table, answered with 429 `RATE_LIMITED` (Bucket4j + Redis, planned).
- Errors use RFC 7807 `ProblemDetail` plus a `code` field; the full list is in `docs/api-contract.md`.

## How to work with me
- I am learning Spring Boot. Explain the concept and why before showing backend code, and point to the official docs for it.
- Backend: guide me step by step and let me write the code myself, unless I explicitly ask you to write it.
- Frontend: you may implement fixes directly when I ask, then verify them in the browser.
- Before writing code, propose a short plan and wait for my OK.
- Chat with me in Vietnamese; give key technical terms in English with a short Vietnamese gloss.
- Never commit or push unless I ask.
- Commit messages follow Conventional Commits, as in `git log` (e.g. `feat(cart): ...`, `fix(frontend): ...`, `docs: ...`). Do not add `Co-Authored-By` or any AI attribution; I am the only contributor.
