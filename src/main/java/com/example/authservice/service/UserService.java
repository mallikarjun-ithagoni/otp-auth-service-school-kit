package com.example.authservice.service;

import com.example.authservice.model.User;
import com.example.authservice.util.PasswordUtil;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.UUID;

@Service
public class UserService {

    private static final String USER_KEY_PREFIX = "user:";
    private static final String EMAIL_KEY_PREFIX = "email:";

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

    public User createUser(String phone, String name, String address, String email) {
        User user = new User(
                UUID.randomUUID().toString(),
                phone,
                name,
                address,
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

    public User findByPhone(String phone) {
        String json = redisTemplate.opsForValue().get(USER_KEY_PREFIX + phone);
        if (json == null) {
            return null;
        }
        try {
            return objectMapper.readValue(json, User.class);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to parse user data", e);
        }
    }

    public User findByEmail(String email) {
        if (email == null || email.isBlank()) {
            return null;
        }
        String phone = redisTemplate.opsForValue().get(EMAIL_KEY_PREFIX + email.toLowerCase());
        if (phone == null) {
            return null;
        }
        return findByPhone(phone);
    }

    public User updateUser(User user) {
        User existing = findByPhone(user.getPhone());
        if (existing != null && existing.getEmail() != null && !existing.getEmail().equalsIgnoreCase(user.getEmail())) {
            redisTemplate.delete(EMAIL_KEY_PREFIX + existing.getEmail().toLowerCase());
        }
        saveUser(user);
        return user;
    }

    public User changePhone(User user, String newPhone) {
        if (existsByPhone(newPhone)) {
            throw new IllegalStateException("Phone already registered");
        }
        String oldPhone = user.getPhone();
        user.setPhone(newPhone);
        user.setUpdatedAt(Instant.now());
        if (user.getEmail() != null) {
            redisTemplate.opsForValue().set(EMAIL_KEY_PREFIX + user.getEmail().toLowerCase(), newPhone);
        }
        deleteUser(oldPhone);
        saveUser(user);
        return user;
    }

    public void deleteUser(String phone) {
        User existing = findByPhone(phone);
        if (existing != null && existing.getEmail() != null) {
            redisTemplate.delete(EMAIL_KEY_PREFIX + existing.getEmail().toLowerCase());
        }
        redisTemplate.delete(USER_KEY_PREFIX + phone);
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

    public String validatePassword(String password) {
        if (password == null || password.length() < 8) {
            return "Password must be at least 8 characters long";
        }
        if (!password.matches(".*[A-Z].*")) {
            return "Password must contain at least one uppercase letter";
        }
        if (!password.matches(".*[0-9].*")) {
            return "Password must contain at least one number";
        }
        if (!password.matches(".*[!@#$%^&*()_+\\-=\\[\\]{};':\"\\\\|,.<>\\/?].*")) {
            return "Password must contain at least one special character";
        }
        return "valid";
    }

    public User createUserWithPassword(String phone, String firstName, String lastName, String password, String email) {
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
}
