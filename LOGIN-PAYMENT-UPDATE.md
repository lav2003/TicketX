# TicketX login and payment update

- Added a login/signup-first entry route at `/auth`.
- Protected the movie catalogue, seat map, bookings, AI and admin routes behind authentication.
- After login/signup, return to the originally requested route, otherwise go to `/`.
- Kept the existing navbar, catalogue, seat map and booking UI unchanged after authentication.
- Added a backend configuration check so placeholder Razorpay keys return an actionable HTTP 503 error.
- Payment UI now displays the backend's actual error message.

## Required for payment

Set real Razorpay Test Mode credentials in the root `.env` file:

`RAZORPAY_KEY_ID=rzp_test_...`

`RAZORPAY_KEY_SECRET=...`

Then rebuild/restart the backend. Payment cannot be completed against Razorpay without valid credentials. Do not use real/live credentials for local testing.

## Validation status

Source and ZIP structure checked. Frontend production build and backend Maven build were not run in this environment because frontend dependencies and Docker/Maven build runtime are unavailable here. Run `docker compose up --build -d` on the development machine and test the full checkout with Razorpay Test Mode credentials.
