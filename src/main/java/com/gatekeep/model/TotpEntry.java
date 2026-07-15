package com.gatekeep.model;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "totp_entries")
public class TotpEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    /** Display name, e.g. "GitHub" or "work@example.com". Stored in plaintext. */
    @Column(nullable = false, length = 128)
    private String label;

    /** AES ciphertext (CryptoJS) of the base32 TOTP secret, produced in the browser. */
    @Column(nullable = false, length = 1024)
    private String encryptedSecret;

    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label;
    }

    public String getEncryptedSecret() {
        return encryptedSecret;
    }

    public void setEncryptedSecret(String encryptedSecret) {
        this.encryptedSecret = encryptedSecret;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
