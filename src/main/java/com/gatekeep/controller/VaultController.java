package com.gatekeep.controller;

import com.gatekeep.dto.VaultInitRequest;
import com.gatekeep.model.User;
import com.gatekeep.repository.UserRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/vault")
public class VaultController {

    private final UserRepository userRepository;

    public VaultController(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /** Returns the stored verifier ciphertext, or null if the vault passphrase hasn't been set yet. */
    @GetMapping
    public ResponseEntity<?> getVerifier(Authentication authentication) {
        User user = currentUser(authentication);
        return ResponseEntity.ok(Map.of(
                "vaultInitialized", user.getVaultVerifier() != null,
                "verifier", user.getVaultVerifier() == null ? "" : user.getVaultVerifier()
        ));
    }

    /** Sets the vault passphrase verifier. Can only be done once per account. */
    @PostMapping("/init")
    public ResponseEntity<?> init(@Valid @RequestBody VaultInitRequest req, Authentication authentication) {
        User user = currentUser(authentication);
        if (user.getVaultVerifier() != null) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("error", "Vault passphrase is already set for this account"));
        }
        user.setVaultVerifier(req.getVerifier());
        userRepository.save(user);
        return ResponseEntity.ok().build();
    }

    private User currentUser(Authentication authentication) {
        return userRepository.findByUsername(authentication.getName()).orElseThrow();
    }
}
