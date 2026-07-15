package com.gatekeep.model;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "users", uniqueConstraints = @UniqueConstraint(columnNames = "username"))
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 64)
    private String username;

    @Column(nullable = false)
    private String passwordHash;

    /**
     * AES ciphertext of a known constant, encrypted client-side with the user's vault
     * passphrase. The server never sees the passphrase or plaintext TOTP secrets - this
     * field only lets the browser confirm the passphrase it was given is correct before
     * it tries to decrypt real entries.
     */
    @Column(length = 512)
    private String vaultVerifier;

    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public String getVaultVerifier() {
        return vaultVerifier;
    }

    public void setVaultVerifier(String vaultVerifier) {
        this.vaultVerifier = vaultVerifier;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
