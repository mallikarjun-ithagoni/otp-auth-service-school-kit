package com.example.authservice.service;

import com.example.authservice.model.User;
import com.example.authservice.util.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private TokenService tokenService;

    @Autowired
    private UserService userService;

    public User authenticate(String authorizationHeader) {
        if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) {
            return null;
        }
        String token = authorizationHeader.substring(7);
        if (!jwtUtil.validateToken(token)) {
            return null;
        }
        if (tokenService.isTokenBlacklisted(token)) {
            return null;
        }
        String phone = jwtUtil.getPhoneFromToken(token);
        if (phone == null) {
            return null;
        }
        return userService.findByPhone(phone);
    }

    public String extractToken(String authorizationHeader) {
        if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) {
            return null;
        }
        return authorizationHeader.substring(7);
    }
}
