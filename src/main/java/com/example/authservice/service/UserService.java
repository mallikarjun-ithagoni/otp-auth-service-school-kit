package com.example.authservice.service;

import com.example.authservice.model.User;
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
