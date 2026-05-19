package com.example.authservice.controller;

import com.example.authservice.model.User;
import com.example.authservice.service.AuthService;
import com.example.authservice.service.OtpService;
import com.example.authservice.service.TokenService;
import com.example.authservice.service.UserService;
import com.example.authservice.util.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/auth")
public class AuthController {

    @Autowired
    private OtpService otpService;

    @Autowired
    private UserService userService;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private TokenService tokenService;

    @Autowired
    private AuthService authService;

    @PostMapping("/signup")
    public ResponseEntity<?> signup(@RequestBody SignupRequest request) {
        if (request.getPhone() == null || request.getPhone().isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Phone is required"));
        }
        if (userService.existsByPhone(request.getPhone())) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", "Phone already registered"));
        }
        if (request.getEmail() != null && !request.getEmail().isBlank() && userService.existsByEmail(request.getEmail())) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", "Email already registered"));
        }
        User user = userService.createUser(request.getPhone(), request.getName(), request.getAddress(), request.getEmail());
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "userId", user.getId(),
                "message", "Signup successful"
        ));
    }

    @PostMapping("/users")
    public ResponseEntity<?> createUser(@RequestBody UserCreateRequest request) {
        // Validate required fields
        if (request.getPhone() == null || request.getPhone().isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Phone is required"));
        }
        if (request.getFirstName() == null || request.getFirstName().isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "First name is required"));
        }
        if (request.getLastName() == null || request.getLastName().isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Last name is required"));
        }
        if (request.getPassword() == null || request.getPassword().isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Password is required"));
        }
        if (request.getConfirmPassword() == null || request.getConfirmPassword().isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Confirm password is required"));
        }
        if (request.getOtp() == null || request.getOtp().isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "OTP is required"));
        }

        // Validate password match
        if (!request.getPassword().equals(request.getConfirmPassword())) {
            return ResponseEntity.badRequest().body(Map.of("error", "Password and confirm password do not match"));
        }

        // Validate password policy
        String passwordValidation = userService.validatePassword(request.getPassword());
        if (!passwordValidation.equals("valid")) {
            return ResponseEntity.badRequest().body(Map.of("error", passwordValidation));
        }

        // Check if phone already registered
        if (userService.existsByPhone(request.getPhone())) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", "Phone already registered"));
        }

        // Check if email already registered (if provided)
        if (request.getEmail() != null && !request.getEmail().isBlank() && userService.existsByEmail(request.getEmail())) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", "Email already registered"));
        }

        // Validate OTP
        if (!otpService.validateSignupOtp(request.getPhone(), request.getOtp())) {
            return ResponseEntity.badRequest().body(Map.of("error", "Invalid or expired OTP"));
        }

        // Create user with hashed password
        User user = userService.createUserWithPassword(
                request.getPhone(),
                request.getFirstName(),
                request.getLastName(),
                request.getPassword(),
                request.getEmail()
        );

        // Log activity
        tokenService.logActivity(user.getPhone(), "USER_CREATED", "SUCCESS", null, null);

        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "userId", user.getId(),
                "message", "User created successfully"
        ));
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest request) {
        if (request.getPhone() == null || request.getPhone().isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Phone is required"));
        }
        if (!userService.existsByPhone(request.getPhone())) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "User not found"));
        }
        String otp = otpService.generateLoginOtp(request.getPhone());
        String sessionId = tokenService.createLoginRequestSession(request.getPhone());
        System.out.println("Login OTP for " + request.getPhone() + ": " + otp);
        return ResponseEntity.ok(Map.of(
                "message", "OTP sent successfully",
                "sessionId", sessionId
        ));
    }

    @PostMapping("/verify-otp")
    public ResponseEntity<?> verifyOtp(@RequestBody VerifyOtpRequest request) {
        if (request.getPhone() == null || request.getPhone().isBlank() || request.getOtp() == null || request.getOtp().isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Phone and OTP are required"));
        }
        if (!otpService.validateLoginOtp(request.getPhone(), request.getOtp())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Invalid or expired OTP"));
        }
        String token = jwtUtil.generateAccessToken(request.getPhone());
        String refreshToken = tokenService.createRefreshToken(request.getPhone());
        tokenService.createSession(token, request.getPhone());
        tokenService.logActivity(request.getPhone(), "OTP_VERIFIED", "SUCCESS", null, null);
        return ResponseEntity.ok(Map.of(
                "token", token,
                "refreshToken", refreshToken,
                "expiresIn", 900
        ));
    }

    @PostMapping("/refresh-token")
    public ResponseEntity<?> refreshToken(@RequestBody RefreshTokenRequest request) {
        if (request.getRefreshToken() == null || request.getRefreshToken().isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Refresh token is required"));
        }
        String phone = tokenService.getPhoneForRefreshToken(request.getRefreshToken());
        if (phone == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Invalid or expired refresh token"));
        }
        String token = jwtUtil.generateAccessToken(phone);
        tokenService.createSession(token, phone);
        return ResponseEntity.ok(Map.of(
                "token", token,
                "expiresIn", 900
        ));
    }

    @PostMapping("/logout")
    public ResponseEntity<?> logout(@RequestHeader(value = "Authorization", required = false) String authorizationHeader) {
        User user = authService.authenticate(authorizationHeader);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Unauthorized"));
        }
        String token = authService.extractToken(authorizationHeader);
        tokenService.invalidateSessionByToken(token);
        tokenService.blacklistToken(token);
        tokenService.logActivity(user.getPhone(), "LOGOUT", "SUCCESS", null, null);
        return ResponseEntity.ok(Map.of("message", "Logout successful"));
    }

    @PostMapping("/logout-all-devices")
    public ResponseEntity<?> logoutAllDevices(@RequestHeader(value = "Authorization", required = false) String authorizationHeader) {
        User user = authService.authenticate(authorizationHeader);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Unauthorized"));
        }
        tokenService.invalidateAllSessions(user.getPhone());
        tokenService.logActivity(user.getPhone(), "LOGOUT_ALL", "SUCCESS", null, null);
        return ResponseEntity.ok(Map.of("message", "Logged out from all devices"));
    }

    @PostMapping("/send-email-verification")
    public ResponseEntity<?> sendEmailVerification(@RequestHeader(value = "Authorization", required = false) String authorizationHeader,
                                                   @RequestBody EmailRequest request) {
        User user = authService.authenticate(authorizationHeader);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Unauthorized"));
        }
        if (request.getEmail() == null || request.getEmail().isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Email is required"));
        }
        if (!request.getEmail().equalsIgnoreCase(user.getEmail())) {
            return ResponseEntity.badRequest().body(Map.of("error", "Email does not match authenticated user"));
        }
        String otp = otpService.generateEmailVerificationOtp(user.getPhone());
        System.out.println("Email verification OTP for " + user.getEmail() + ": " + otp);
        return ResponseEntity.ok(Map.of("message", "Verification email sent"));
    }

    @PostMapping("/verify-email")
    public ResponseEntity<?> verifyEmail(@RequestHeader(value = "Authorization", required = false) String authorizationHeader,
                                         @RequestBody VerifyEmailRequest request) {
        User user = authService.authenticate(authorizationHeader);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Unauthorized"));
        }
        if (request.getEmail() == null || request.getEmail().isBlank() || request.getOtp() == null || request.getOtp().isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Email and OTP are required"));
        }
        if (!request.getEmail().equalsIgnoreCase(user.getEmail())) {
            return ResponseEntity.badRequest().body(Map.of("error", "Email does not match authenticated user"));
        }
        if (!otpService.validateEmailVerificationOtp(user.getPhone(), request.getOtp())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Invalid OTP"));
        }
        user.setEmailVerified(true);
        userService.updateUser(user);
        tokenService.logActivity(user.getPhone(), "EMAIL_VERIFIED", "SUCCESS", null, null);
        return ResponseEntity.ok(Map.of("message", "Email verified successfully"));
    }

    @PostMapping("/request-recovery")
    public ResponseEntity<?> requestRecovery(@RequestBody RecoveryRequest request) {
        if (request.getEmail() == null || request.getEmail().isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Email is required"));
        }
        User user = userService.findByEmail(request.getEmail());
        if (user == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "Account not found"));
        }
        String recoveryToken = tokenService.createRecoveryToken(user.getPhone());
        System.out.println("Recovery token for " + request.getEmail() + ": " + recoveryToken);
        return ResponseEntity.ok(Map.of("message", "Recovery email sent"));
    }

    @PostMapping("/verify-recovery")
    public ResponseEntity<?> verifyRecovery(@RequestBody RecoveryVerifyRequest request) {
        if (request.getRecoveryToken() == null || request.getRecoveryToken().isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Recovery token is required"));
        }
        String phone = tokenService.getPhoneForRecoveryToken(request.getRecoveryToken());
        if (phone == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Invalid or expired recovery token"));
        }
        String token = jwtUtil.generateAccessToken(phone);
        tokenService.createSession(token, phone);
        return ResponseEntity.ok(Map.of("token", token));
    }

    public static class SignupRequest {
        private String phone;
        private String name;
        private String address;
        private String email;

        public String getPhone() {
            return phone;
        }

        public void setPhone(String phone) {
            this.phone = phone;
        }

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

    public static class UserCreateRequest {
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

    public static class LoginRequest {
        private String phone;

        public String getPhone() {
            return phone;
        }

        public void setPhone(String phone) {
            this.phone = phone;
        }
    }

    public static class VerifyOtpRequest {
        private String phone;
        private String otp;

        public String getPhone() {
            return phone;
        }

        public void setPhone(String phone) {
            this.phone = phone;
        }

        public String getOtp() {
            return otp;
        }

        public void setOtp(String otp) {
            this.otp = otp;
        }
    }

    public static class RefreshTokenRequest {
        private String refreshToken;

        public String getRefreshToken() {
            return refreshToken;
        }

        public void setRefreshToken(String refreshToken) {
            this.refreshToken = refreshToken;
        }
    }

    public static class EmailRequest {
        private String email;

        public String getEmail() {
            return email;
        }

        public void setEmail(String email) {
            this.email = email;
        }
    }

    public static class VerifyEmailRequest {
        private String email;
        private String otp;

        public String getEmail() {
            return email;
        }

        public void setEmail(String email) {
            this.email = email;
        }

        public String getOtp() {
            return otp;
        }

        public void setOtp(String otp) {
            this.otp = otp;
        }
    }

    public static class RecoveryRequest {
        private String email;

        public String getEmail() {
            return email;
        }

        public void setEmail(String email) {
            this.email = email;
        }
    }

    public static class RecoveryVerifyRequest {
        private String recoveryToken;

        public String getRecoveryToken() {
            return recoveryToken;
        }

        public void setRecoveryToken(String recoveryToken) {
            this.recoveryToken = recoveryToken;
        }
    }

    public static class DeliveryOtpRequest {
        private String orderId;
        private String phone;

        public String getOrderId() {
            return orderId;
        }

        public void setOrderId(String orderId) {
            this.orderId = orderId;
        }

        public String getPhone() {
            return phone;
        }

        public void setPhone(String phone) {
            this.phone = phone;
        }
    }

    public static class DeliveryVerifyRequest {
        private String orderId;
        private String phone;
        private String otp;

        public String getOrderId() {
            return orderId;
        }

        public void setOrderId(String orderId) {
            this.orderId = orderId;
        }

        public String getPhone() {
            return phone;
        }

        public void setPhone(String phone) {
            this.phone = phone;
        }

        public String getOtp() {
            return otp;
        }

        public void setOtp(String otp) {
            this.otp = otp;
        }
    }
}
