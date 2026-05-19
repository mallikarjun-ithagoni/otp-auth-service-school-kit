# OTP Authentication Service - User Guide

## Overview

`otp-auth-service-school-kit` is a Spring Boot application that provides passwordless authentication using a one-time password (OTP) and issues a JWT token after successful verification.

The service stores OTP values in Redis and currently prints the OTP to the application console for testing purposes.

## Prerequisites

- Java 17 or newer
- Maven
- Redis instance accessible at `localhost:6379`

## Start Redis

### Docker
```bash
docker run -d -p 6379:6379 redis
```

### Local install
Ensure Redis is installed and running on port `6379`.

## Run the Application

From the project root:
```bash
mvn spring-boot:run
```

The service starts on:

```text
http://localhost:8080
```

## API Endpoints

### 1. Send OTP

- Endpoint: `POST /auth/send-otp`
- Query parameter: `phone`
- Example:
  ```bash
  curl -X POST "http://localhost:8080/auth/send-otp?phone=9876543210"
  ```
- Response:
  ```text
  OTP sent
  ```

- Notes:
  - The OTP is generated and stored in Redis for 5 minutes.
  - Currently the OTP is printed to the application console.

### 2. Verify OTP

- Endpoint: `POST /auth/verify-otp`
- Query parameters: `phone`, `otp`
- Example:
  ```bash
  curl -X POST "http://localhost:8080/auth/verify-otp?phone=9876543210&otp=123456"
  ```
- Success response:
  ```json
  {
    "token": "JWT_TOKEN"
  }
  ```
- Failure response: `401 Unauthorized` with body `Invalid OTP`

## How It Works

1. The client requests an OTP for a phone number.
2. The application generates a 6-digit OTP and saves it to Redis with a 5-minute TTL.
3. The OTP is sent to the user (for now, printed to the console).
4. The client submits the phone number and OTP.
5. The server validates the OTP against Redis.
6. If valid, the server removes the OTP and returns a JWT token.

## Configuration

### `src/main/resources/application.yml`

```yaml
server:
  port: 8080

spring:
  redis:
    host: localhost
    port: 6379
```

### JWT settings

- Token expiration: 24 hours
- Secret key: `change-this-secret`

> Important: Replace the hard-coded JWT secret with a secure secret or configuration property before deploying to production.

## Project Structure

```text
src/main/java/com/example/authservice
├── AuthServiceApplication.java
├── controller
│   └── AuthController.java
├── service
│   └── OtpService.java
└── util
    └── JwtUtil.java
```

## Troubleshooting

### Redis connection failure
- Confirm Redis is running:
  ```bash
docker ps
```
- Confirm host and port in `application.yml`.

### Invalid OTP
- OTP expires after 5 minutes.
- OTP is deleted after successful verification.
- Ensure the OTP submitted matches the one printed to the console.

### Port already in use
- Change the server port in `application.yml`:
  ```yaml
  server:
    port: 8081
  ```

## Next Improvements

- Add a real SMS provider integration (Twilio, AWS SNS, etc.)
- Externalize JWT secret and expiry values
- Add user records and persistence layer
- Protect endpoints with Spring Security filters
- Add rate limiting and brute-force protection
- Add robust logging and monitoring

## Notes

- OTP generation is handled by `OtpService`.
- Redis is used for temporary OTP storage.
- JWT creation is handled by `JwtUtil`.
- `AuthController` exposes the REST endpoints.

