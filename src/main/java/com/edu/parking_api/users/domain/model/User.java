package com.edu.parking_api.users.domain.model;

import com.edu.parking_api.users.domain.normalizer.EmailNormalizer;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public class User {

    private UUID id;
    private String documentType;
    private String documentNumber;
    private String firstName;
    private String lastName;
    private String email;
    private String passwordHash;
    private String phone;
    private boolean active;
    private boolean platformOwner;
    private int tokenVersion;
    private Instant createdAt;
    private Instant updatedAt;

    private User() {}

    public static User registerNew(
            String documentType,
            String documentNumber,
            String firstName,
            String lastName,
            String email,
            String phone,
            String passwordHash) {
        Objects.requireNonNull(documentType, "documentType es obligatorio");
        Objects.requireNonNull(firstName, "firstName es obligatorio");
        Objects.requireNonNull(lastName, "lastName es obligatorio");
        Objects.requireNonNull(email, "email es obligatorio");
        Objects.requireNonNull(passwordHash, "passwordHash es obligatorio");

        User user = new User();
        user.documentType = documentType.trim();
        user.documentNumber = documentNumber != null ? documentNumber.trim() : null;
        user.firstName = firstName.trim();
        user.lastName = lastName.trim();
        user.email = EmailNormalizer.normalize(email);
        user.phone = phone != null ? phone.trim() : null;
        user.passwordHash = passwordHash;
        user.active = true;
        user.platformOwner = false;
        return user;
    }

    public static User reconstitute(
            UUID id,
            String documentType,
            String documentNumber,
            String firstName,
            String lastName,
            String email,
            String passwordHash,
            String phone,
            boolean active,
            boolean platformOwner,
            int tokenVersion,
            Instant createdAt,
            Instant updatedAt) {
        User user = new User();
        user.id = id;
        user.documentType = documentType;
        user.documentNumber = documentNumber;
        user.firstName = firstName;
        user.lastName = lastName;
        user.email = email;
        user.passwordHash = passwordHash;
        user.phone = phone;
        user.active = active;
        user.platformOwner = platformOwner;
        user.tokenVersion = tokenVersion;
        user.createdAt = createdAt;
        user.updatedAt = updatedAt;
        return user;
    }

    public void changePassword(String newPasswordHash) {
        Objects.requireNonNull(newPasswordHash, "passwordHash es obligatorio");
        this.passwordHash = newPasswordHash;
    }

    public void invalidateSessions() {
        this.tokenVersion++;
    }

    public UUID getId() {
        return id;
    }

    public int getTokenVersion() {
        return tokenVersion;
    }

    public String getDocumentType() {
        return documentType;
    }

    public String getDocumentNumber() {
        return documentNumber;
    }

    public String getFirstName() {
        return firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public String getPhone() {
        return phone;
    }

    public boolean isActive() {
        return active;
    }

    public boolean isPlatformOwner() {
        return platformOwner;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
