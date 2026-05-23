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
    private static final String EMAIL_KEY_PREFIX = "email:";
    private static final String OTP_KEY_PREFIX = "otp:signup:";
    private static final int OTP_EXPIRY_SECONDS = 300; // 5 minutes

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    @Autowired
    public UserService(StringRedisTemplate redisTemplate, ObjectMapper objectMapper) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
    }

    public boolean existsByPhone(String phone) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(USER_KEY_PREFIX + phone));
    }

    public boolean existsByEmail(String email) {
        if (email == null || email.isBlank()) {
            return false;
        }
        return Boolean.TRUE.equals(redisTemplate.hasKey(EMAIL_KEY_PREFIX + email.toLowerCase()));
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

    public String generateSignupOtp(String phone) {
        String otp = String.valueOf(100000 + (int) (Math.random() * 900000));
        String key = OTP_KEY_PREFIX + phone;
        redisTemplate.opsForValue().set(key, otp, Duration.ofSeconds(OTP_EXPIRY_SECONDS));
        return otp;
    }

    public boolean validateSignupOtp(String phone, String inputOtp) {
        String key = OTP_KEY_PREFIX + phone;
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
            redisTemplate.opsForValue().set(USER_KEY_PREFIX + user.getPhone(), json);
            if (user.getEmail() != null && !user.getEmail().isBlank()) {
                redisTemplate.opsForValue().set(EMAIL_KEY_PREFIX + user.getEmail().toLowerCase(), user.getPhone());
            }
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to serialize user data", e);
        }
    }
}
