## Plan: REST API design for auth service

TL;DR: Create a repository-level plan.md containing the full REST API design for phone-only signup, OTP-based passwordless signin, and delivery OTP validation. The document should define endpoints, request/response contracts, OTP lifecycle, user models, and best practices for secure auth and delivery verification.

**Steps**
1. Create `plan.md` in the repository root.
   - Include the overall service goals and design constraints.
   - Keep the current `/auth/send-otp` and `/auth/verify-otp` endpoints for OTP flows.
   - Add `/auth/signup`, `/auth/login`, `/auth/delivery-otp`, and `/auth/delivery-verify`.
2. Define the API contract.
   - Sign-up uses phone only.
   - Sign-in uses OTP only, no password required.
   - Delivery verification sends OTP to the customer and the delivery agent validates it.
3. Design supporting models and storage.
   - Persist a `User` record with `id`, `phone`, `name`, `role`, and timestamps.
   - Use Redis for ephemeral OTP storage with separate keys for login and delivery OTPs.
   - Keep JWT tokens for session authentication.
4. Document security and best practices.
   - Strong input validation, HTTPS, JWT secret management, and OTP expiry.
   - Rate limiting, account lockout, SMS provider integration, and logging.
5. Keep the plan actionable.
   - Reference current files for implementation.
   - List verification steps to ensure the design matches existing code and requirements.

**Repository plan content**
- File path: `plan.md`
- Purpose: repository-level design and specification document
- Target audience: developers implementing the auth service and any reviewers

**REST API design**

### 1. Signup
- Endpoint: `POST /auth/signup`
- Request body:
  - `phone` (string, required)
  - `name` (string, optional)
  - `address` (string, optional)
- Response:
  - `201 Created` with `{ "userId": "...", "message": "Signup successful" }`
  - `400 Bad Request` for invalid phone
  - `409 Conflict` if phone already exists
- Notes:
  - Sign-up uses phone only.
  - Optionally send a verification OTP after signup if you want phone validation before first login.

### 2. Login (OTP)
- Endpoint: `POST /auth/login`
- Request body:
  - `phone` (string, required)
- Response:
  - `200 OK` with `{ "message": "OTP sent" }`
  - `404 Not Found` if phone is not registered
  - `429 Too Many Requests` if rate limited
- Notes:
  - This endpoint triggers a login OTP, not a password.
  - The OTP is stored temporarily in Redis and sent to the customer’s phone via SMS provider.

### 3. Verify OTP
- Endpoint: `POST /auth/verify-otp`
- Request body:
  - `phone` (string, required)
  - `otp` (string, required)
- Response:
  - `200 OK` with `{ "token": "JWT_TOKEN" }`
  - `401 Unauthorized` if invalid or expired OTP
- Notes:
  - On success, delete the OTP from Redis.
  - Issue a JWT token for authenticated webpage sessions.

### 4. Delivery OTP issuance
- Endpoint: `POST /auth/delivery-otp`
- Request body:
  - `orderId` (string, required)
  - `phone` (string, required)
- Response:
  - `200 OK` with `{ "message": "Delivery OTP sent" }`
  - `404 Not Found` if customer phone/order is invalid
- Notes:
  - OTP is sent to the customer’s phone.
  - Store the delivery OTP in Redis keyed by `delivery:<orderId>`.
  - TTL should be short, e.g. 3–5 minutes.

### 5. Delivery OTP verification
- Endpoint: `POST /auth/delivery-verify`
- Request body:
  - `orderId` (string, required)
  - `phone` (string, required)
  - `otp` (string, required)
- Response:
  - `200 OK` with `{ "verified": true }`
  - `401 Unauthorized` if OTP invalid or expired
  - `404 Not Found` if order or phone mismatch
- Notes:
  - Delivery agent enters the OTP received by customer.
  - Only validate once and then delete the OTP.

### 6. Optional: refresh token
- Endpoint: `POST /auth/refresh-token`
- Request body:
  - `refreshToken` (string, required)
- Response:
  - `200 OK` with `{ "token": "NEW_JWT_TOKEN" }`
- Notes:
  - Useful if you want longer-lived sessions without forcing full login.

**Supporting models and lifecycle**

- `User` fields:
  - `id`, `phone`, `name`, `role`, `createdAt`, `updatedAt`
- Redis keys:
  - `otp:login:<phone>`
  - `otp:delivery:<orderId>`
- OTP behavior:
  - 6-digit numeric code
  - TTL 3–5 minutes
  - one-time use only

**Best practices**

- Use HTTPS for every endpoint.
- Store JWT secret outside source code.
- Hash any password if added later.
- Validate phone format and payloads.
- Apply rate limits on OTP issuance and verification.
- Log auth and delivery events for audit.
- Use a real SMS provider in production.
- Keep delivery OTP logic separate from login OTP logic.

**Relevant implementation references**
- `src/main/java/com/example/authservice/controller/AuthController.java`
- `src/main/java/com/example/authservice/service/OtpService.java`
- `src/main/java/com/example/authservice/util/JwtUtil.java`
- `src/main/resources/application.yml`
- `pom.xml`

**Verification**
1. Confirm `plan.md` content matches current code and requirements.
2. Verify the API contract uses phone-only signup and OTP-only login.
3. Validate the delivery OTP flow is customer-facing but agent-verified.

**Decisions**
- Signup is phone-only.
- Signin is OTP-based passwordless.
- Delivery OTP is customer-sent and agent-verified.

**Further considerations**
1. Capture user profile data during phone-based signup.
2. Tie delivery OTP to order ID or delivery transaction.
3. Decide whether to include delivery agent metadata in the verification flow.
