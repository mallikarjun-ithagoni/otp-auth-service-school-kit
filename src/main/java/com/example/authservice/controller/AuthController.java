package com.example.authservice.controller;

import com.example.authservice.dto.SignupRequest;
import com.example.authservice.dto.UpdateUserRequest;
import com.example.authservice.model.User;
import com.example.authservice.model.ErrorResponse;
import com.example.authservice.service.UserService;
import com.example.authservice.util.PasswordUtil;
import com.example.authservice.util.PasswordValidator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.time.Instant;
import java.util.Map;

@RestController
@RequestMapping("/auth")
public class AuthController {

    @Autowired
    private UserService userService;

    @PostMapping("/users")
    public ResponseEntity<?> signup(@Valid @RequestBody SignupRequest request) {
        // Check if phone already registered
        if (userService.existsByPhone(request.getPhone())) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(new ErrorResponse("Phone already registered", 409));
        }

        // Check if email already registered
        if (request.getEmail() != null && !request.getEmail().isBlank() && userService.existsByEmail(request.getEmail())) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(new ErrorResponse("Email already registered", 409));
        }

        // Create user
        User user = userService.createUser(
                request.getPhone(),
                request.getFirstName(),
                request.getLastName(),
                request.getPassword(),
                request.getEmail()
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "userId", user.getId(),
                "message", "User created successfully"
        ));
    }

    @PutMapping("/users/{id}")
    public ResponseEntity<?> updateUser(@PathVariable("id") String id, @Valid @RequestBody UpdateUserRequest request) {
        if (id == null || id.isBlank()) {
            return ResponseEntity.badRequest().body(new ErrorResponse("User id is required", 400));
        }

        User existingUser = userService.getUserById(id);
        if (existingUser == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ErrorResponse("User not found", 404));
        }

        boolean otpProvided = request.getOtp() != null && !request.getOtp().isBlank();
        if (otpProvided) {
            if (!userService.validateResetOtp(existingUser.getPhone(), request.getOtp())) {
                return ResponseEntity.badRequest().body(new ErrorResponse("Invalid or expired OTP", 400));
            }
        }

        if (request.getPhone() != null && !request.getPhone().isBlank()) {
            String existingPhoneOwnerId = userService.getUserIdByPhone(request.getPhone());
            if (existingPhoneOwnerId != null && !existingPhoneOwnerId.equals(id)) {
                return ResponseEntity.status(HttpStatus.CONFLICT).body(new ErrorResponse("Phone already registered", 409));
            }
            existingUser.setPhone(request.getPhone());
        }

        if (request.getFirstName() != null && !request.getFirstName().isBlank()) {
            existingUser.setFirstName(request.getFirstName());
        }

        if (request.getLastName() != null && !request.getLastName().isBlank()) {
            existingUser.setLastName(request.getLastName());
        }

        if (request.getEmail() != null && !request.getEmail().isBlank()) {
            String existingEmailOwnerId = userService.getUserIdByEmail(request.getEmail());
            if (existingEmailOwnerId != null && !existingEmailOwnerId.equals(id)) {
                return ResponseEntity.status(HttpStatus.CONFLICT).body(new ErrorResponse("Email already registered", 409));
            }
            existingUser.setEmail(request.getEmail());
        }

        if (request.getPassword() != null && !request.getPassword().isBlank()) {
            // Validate password
            PasswordValidator.ValidationResult passwordValidation = PasswordValidator.validate(request.getPassword());
            if (!passwordValidation.valid) {
                return ResponseEntity.badRequest().body(new ErrorResponse(passwordValidation.message, 400));
            }
            existingUser.setPassword(PasswordUtil.hashPassword(request.getPassword()));
        }

        existingUser.setUpdatedAt(Instant.now());
        userService.updateUser(existingUser);

        return ResponseEntity.ok(Map.of("message", "User updated successfully"));
    }
}

