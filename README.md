# otp-auth-service-school-kit

This project is a simple OTP-based authentication service built with Spring Boot and Redis.

## User Guide

See `src/main/resources/otp-auth-user-guide.md` for setup, API usage, and troubleshooting instructions.


As Redis not installed on my machine and not running redis on docker. I am using Memurai for Redis, it runs on port 6379, only for development.

Testing of API:

POST: localhost:8080/auth/users
  "phone": "9876543210",
  "firstName": "John",
  "lastName": "Doe",
  "email": "john@example.com",
  "password": "Secret123!",
  "confirmPassword": "Secret123!",
  "otp": "123456" //skipping validation in code for now.
}
201: {"message":"User created successfully","userId":"0b090cfc-0b59-4b5d-89c4-ab0373ed37b8"}
409: {"error":"Phone already registered"}