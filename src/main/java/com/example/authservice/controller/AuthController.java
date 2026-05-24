package com.example.authservice.controller;

import com.example.authservice.model.User;
import com.example.authservice.model.ErrorResponse;
import com.example.authservice.service.UserService;
import com.example.authservice.util.PasswordUtil;
import com.example.authservice.util.PasswordValidator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.Map;
import java.util.regex.Pattern;

@RestController
@RequestMapping("/auth")
public class AuthController {

    @Autowired
    private UserService userService;

    private static final Pattern PHONE_PATTERN = Pattern.compile("^\\d{10}$");
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9+_.-]+@(.+)$");
    private static final Pattern OTP_PATTERN = Pattern.compile("^\\d{6}$");

    @PostMapping("/users")
    public ResponseEntity<?> signup(@RequestBody SignupRequest request) {
        // Validate phone
        if (request.getPhone() == null || request.getPhone().isBlank()) {
            return ResponseEntity.badRequest().body(new ErrorResponse("Phone is required", 400));
        }
        if (!PHONE_PATTERN.matcher(request.getPhone()).matches()) {
            return ResponseEntity.badRequest().body(new ErrorResponse("Phone must be a 10-digit number", 400));
        }

        // Validate firstName
        if (request.getFirstName() == null || request.getFirstName().isBlank()) {
            return ResponseEntity.badRequest().body(new ErrorResponse("First name is required", 400));
        }
        if (request.getFirstName().length() < 2) {
            return ResponseEntity.badRequest().body(new ErrorResponse("First name must be at least 2 characters", 400));
        }

        // Validate lastName
        if (request.getLastName() == null || request.getLastName().isBlank()) {
            return ResponseEntity.badRequest().body(new ErrorResponse("Last name is required", 400));
        }
        if (request.getLastName().length() < 2) {
            return ResponseEntity.badRequest().body(new ErrorResponse("Last name must be at least 2 characters", 400));
        }

        // Validate password
        if (request.getPassword() == null || request.getPassword().isBlank()) {
            return ResponseEntity.badRequest().body(new ErrorResponse("Password is required", 400));
        }
        PasswordValidator.ValidationResult passwordValidation = PasswordValidator.validate(request.getPassword());
        if (!passwordValidation.valid) {
            return ResponseEntity.badRequest().body(new ErrorResponse(passwordValidation.message, 400));
        }

        // Validate confirmPassword
        if (request.getConfirmPassword() == null || request.getConfirmPassword().isBlank()) {
            return ResponseEntity.badRequest().body(new ErrorResponse("Confirm password is required", 400));
        }

        // Validate password match
        if (!request.getPassword().equals(request.getConfirmPassword())) {
            return ResponseEntity.badRequest().body(new ErrorResponse("Passwords do not match", 400));
        }

        // Validate OTP
        if (request.getOtp() == null || request.getOtp().isBlank()) {
            return ResponseEntity.badRequest().body(new ErrorResponse("OTP is required", 400));
        }
        if (!OTP_PATTERN.matcher(request.getOtp()).matches()) {
            return ResponseEntity.badRequest().body(new ErrorResponse("OTP must be a 6-digit number", 400));
        }

        // TODO: For now skipping otp validation as no OTP service desinged yet.
        // Validate OTP against stored OTP
        // if (!userService.validateSignupOtp(request.getPhone(), request.getOtp())) {
        //     return ResponseEntity.badRequest().body(new ErrorResponse("Invalid or expired OTP", 400));
        // }

        // Validate email format if provided
        if (request.getEmail() != null && !request.getEmail().isBlank()) {
            if (!EMAIL_PATTERN.matcher(request.getEmail()).matches()) {
                return ResponseEntity.badRequest().body(new ErrorResponse("Invalid email format", 400));
            }
        }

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
    public ResponseEntity<?> updateUser(@PathVariable("id") String id, @RequestBody UpdateUserRequest request) {
        if (id == null || id.isBlank()) {
            return ResponseEntity.badRequest().body(new ErrorResponse("User id is required", 400));
        }

        User existingUser = userService.getUserById(id);
        if (existingUser == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ErrorResponse("User not found", 404));
        }

        if (request.getPassword() == null || request.getPassword().isBlank()) {
            return ResponseEntity.badRequest().body(new ErrorResponse("Password is required", 400));
        }

        PasswordValidator.ValidationResult passwordValidation = PasswordValidator.validate(request.getPassword());
        if (!passwordValidation.valid) {
            return ResponseEntity.badRequest().body(new ErrorResponse(passwordValidation.message, 400));
        }

        boolean otpProvided = request.getOtp() != null && !request.getOtp().isBlank();
        if (otpProvided) {
            if (!OTP_PATTERN.matcher(request.getOtp()).matches()) {
                return ResponseEntity.badRequest().body(new ErrorResponse("OTP must be a 6-digit number", 400));
            }
            if (!userService.validateResetOtp(existingUser.getPhone(), request.getOtp())) {
                return ResponseEntity.badRequest().body(new ErrorResponse("Invalid or expired OTP", 400));
            }
        }

        if (request.getPhone() != null && !request.getPhone().isBlank()) {
            if (!PHONE_PATTERN.matcher(request.getPhone()).matches()) {
                return ResponseEntity.badRequest().body(new ErrorResponse("Phone must be a 10-digit number", 400));
            }
            String existingPhoneOwnerId = userService.getUserIdByPhone(request.getPhone());
            if (existingPhoneOwnerId != null && !existingPhoneOwnerId.equals(id)) {
                return ResponseEntity.status(HttpStatus.CONFLICT).body(new ErrorResponse("Phone already registered", 409));
            }
            existingUser.setPhone(request.getPhone());
        }

        if (request.getFirstName() != null && !request.getFirstName().isBlank()) {
            if (request.getFirstName().length() < 2) {
                return ResponseEntity.badRequest().body(new ErrorResponse("First name must be at least 2 characters", 400));
            }
            existingUser.setFirstName(request.getFirstName());
        }

        if (request.getLastName() != null && !request.getLastName().isBlank()) {
            if (request.getLastName().length() < 2) {
                return ResponseEntity.badRequest().body(new ErrorResponse("Last name must be at least 2 characters", 400));
            }
            existingUser.setLastName(request.getLastName());
        }

        if (request.getEmail() != null && !request.getEmail().isBlank()) {
            if (!EMAIL_PATTERN.matcher(request.getEmail()).matches()) {
                return ResponseEntity.badRequest().body(new ErrorResponse("Invalid email format", 400));
            }
            String existingEmailOwnerId = userService.getUserIdByEmail(request.getEmail());
            if (existingEmailOwnerId != null && !existingEmailOwnerId.equals(id)) {
                return ResponseEntity.status(HttpStatus.CONFLICT).body(new ErrorResponse("Email already registered", 409));
            }
            existingUser.setEmail(request.getEmail());
        }

        existingUser.setPassword(PasswordUtil.hashPassword(request.getPassword()));
        existingUser.setUpdatedAt(Instant.now());

        userService.updateUser(existingUser);

        return ResponseEntity.ok(Map.of("message", "User updated successfully"));
    }

    public static class SignupRequest {
        private String phone;
        private String firstName;
        private String lastName;
        private String email;
        private String password;
        private String confirmPassword;
        private String otp;

        public String getPhone() {
            return phone;
        }

        public void setPhone(String phone) {
            this.phone = phone;
        }

        public String getFirstName() {
            return firstName;
        }

        public void setFirstName(String firstName) {
            this.firstName = firstName;
        }

        public String getLastName() {
            return lastName;
        }

        public void setLastName(String lastName) {
            this.lastName = lastName;
        }

        public String getEmail() {
            return email;
        }

        public void setEmail(String email) {
            this.email = email;
        }

        public String getPassword() {
            return password;
        }

        public void setPassword(String password) {
            this.password = password;
        }

        public String getConfirmPassword() {
            return confirmPassword;
        }

        public void setConfirmPassword(String confirmPassword) {
            this.confirmPassword = confirmPassword;
        }

        public String getOtp() {
            return otp;
        }

        public void setOtp(String otp) {
            this.otp = otp;
        }
    }

    public static class UpdateUserRequest {
        private String phone;
        private String firstName;
        private String lastName;
        private String email;
        private String password;
        private String otp;

        public String getPhone() {
            return phone;
        }

        public void setPhone(String phone) {
            this.phone = phone;
        }

        public String getFirstName() {
            return firstName;
        }

        public void setFirstName(String firstName) {
            this.firstName = firstName;
        }

        public String getLastName() {
            return lastName;
        }

        public void setLastName(String lastName) {
            this.lastName = lastName;
        }

        public String getEmail() {
            return email;
        }

        public void setEmail(String email) {
            this.email = email;
        }

        public String getPassword() {
            return password;
        }

        public void setPassword(String password) {
            this.password = password;
        }

        public String getOtp() {
            return otp;
        }

        public void setOtp(String otp) {
            this.otp = otp;
        }
    }
}

