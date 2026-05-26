package com.example.authservice.repository;

import com.example.authservice.entity.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<UserEntity, String> {
    boolean existsByPhone(String phone);
    boolean existsByEmailIgnoreCase(String email);
    Optional<UserEntity> findByPhone(String phone);
    Optional<UserEntity> findByEmailIgnoreCase(String email);
}
