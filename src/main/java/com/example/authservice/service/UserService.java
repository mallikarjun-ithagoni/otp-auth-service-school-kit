package com.example.authservice.service;

import com.example.authservice.model.User;
import com.example.authservice.util.PasswordUtil;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Service
public class UserService {

    private static final String USER_KEY_PREFIX = "user:";
    private static final String PHONE_KEY_PREFIX = "phone:";
    private static final String EMAIL_KEY_PREFIX = "email:";
    private static final String OTP_SIGNUP_KEY_PREFIX = "otp:signup:";
    private static final String OTP_RESET_KEY_PREFIX = "otp:reset:";
    private static final int OTP_EXPIRY_SECONDS = 300; // 5 minutes

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    @Autowired
    public UserService(StringRedisTemplate redisTemplate, ObjectMapper objectMapper) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
    }

    public boolean existsByPhone(String phone) {
        if (phone == null || phone.isBlank()) {
            return false;
        }
        return Boolean.TRUE.equals(redisTemplate.hasKey(PHONE_KEY_PREFIX + phone));
    }

    public boolean existsByEmail(String email) {
        if (email == null || email.isBlank()) {
            return false;
        }
        return Boolean.TRUE.equals(redisTemplate.hasKey(EMAIL_KEY_PREFIX + email.toLowerCase()));
    }

    public String getUserIdByPhone(String phone) {
        if (phone == null || phone.isBlank()) {
            return null;
        }
        return redisTemplate.opsForValue().get(PHONE_KEY_PREFIX + phone);
    }

    public String getUserIdByEmail(String email) {
        if (email == null || email.isBlank()) {
            return null;
        }
        return redisTemplate.opsForValue().get(EMAIL_KEY_PREFIX + email.toLowerCase());
    }

    public User getUserById(String id) {
        if (id == null || id.isBlank()) {
            return null;
        }
        String json = redisTemplate.opsForValue().get(USER_KEY_PREFIX + id);
        if (json == null) {
            return null;
        }
        try {
            return objectMapper.readValue(json, User.class);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to deserialize user data", e);
        }
    }

    public User createUser(String phone, String firstName, String lastName, String password, String email) {
        String hashedPassword = PasswordUtil.hashPassword(password);
        User user = new User(
                UUID.randomUUID().toString(),
                phone,
                firstName,
                lastName,
                hashedPassword,
                email,
                false,
                null,
                "USER",
                Instant.now(),
                Instant.now()
        );

        saveUser(user);
        return user;
    }

    public User updateUser(User user) {
        User existing = getUserById(user.getId());
        if (existing == null) {
            return null;
        }

        if (!existing.getPhone().equals(user.getPhone())) {
            redisTemplate.delete(PHONE_KEY_PREFIX + existing.getPhone());
        }

        if (existing.getEmail() != null && !existing.getEmail().isBlank() && !existing.getEmail().equalsIgnoreCase(user.getEmail())) {
            redisTemplate.delete(EMAIL_KEY_PREFIX + existing.getEmail().toLowerCase());
        }

        saveUser(user);
        return user;
    }

    public String generateSignupOtp(String phone) {
        String otp = String.valueOf(100000 + (int) (Math.random() * 900000));
        String key = OTP_SIGNUP_KEY_PREFIX + phone;
        redisTemplate.opsForValue().set(key, otp, Duration.ofSeconds(OTP_EXPIRY_SECONDS));
        return otp;
    }

    public boolean validateSignupOtp(String phone, String inputOtp) {
        String key = OTP_SIGNUP_KEY_PREFIX + phone;
        String storedOtp = redisTemplate.opsForValue().get(key);
        if (storedOtp != null && storedOtp.equals(inputOtp)) {
            redisTemplate.delete(key);
            return true;
        }
        return false;
    }

    public String generateResetOtp(String phone) {
        String otp = String.valueOf(100000 + (int) (Math.random() * 900000));
        String key = OTP_RESET_KEY_PREFIX + phone;
        redisTemplate.opsForValue().set(key, otp, Duration.ofSeconds(OTP_EXPIRY_SECONDS));
        return otp;
    }

    public boolean validateResetOtp(String phone, String inputOtp) {
        String key = OTP_RESET_KEY_PREFIX + phone;
        String storedOtp = redisTemplate.opsForValue().get(key);
        if (storedOtp != null && storedOtp.equals(inputOtp)) {
            redisTemplate.delete(key);
            return true;
        }
        return false;
    }

    private void saveUser(User user) {
        try {
            String json = objectMapper.writeValueAsString(user);
            redisTemplate.opsForValue().set(USER_KEY_PREFIX + user.getId(), json);
            redisTemplate.opsForValue().set(PHONE_KEY_PREFIX + user.getPhone(), user.getId());
            if (user.getEmail() != null && !user.getEmail().isBlank()) {
                redisTemplate.opsForValue().set(EMAIL_KEY_PREFIX + user.getEmail().toLowerCase(), user.getId());
            }
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to serialize user data", e);
        }
    }
}
