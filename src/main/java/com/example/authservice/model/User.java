package com.example.authservice.model;

import java.time.Instant;

public class User {
    private String id;
    private String phone;
    private String name;
    private String firstName;
    private String lastName;
    private String password;
    private String address;
    private String email;
    private boolean emailVerified;
    private Instant deleteRequestedAt;
    private String role;
    private Instant createdAt;
    private Instant updatedAt;

    // table column values
    // UserId (uuid), 
    // Phone Num (10 digits), 
    // First Name() , 
    // Last Name, 
    // Email Address, 
    // Password, 
    // created_date_time,  
    // is_alive, 
    // updated_time,

    public User() {
    }

    public User(String id, String phone, String name, String address, String email, boolean emailVerified, Instant deleteRequestedAt, String role, Instant createdAt, Instant updatedAt) {
        this.id = id;
        this.phone = phone;
        this.name = name;
        this.address = address;
        this.email = email;
        this.emailVerified = emailVerified;
        this.deleteRequestedAt = deleteRequestedAt;
        this.role = role;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public User(String id, String phone, String firstName, String lastName, String password, String email, boolean emailVerified, Instant deleteRequestedAt, String role, Instant createdAt, Instant updatedAt) {
        this.id = id;
        this.phone = phone;
        this.firstName = firstName;
        this.lastName = lastName;
        this.password = password;
        this.email = email;
        this.emailVerified = emailVerified;
        this.deleteRequestedAt = deleteRequestedAt;
        this.role = role;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.name = firstName + " " + lastName; // For backward compatibility
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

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

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
        if (firstName != null && lastName != null) {
            this.name = firstName + " " + lastName;
        }
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
        if (firstName != null && lastName != null) {
            this.name = firstName + " " + lastName;
        }
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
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

    public boolean isEmailVerified() {
        return emailVerified;
    }

    public void setEmailVerified(boolean emailVerified) {
        this.emailVerified = emailVerified;
    }

    public Instant getDeleteRequestedAt() {
        return deleteRequestedAt;
    }

    public void setDeleteRequestedAt(Instant deleteRequestedAt) {
        this.deleteRequestedAt = deleteRequestedAt;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}
