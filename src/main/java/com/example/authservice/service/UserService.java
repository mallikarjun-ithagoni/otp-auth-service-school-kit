package com.example.authservice.service;

import com.example.authservice.entity.UserEntity;
import com.example.authservice.model.User;
import com.example.authservice.repository.UserRepository;
import com.example.authservice.util.PasswordUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Service
public class UserService {

    private static final String OTP_SIGNUP_KEY_PREFIX = "otp:signup:";
    private static final String OTP_RESET_KEY_PREFIX = "otp:reset:";
    private static final int OTP_EXPIRY_SECONDS = 300; // 5 minutes

    private final UserRepository userRepository;
    private final StringRedisTemplate redisTemplate;

    @Autowired
    public UserService(UserRepository userRepository, StringRedisTemplate redisTemplate) {
        this.userRepository = userRepository;
        this.redisTemplate = redisTemplate;
    }

    public boolean existsByPhone(String phone) {
        if (phone == null || phone.isBlank()) {
            return false;
        }
        return userRepository.existsByPhone(phone);
    }

    public boolean existsByEmail(String email) {
        if (email == null || email.isBlank()) {
            return false;
        }
        return userRepository.existsByEmailIgnoreCase(email);
    }

    public String getUserIdByPhone(String phone) {
        if (phone == null || phone.isBlank()) {
            return null;
        }
        return userRepository.findByPhone(phone)
                .map(UserEntity::getId)
                .orElse(null);
    }

    public String getUserIdByEmail(String email) {
        if (email == null || email.isBlank()) {
            return null;
        }
        return userRepository.findByEmailIgnoreCase(email)
                .map(UserEntity::getId)
                .orElse(null);
    }

    public User getUserById(String id) {
        if (id == null || id.isBlank()) {
            return null;
        }
        return userRepository.findById(id)
                .map(this::toModel)
                .orElse(null);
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

        UserEntity saved = userRepository.save(toEntity(user));
        return toModel(saved);
    }

    public User updateUser(User user) {
        if (user == null || user.getId() == null || user.getId().isBlank()) {
            return null;
        }

        Optional<UserEntity> existingOptional = userRepository.findById(user.getId());
        if (existingOptional.isEmpty()) {
            return null;
        }

        UserEntity existing = existingOptional.get();
        existing.setPhone(user.getPhone());
        existing.setFirstName(user.getFirstName());
        existing.setLastName(user.getLastName());
        existing.setName(buildFullName(user.getFirstName(), user.getLastName()));
        if (user.getPassword() != null && !user.getPassword().isBlank()) {
            existing.setPassword(user.getPassword());
        }
        existing.setEmail(user.getEmail());
        existing.setAddress(user.getAddress());
        existing.setEmailVerified(user.isEmailVerified());
        existing.setDeleteRequestedAt(user.getDeleteRequestedAt());
        existing.setRole(user.getRole());
        existing.setUpdatedAt(Instant.now());

        UserEntity saved = userRepository.save(existing);
        return toModel(saved);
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

    private UserEntity toEntity(User user) {
        if (user == null) {
            return null;
        }
        UserEntity entity = new UserEntity();
        entity.setId(user.getId());
        entity.setPhone(user.getPhone());
        entity.setFirstName(user.getFirstName());
        entity.setLastName(user.getLastName());
        entity.setName(buildFullName(user.getFirstName(), user.getLastName()));
        entity.setPassword(user.getPassword());
        entity.setAddress(user.getAddress());
        entity.setEmail(user.getEmail());
        entity.setEmailVerified(user.isEmailVerified());
        entity.setDeleteRequestedAt(user.getDeleteRequestedAt());
        entity.setRole(user.getRole());
        entity.setCreatedAt(user.getCreatedAt() == null ? Instant.now() : user.getCreatedAt());
        entity.setUpdatedAt(Instant.now());
        return entity;
    }

    private User toModel(UserEntity entity) {
        if (entity == null) {
            return null;
        }
        User user = new User();
        user.setId(entity.getId());
        user.setPhone(entity.getPhone());
        user.setFirstName(entity.getFirstName());
        user.setLastName(entity.getLastName());
        user.setName(entity.getName());
        user.setPassword(entity.getPassword());
        user.setAddress(entity.getAddress());
        user.setEmail(entity.getEmail());
        user.setEmailVerified(entity.isEmailVerified());
        user.setDeleteRequestedAt(entity.getDeleteRequestedAt());
        user.setRole(entity.getRole());
        user.setCreatedAt(entity.getCreatedAt());
        user.setUpdatedAt(entity.getUpdatedAt());
        return user;
    }

    private String buildFullName(String firstName, String lastName) {
        if (firstName == null) {
            return lastName;
        }
        if (lastName == null) {
            return firstName;
        }
        return firstName + " " + lastName;
    }
}
