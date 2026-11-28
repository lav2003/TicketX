# TicketX AI — Full-stack ticket booking application

TicketX is a React + Spring Boot application for browsing movies and showtimes, viewing seat maps, reserving seats, paying through Razorpay, viewing bookings, downloading PDF/QR tickets, and creating catalogue data through an admin area.

> **Important readiness notice:** This repository is a development/staging baseline, not a certified production-ready ticketing system. The source contains automated backend tests, but those tests and the full Docker/browser workflow could not be executed in the packaging environment used for this revision (Docker and Maven are unavailable; the frontend dependency install timed out). In addition, the payment/booking lifecycle and admin scope have known gaps listed under [Known limitations](#known-limitations). Do not process real customer payments or deploy this as a production ticketing service until those items are resolved and independently tested.

## Technology

- Frontend: React 18, Vite, React Router, Tailwind CSS, Axios
- Backend: Java 17, Spring Boot 3.5, Spring Security, JWT, Spring Data JPA
- Database: PostgreSQL 16
- Seat locks: Redis 7
- Live updates: STOMP over SockJS/WebSocket
- Payments: Razorpay Checkout + server-side signature verification
- Tickets: PDFBox and ZXing (PDF and QR generation)
- API documentation: springdoc OpenAPI / Swagger UI

## Requirements

For Docker-based setup:

- Docker Desktop with Docker Compose v2
- At least 4 GB RAM available to Docker
- Internet access for the first image/dependency download and Razorpay Checkout

For manual setup:

- Java 17+
- Maven 3.9+
- Node.js 20+ and npm
- PostgreSQL 16+
- Redis 7+

## 1. Configure local environment

Copy the example environment file:

```bash
cp .env.example .env
```

The included values are for local development only. Before sharing or deploying, replace the JWT secret, database password, admin password, and Razorpay credentials. Never commit `.env` or real credentials to Git.

Razorpay test credentials are required to exercise the payment gateway. Set `RAZORPAY_KEY_ID` and `RAZORPAY_KEY_SECRET` in `.env` to the test credentials from your Razorpay account. The placeholder values do not create real orders.

## 2. Start the complete stack with Docker

From the project root (the folder containing `docker-compose.yml`):

```bash
docker compose up --build -d
docker compose ps
```

Open:

- Frontend: http://localhost:5173
- Backend health: http://localhost:8080/actuator/health
- Swagger UI: http://localhost:8080/swagger-ui.html

View logs:

```bash
docker compose logs -f backend
docker compose logs -f frontend
```

Stop services without deleting database data:

```bash
docker compose down
```

**Do not use `docker compose down -v` if you want to preserve your PostgreSQL data.** The database is stored in the named `postgres_data` volume.

## 3. Default local admin

If `ADMIN_EMAIL` and `ADMIN_PASSWORD` are set in `.env`, the backend admin seeder creates the configured admin account when the application starts. Use the configured values to sign in. Change the password immediately and do not use a predictable password outside local development.

## 4. Manual development setup

Start PostgreSQL and Redis first, then configure the backend environment variables (`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `REDIS_HOST`, `REDIS_PORT`, `JWT_SECRET`, `ADMIN_EMAIL`, `ADMIN_PASSWORD`, `RAZORPAY_KEY_ID`, and `RAZORPAY_KEY_SECRET`).

Backend:

```bash
cd backend
mvn test
mvn spring-boot:run -Dspring-boot.run.profiles=sample-data
```

Frontend, in a second terminal:

```bash
cd frontend
npm install
npm run dev
```

Vite serves the frontend at http://localhost:5173 and proxies `/api` and `/ws` to the backend at port 8080.

## 5. Main application workflow

1. Browse the movie catalogue and choose a city.
2. Open a movie and select a showtime.
3. Open the seat map. Browsing seats is public; authentication is requested when reserving.
4. Sign in or register, select seats, and request a seat lock.
5. Continue to the payment page and initiate a Razorpay order.
6. Complete payment in Razorpay Checkout; the frontend submits the payment signature for backend verification.
7. View booking history and download the ticket PDF/QR where available.
8. Admin users can create catalogue entries through the current admin forms.

## 6. Automated tests

Backend test suite is located in `backend/src/test/java`. It covers:

- Authentication registration/login and protected routes
- Catalogue API and show/seat-map retrieval
- Redis-backed seat locking and duplicate-lock conflicts
- Booking creation, history, cancellation and invalid lock tokens
- Payment signature verification and webhook processing

Run:

```bash
cd backend
mvn test
```

The tests use H2 and embedded Redis and do not require a running PostgreSQL or Redis service. They do not replace a real Razorpay test-mode checkout or browser end-to-end test.

Frontend production build:

```bash
cd frontend
npm ci   # use npm install if package-lock.json has not yet been generated
npm run build
```

## 7. API overview

| Area | Base path | Access |
|---|---|---|
| Authentication | `/api/v1/auth` | Register/login public; `/me` authenticated |
| Catalogue | `/api/v1/catalog` | Public |
| Seat lock / booking | `/api/v1/bookings` | Authenticated |
| Payments | `/api/v1/payments` | Authenticated except signed webhook |
| Tickets | `/api/v1/tickets` | Authenticated; owner-only |
| Admin catalogue | `/api/v1/admin/catalog` | ADMIN role |
| WebSocket | `/ws` | SockJS/STOMP endpoint |

## Known limitations

The following are material gaps in the current source and must be addressed before production use:

1. **Booking/payment lifecycle:** the current `/bookings/confirm` path marks seats as `BOOKED` and creates a `CONFIRMED` booking before payment is completed. A failed or dismissed payment can therefore leave seats booked without a successful payment. A production design needs a pending-payment state, an expiry/reconciliation job, idempotent capture handling, and safe seat release/refund behavior.
2. **Payment integration:** live Razorpay order creation and checkout cannot be verified without valid Razorpay test credentials and external gateway access. Webhook secret configuration should be separated from the API key secret, webhook events should be idempotent, and payment amount/currency should be reconciled with the gateway before marking a booking paid.
3. **Admin scope:** the current admin UI provides create forms for movies, cities, venues and shows. It does not provide complete edit/delete workflows or comprehensive user, booking, seat, schedule and payment management.
4. **Seat-lock expiry events:** Redis TTL expiration does not itself publish an `AVAILABLE` WebSocket event. A production expiry/reconciliation mechanism is needed so clients reliably refresh stale locked seats.
5. **Production operations:** configure HTTPS, secure cookie/token strategy, secret management, database migrations/backups, rate limiting, audit logs, monitoring, payment webhook deployment, and load/concurrency testing before production.
6. **End-to-end verification:** a real two-browser concurrent-seat test, payment success/failure/cancel test, and full admin workflow test remain required.

## Revision notes

This packaging revision includes the following code corrections:

- Removed the generic Axios 401 full-page redirect. API errors are now returned to the calling screen rather than unconditionally navigating the user to `/`.
- Corrected the frontend SockJS endpoint from `/api/ws` to `/ws`, matching the Spring endpoint and Nginx route.
- Added the `/ws` proxy to Vite for local development.
- Added seat-map loading/error state cleanup to avoid stale state updates when changing show IDs.
- Added a guard for a missing Razorpay Checkout script and reset the payment loading state after verification.
- Added `.env.example` and parameterized PostgreSQL credentials in Docker Compose.

## Data safety

The Compose file uses a named `postgres_data` volume. `docker compose down` preserves it. Removing the volume destroys the local database; do not do so unless you intentionally want to reset all data.

## Login-first startup

The app now sends unauthenticated visitors to `/auth` before showing the movie catalogue. Users can switch between Login and Sign up on that screen. After successful authentication, TicketX returns the user to the originally requested page (or the home page when there was no requested page). Existing valid sessions continue to the app.

## Razorpay test payments

Payment initiation requires real Razorpay **Test Mode** credentials. The repository intentionally does not contain credentials. In the project root, create `.env` from `.env.example` if needed, then set:

```env
RAZORPAY_KEY_ID=rzp_test_your_actual_key_id
RAZORPAY_KEY_SECRET=your_actual_test_key_secret
```

Use the Key ID and Key Secret from the Razorpay Dashboard in Test Mode. Do not commit `.env` or share the secret. Restart the backend after changing the values:

```bash
docker compose up --build -d backend
```

If credentials are still placeholders, the payment API now returns a clear `503 Payment Not Configured` response instead of a generic payment-initiation failure. Successful real checkout still requires valid Razorpay credentials and must be verified in Razorpay Test Mode.
