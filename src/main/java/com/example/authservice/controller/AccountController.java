package com.example.authservice.controller;

import com.example.authservice.model.User;
import com.example.authservice.service.AuthService;
import com.example.authservice.service.OtpService;
import com.example.authservice.service.TokenService;
import com.example.authservice.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/account")
public class AccountController {

    @Autowired
    private AuthService authService;

    @Autowired
    private UserService userService;

    @Autowired
    private OtpService otpService;

    @Autowired
    private TokenService tokenService;

    @GetMapping("/profile")
    public ResponseEntity<?> getProfile(@RequestHeader(value = "Authorization", required = false) String authorization) {
        User user = authService.authenticate(authorization);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Unauthorized"));
        }
        Map<String, Object> response = new HashMap<>();
        response.put("userId", user.getId());
        response.put("phone", user.getPhone());
        response.put("name", user.getName());
        response.put("email", user.getEmail());
        response.put("address", user.getAddress());
        response.put("emailVerified", user.isEmailVerified());
        response.put("createdAt", user.getCreatedAt());
        response.put("updatedAt", user.getUpdatedAt());
        return ResponseEntity.ok(response);
    }

    @PutMapping("/profile")
    public ResponseEntity<?> updateProfile(@RequestHeader(value = "Authorization", required = false) String authorization,
                                           @RequestBody UpdateProfileRequest request) {
        User user = authService.authenticate(authorization);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Unauthorized"));
        }
        if (request.getEmail() != null && !request.getEmail().isBlank() && !request.getEmail().equalsIgnoreCase(user.getEmail()) && userService.existsByEmail(request.getEmail())) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", "Email already registered"));
        }
        if (request.getName() != null) {
            user.setName(request.getName());
        }
        if (request.getAddress() != null) {
            user.setAddress(request.getAddress());
        }
        if (request.getEmail() != null && !request.getEmail().isBlank() && !request.getEmail().equalsIgnoreCase(user.getEmail())) {
            user.setEmail(request.getEmail());
            user.setEmailVerified(false);
        }
        user.setUpdatedAt(Instant.now());
        userService.updateUser(user);
        return ResponseEntity.ok(Map.of("message", "Profile updated successfully"));
    }

    @PostMapping("/change-phone")
    public ResponseEntity<?> changePhone(@RequestHeader(value = "Authorization", required = false) String authorization,
                                         @RequestBody ChangePhoneRequest request) {
        User user = authService.authenticate(authorization);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Unauthorized"));
        }
        if (request.getNewPhone() == null || request.getNewPhone().isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "New phone is required"));
        }
        if (userService.existsByPhone(request.getNewPhone())) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", "Phone already registered"));
        }
        String otp = otpService.generatePhoneChangeOtp(user.getPhone(), request.getNewPhone());
        System.out.println("Phone change OTP for " + request.getNewPhone() + ": " + otp);
        return ResponseEntity.ok(Map.of("message", "OTP sent to new phone"));
    }

    @PostMapping("/confirm-change-phone")
    public ResponseEntity<?> confirmChangePhone(@RequestHeader(value = "Authorization", required = false) String authorization,
                                                @RequestBody ConfirmChangePhoneRequest request) {
        User user = authService.authenticate(authorization);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Unauthorized"));
        }
        if (request.getNewPhone() == null || request.getNewPhone().isBlank() || request.getOtp() == null || request.getOtp().isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "New phone and OTP are required"));
        }
        if (!otpService.validatePhoneChangeOtp(user.getPhone(), request.getNewPhone(), request.getOtp())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Invalid OTP"));
        }
        try {
            userService.changePhone(user, request.getNewPhone());
        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", e.getMessage()));
        }
        return ResponseEntity.ok(Map.of("message", "Phone number changed successfully"));
    }

    @DeleteMapping("/delete")
    public ResponseEntity<?> requestDelete(@RequestHeader(value = "Authorization", required = false) String authorization) {
        User user = authService.authenticate(authorization);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Unauthorized"));
        }
        String otp = otpService.generateDeleteOtp(user.getPhone());
        System.out.println("Account deletion OTP for " + user.getPhone() + ": " + otp);
        return ResponseEntity.ok(Map.of("message", "OTP sent for account deletion"));
    }

    @PostMapping("/confirm-delete")
    public ResponseEntity<?> confirmDelete(@RequestHeader(value = "Authorization", required = false) String authorization,
                                           @RequestBody ConfirmDeleteRequest request) {
        User user = authService.authenticate(authorization);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Unauthorized"));
        }
        if (request.getOtp() == null || request.getOtp().isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "OTP is required"));
        }
        if (!otpService.validateDeleteOtp(user.getPhone(), request.getOtp())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Invalid OTP"));
        }
        user.setDeleteRequestedAt(Instant.now());
        userService.updateUser(user);
        return ResponseEntity.ok(Map.of("message", "Account scheduled for deletion (7-day grace period)"));
    }

    @PostMapping("/cancel-delete")
    public ResponseEntity<?> cancelDelete(@RequestHeader(value = "Authorization", required = false) String authorization) {
        User user = authService.authenticate(authorization);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Unauthorized"));
        }
        if (user.getDeleteRequestedAt() == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "No pending deletion"));
        }
        user.setDeleteRequestedAt(null);
        userService.updateUser(user);
        return ResponseEntity.ok(Map.of("message", "Account deletion cancelled"));
    }

    @GetMapping("/activity-log")
    public ResponseEntity<?> getActivityLog(@RequestHeader(value = "Authorization", required = false) String authorization,
                                            @RequestParam(value = "limit", defaultValue = "50") int limit,
                                            @RequestParam(value = "offset", defaultValue = "0") int offset) {
        User user = authService.authenticate(authorization);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Unauthorized"));
        }
        List<Map<String, Object>> log = tokenService.getActivityLog(user.getPhone(), limit, offset);
        return ResponseEntity.ok(log);
    }

    @GetMapping("/sessions")
    public ResponseEntity<?> getSessions(@RequestHeader(value = "Authorization", required = false) String authorization) {
        User user = authService.authenticate(authorization);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Unauthorized"));
        }
        List<Map<String, Object>> sessions = tokenService.getActiveSessions(user.getPhone());
        return ResponseEntity.ok(sessions);
    }

    public static class UpdateProfileRequest {
        private String name;
        private String address;
        private String email;

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getAddress() {
            return address;
        }

        public void setAddress(String address) {
            this.address = address;
        }

        public String getEmail() {
            return email;
        }

        public void setEmail(String email) {
            this.email = email;
        }
    }

    public static class ChangePhoneRequest {
        private String newPhone;

        public String getNewPhone() {
            return newPhone;
        }

        public void setNewPhone(String newPhone) {
            this.newPhone = newPhone;
        }
    }

    public static class ConfirmChangePhoneRequest {
        private String newPhone;
        private String otp;

        public String getNewPhone() {
            return newPhone;
        }

        public void setNewPhone(String newPhone) {
            this.newPhone = newPhone;
        }

        public String getOtp() {
            return otp;
        }

        public void setOtp(String otp) {
            this.otp = otp;
        }
    }

    public static class ConfirmDeleteRequest {
        private String otp;

        public String getOtp() {
            return otp;
        }

        public void setOtp(String otp) {
            this.otp = otp;
        }
    }
}
