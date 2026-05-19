package com.example.authservice.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class TokenService {

    private static final int ACCESS_TOKEN_EXPIRY_SECONDS = 900;
    private static final int REFRESH_TOKEN_EXPIRY_SECONDS = 604800;
    private static final int SESSION_EXPIRY_SECONDS = 604800;
    private static final int RECOVERY_TOKEN_EXPIRY_SECONDS = 86400;
    private static final int ACTIVITY_LOG_MAX = 1000;

    @Autowired
    private StringRedisTemplate redisTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    public String createLoginRequestSession(String phone) {
        String sessionId = UUID.randomUUID().toString();
        redisTemplate.opsForValue().set("login-session:" + sessionId, phone, Duration.ofSeconds(SESSION_EXPIRY_SECONDS));
        return sessionId;
    }

    public String createSession(String token, String phone) {
        String sessionId = UUID.randomUUID().toString();
        Map<String, Object> sessionInfo = new HashMap<>();
        sessionInfo.put("sessionId", sessionId);
        sessionInfo.put("phone", phone);
        sessionInfo.put("createdAt", Instant.now().toString());
        try {
            redisTemplate.opsForValue().set("session:" + sessionId, objectMapper.writeValueAsString(sessionInfo), Duration.ofSeconds(SESSION_EXPIRY_SECONDS));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to serialize session data", e);
        }
        redisTemplate.opsForList().rightPush("sessions:" + phone, sessionId);
        redisTemplate.expire("sessions:" + phone, Duration.ofSeconds(SESSION_EXPIRY_SECONDS));
        redisTemplate.opsForSet().add("session-tokens:" + phone, token);
        redisTemplate.expire("session-tokens:" + phone, Duration.ofSeconds(SESSION_EXPIRY_SECONDS));
        redisTemplate.opsForValue().set("session-token:" + token, sessionId, Duration.ofSeconds(SESSION_EXPIRY_SECONDS));
        return sessionId;
    }

    public void invalidateSessionByToken(String token) {
        String sessionId = redisTemplate.opsForValue().get("session-token:" + token);
        if (sessionId != null) {
            String phone = getPhoneForSession(sessionId);
            redisTemplate.delete("session:" + sessionId);
            redisTemplate.delete("session-token:" + token);
            if (phone != null) {
                redisTemplate.opsForList().remove("sessions:" + phone, 0, sessionId);
                redisTemplate.opsForSet().remove("session-tokens:" + phone, token);
            }
        }
    }

    private String getPhoneForSession(String sessionId) {
        String json = redisTemplate.opsForValue().get("session:" + sessionId);
        if (json == null) {
            return null;
        }
        try {
            Map<?, ?> sessionInfo = objectMapper.readValue(json, Map.class);
            Object phone = sessionInfo.get("phone");
            return phone != null ? phone.toString() : null;
        } catch (JsonProcessingException e) {
            return null;
        }
    }

    public void invalidateAllSessions(String phone) {
        List<String> sessionIds = redisTemplate.opsForList().range("sessions:" + phone, 0, -1);
        if (sessionIds != null) {
            for (String sessionId : sessionIds) {
                redisTemplate.delete("session:" + sessionId);
            }
        }
        Set<String> tokens = redisTemplate.opsForSet().members("session-tokens:" + phone);
        if (tokens != null) {
            Duration blacklistTtl = Duration.ofSeconds(ACCESS_TOKEN_EXPIRY_SECONDS);
            for (String token : tokens) {
                blacklistToken(token, blacklistTtl);
            }
        }
        Set<String> refreshTokens = redisTemplate.opsForSet().members("refresh-tokens:" + phone);
        if (refreshTokens != null) {
            for (String refreshToken : refreshTokens) {
                redisTemplate.delete("refresh:" + refreshToken);
            }
        }
        redisTemplate.delete("sessions:" + phone);
        redisTemplate.delete("session-tokens:" + phone);
        redisTemplate.delete("refresh-tokens:" + phone);
    }

    public boolean isTokenBlacklisted(String token) {
        return Boolean.TRUE.equals(redisTemplate.hasKey("blacklist:" + token));
    }

    public void blacklistToken(String token) {
        blacklistToken(token, Duration.ofSeconds(ACCESS_TOKEN_EXPIRY_SECONDS));
    }

    public void blacklistToken(String token, Duration ttl) {
        redisTemplate.opsForValue().set("blacklist:" + token, "true", ttl);
    }

    public String createRefreshToken(String phone) {
        String refreshToken = UUID.randomUUID().toString();
        redisTemplate.opsForValue().set("refresh:" + refreshToken, phone, Duration.ofSeconds(REFRESH_TOKEN_EXPIRY_SECONDS));
        redisTemplate.opsForSet().add("refresh-tokens:" + phone, refreshToken);
        redisTemplate.expire("refresh-tokens:" + phone, Duration.ofSeconds(REFRESH_TOKEN_EXPIRY_SECONDS));
        return refreshToken;
    }

    public String getPhoneForRefreshToken(String refreshToken) {
        return redisTemplate.opsForValue().get("refresh:" + refreshToken);
    }

    public void invalidateRefreshToken(String refreshToken) {
        String phone = getPhoneForRefreshToken(refreshToken);
        redisTemplate.delete("refresh:" + refreshToken);
        if (phone != null) {
            redisTemplate.opsForSet().remove("refresh-tokens:" + phone, refreshToken);
        }
    }

    private void invalidateRefreshTokenByToken(String token) {
        String phone = getPhoneForToken(token);
        if (phone != null) {
            Set<String> refreshTokens = redisTemplate.opsForSet().members("refresh-tokens:" + phone);
            if (refreshTokens != null) {
                for (String refreshToken : refreshTokens) {
                    if (refreshToken.equals(token)) {
                        invalidateRefreshToken(refreshToken);
                        break;
                    }
                }
            }
        }
    }

    private String getPhoneForToken(String token) {
        return redisTemplate.opsForValue().get("refresh:" + token);
    }

    public String createRecoveryToken(String phone) {
        String recoveryToken = UUID.randomUUID().toString();
        redisTemplate.opsForValue().set("recovery:" + recoveryToken, phone, Duration.ofSeconds(RECOVERY_TOKEN_EXPIRY_SECONDS));
        return recoveryToken;
    }

    public String getPhoneForRecoveryToken(String recoveryToken) {
        return redisTemplate.opsForValue().get("recovery:" + recoveryToken);
    }

    public void logActivity(String phone, String eventType, String status, String ipAddress, String userAgent) {
        Map<String, Object> activity = new HashMap<>();
        activity.put("eventId", UUID.randomUUID().toString());
        activity.put("eventType", eventType);
        activity.put("status", status);
        activity.put("ipAddress", ipAddress);
        activity.put("userAgent", userAgent);
        activity.put("timestamp", Instant.now().toString());
        try {
            String json = objectMapper.writeValueAsString(activity);
            redisTemplate.opsForList().leftPush("activity:" + phone, json);
            redisTemplate.opsForList().trim("activity:" + phone, 0, ACTIVITY_LOG_MAX - 1);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to serialize activity data", e);
        }
    }

    public List<Map<String, Object>> getActivityLog(String phone, int limit, int offset) {
        List<Map<String, Object>> result = new ArrayList<>();
        List<String> values = redisTemplate.opsForList().range("activity:" + phone, offset, offset + limit - 1);
        if (values == null) {
            return result;
        }
        for (String value : values) {
            try {
                Map<String, Object> entry = objectMapper.readValue(value, Map.class);
                result.add(entry);
            } catch (JsonProcessingException e) {
                // ignore malformed entries
            }
        }
        return result;
    }

    public List<Map<String, Object>> getActiveSessions(String phone) {
        List<Map<String, Object>> sessions = new ArrayList<>();
        List<String> sessionIds = redisTemplate.opsForList().range("sessions:" + phone, 0, -1);
        if (sessionIds == null) {
            return sessions;
        }
        for (String sessionId : sessionIds) {
            String json = redisTemplate.opsForValue().get("session:" + sessionId);
            if (json != null) {
                try {
                    Map<String, Object> sessionInfo = objectMapper.readValue(json, Map.class);
                    sessions.add(sessionInfo);
                } catch (JsonProcessingException e) {
                    // ignore parse errors
                }
            }
        }
        return sessions;
    }
}
