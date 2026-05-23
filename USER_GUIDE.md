# OTP Auth Service - User Guide

## Overview

`otp-auth-service-school-kit` is a Spring Boot application that exposes a single user signup endpoint under `/auth/users`.

The repository is built around:

- `src/main/java/com/example/authservice/AuthServiceApplication.java` — Spring Boot entry point
- `src/main/java/com/example/authservice/controller/AuthController.java` — signup REST controller
- `src/main/java/com/example/authservice/service/UserService.java` — user persistence and lookup
- `src/main/java/com/example/authservice/model/User.java` — user model
- `src/main/java/com/example/authservice/model/ErrorResponse.java` — error response payload
- `src/main/resources/application.yml` — app configuration
- `rest-endpoints-config.yaml` — API design and expected request schema

## Prerequisites

- Java 17 or newer
- Maven
- Memurai or Redis-compatible server running on `localhost:6379`

> This repo uses Memurai in development. Memurai is Redis-compatible and the application uses Spring Data Redis.

## Configuration

The application listens on port `8080` and connects to Redis/Memurai on `localhost:6379` by default.

`src/main/resources/application.yml`:

```yaml
server:
  port: 8080

spring:
  redis:
    host: localhost
    port: 6379
```

## Build and Run

From the repository root:

```bash
mvn clean package
java -jar target/otp-auth-service-school-kit-0.0.1-SNAPSHOT.jar
```

Or run directly with Maven:

```bash
mvn spring-boot:run
```

Once started, the app is available at:

```text
http://localhost:8080
```

## API Endpoint

### `POST /auth/users`

Create a new user account.

#### Request body

The request must be JSON and include these fields:

- `phone` (string, required): 10-digit phone number
- `firstName` (string, required): at least 2 characters
- `lastName` (string, required): at least 2 characters
- `password` (string, required): at least 8 characters, uppercase, lowercase, number, special char
- `confirmPassword` (string, required): must match `password`
- `otp` (string, required): 6-digit OTP
- `email` (string, optional): valid email format

Example:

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

#### Expected responses

- `201 Created`
  - Body:
    ```json
    {
      "userId": "<uuid>",
      "message": "User created successfully"
    }
    ```
- `400 Bad Request`
  - Body:
    ```json
    {
      "error": "...",
      "timestamp": "<iso-8601>",
      "status": 400
    }
    ```
- `409 Conflict`
  - Body:
    ```json
    {
      "error": "Phone already registered",
      "timestamp": "<iso-8601>",
      "status": 409
    }
    ```

## Important Behavior Notes

- The current implementation checks for duplicate `phone` and duplicate `email` values in Redis.
- The code currently has a TODO for OTP validation in `AuthController.java`.
  - That means the endpoint expects an `otp` field, but the validation is skipped until an OTP service is added.
- Password hashing is enabled via `PasswordUtil`.

## Troubleshooting

### Memurai CLI unavailable

If `redis-cli` is not installed, use Memurai's CLI if available or install Redis CLI separately.

### Stale test data

If signup returns `409 Phone already registered` or `409 Email already registered` on a new attempt, data may remain in Memurai from an earlier run.

To clear keys in development:

```powershell
& 'C:\Program Files\Memurai\bin\memurai-cli.exe' DEL "user:9876543210"
& 'C:\Program Files\Memurai\bin\memurai-cli.exe' DEL "email:john@example.com"
```

Or flush the DB entirely (dev only):

```powershell
& 'C:\Program Files\Memurai\bin\memurai-cli.exe' FLUSHDB
```

### BOM file issue

If Maven reports `illegal character: '\ufeff'` for a Java source file, ensure the file is saved without a UTF-8 BOM.

## Notes

The API contract is defined in `rest-endpoints-config.yaml`, which is the source of truth for the `/auth/users` request and response shape.

This document is intended to help developers run and test the repository locally.
