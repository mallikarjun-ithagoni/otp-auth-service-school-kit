# otp-auth-service-school-kit

Simple OTP-based authentication service built with Spring Boot and Redis (or Memurai for development).

## Quick Start

Run Memurai/Redis on `localhost:6379`, then:

```bash
mvn clean package
java -jar target/otp-auth-service-school-kit-0.0.1-SNAPSHOT.jar
```

API is available at `http://localhost:8080`.

## Endpoints

### POST /auth/users
Create a new user (signup). See `USER_GUIDE.md` for full request schema and examples.

Example request:

```json
{
  "phone": "9876543210",
  "firstName": "John",
  "lastName": "Doe",
  "email": "john@example.com",
  "password": "Secret123!",
  "confirmPassword": "Secret123!",
  "otp": "123456"
}
```

Responses:
- `201 Created` — user created (returns `userId` and `message`)
- `400 Bad Request` — invalid input
- `409 Conflict` — phone or email already registered

### PUT /auth/users/{id}
Update user profile or reset password. Two supported flows:
- Profile update: include `password` and other optional profile fields (no `otp`).
- Forgot password: include `password` and `otp` (OTP must be valid for the user's phone).

Example (profile update):

```json
{
  "firstName": "Jane",
  "lastName": "Doe",
  "email": "jane.doe@example.com",
  "password": "NewSecret123!"
}
```

Example (forgot password):

```json
{
  "password": "NewSecret123!",
  "otp": "654321"
}
```

Responses:
- `200 OK` — user updated successfully
- `400 Bad Request` — validation error (missing/invalid password, otp, etc.)
- `404 Not Found` — user id not found
- `409 Conflict` — phone/email already taken

## Tests

Unit and controller tests were added. Run them with:

```bash
mvn test
```

## Notes

- The controller validates reset OTPs using the service; signup OTP validation is currently skipped (there is a TODO).
- Development uses Memurai on `localhost:6379` when Redis is not available.
- If Maven reports `illegal character: '\ufeff'`, save Java files without a UTF-8 BOM; the project includes a small note in `USER_GUIDE.md`.

For more details and examples, open `USER_GUIDE.md`.