package com.example.authservice.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.Duration;

@Service
public class OtpService {

    @Autowired
    private StringRedisTemplate redisTemplate;

    private static final int LOGIN_EXPIRY_SECONDS = 300;
    private static final int DELIVERY_EXPIRY_SECONDS = 180;
    private static final int OTP_EXPIRY_SECONDS = 300;

    public String generateLoginOtp(String phone) {
        String otp = generateOtpValue();
        String key = getLoginKey(phone);
        redisTemplate.opsForValue().set(key, otp, Duration.ofSeconds(LOGIN_EXPIRY_SECONDS));
        return otp;
    }

    public String generateDeliveryOtp(String orderId, String phone) {
        String otp = generateOtpValue();
        String key = getDeliveryKey(orderId, phone);
        redisTemplate.opsForValue().set(key, otp, Duration.ofSeconds(DELIVERY_EXPIRY_SECONDS));
        return otp;
    }

    public String generateEmailVerificationOtp(String phone) {
        String otp = generateOtpValue();
        String key = getEmailVerificationKey(phone);
        redisTemplate.opsForValue().set(key, otp, Duration.ofSeconds(OTP_EXPIRY_SECONDS));
        return otp;
    }

    public String generatePhoneChangeOtp(String currentPhone, String newPhone) {
        String otp = generateOtpValue();
        String key = getPhoneChangeKey(currentPhone, newPhone);
        redisTemplate.opsForValue().set(key, otp, Duration.ofSeconds(OTP_EXPIRY_SECONDS));
        return otp;
    }

    public String generateDeleteOtp(String phone) {
        String otp = generateOtpValue();
        String key = getDeleteKey(phone);
        redisTemplate.opsForValue().set(key, otp, Duration.ofSeconds(OTP_EXPIRY_SECONDS));
        return otp;
    }

    public String generateSignupOtp(String phone) {
        String otp = generateOtpValue();
        String key = getSignupKey(phone);
        redisTemplate.opsForValue().set(key, otp, Duration.ofSeconds(OTP_EXPIRY_SECONDS));
        return otp;
    }

    public boolean validateLoginOtp(String phone, String inputOtp) {
        return validateOtp(getLoginKey(phone), inputOtp);
    }

    public boolean validateDeliveryOtp(String orderId, String phone, String inputOtp) {
        return validateOtp(getDeliveryKey(orderId, phone), inputOtp);
    }

    public boolean validateEmailVerificationOtp(String phone, String inputOtp) {
        return validateOtp(getEmailVerificationKey(phone), inputOtp);
    }

    public boolean validatePhoneChangeOtp(String currentPhone, String newPhone, String inputOtp) {
        return validateOtp(getPhoneChangeKey(currentPhone, newPhone), inputOtp);
    }

    public boolean validateDeleteOtp(String phone, String inputOtp) {
        return validateOtp(getDeleteKey(phone), inputOtp);
    }

    public boolean validateSignupOtp(String phone, String inputOtp) {
        return validateOtp(getSignupKey(phone), inputOtp);
    }

    private boolean validateOtp(String key, String inputOtp) {
        String storedOtp = redisTemplate.opsForValue().get(key);
        if (storedOtp != null && storedOtp.equals(inputOtp)) {
            redisTemplate.delete(key);
            return true;
        }
        return false;
    }

    private String getLoginKey(String phone) {
        return "otp:login:" + phone;
    }

    private String getDeliveryKey(String orderId, String phone) {
        return "otp:delivery:" + orderId + ":" + phone;
    }

    private String getEmailVerificationKey(String phone) {
        return "otp:email-verification:" + phone;
    }

    private String getPhoneChangeKey(String currentPhone, String newPhone) {
        return "otp:change-phone:" + currentPhone + ":" + newPhone;
    }

    private String getDeleteKey(String phone) {
        return "otp:delete:" + phone;
    }

    private String getSignupKey(String phone) {
        return "otp:signup:" + phone;
    }

    private String generateOtpValue() {
        return String.valueOf(100000 + new SecureRandom().nextInt(900000));
    }
}
