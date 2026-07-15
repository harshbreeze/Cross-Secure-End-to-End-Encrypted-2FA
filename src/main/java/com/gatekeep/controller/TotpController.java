package com.gatekeep.controller;

import com.gatekeep.dto.TotpEntryRequest;
import com.gatekeep.model.TotpEntry;
import com.gatekeep.model.User;
import com.gatekeep.repository.TotpEntryRepository;
import com.gatekeep.repository.UserRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/totp")
public class TotpController {

    private final TotpEntryRepository totpEntryRepository;
    private final UserRepository userRepository;

    public TotpController(TotpEntryRepository totpEntryRepository, UserRepository userRepository) {
        this.totpEntryRepository = totpEntryRepository;
        this.userRepository = userRepository;
    }

    @GetMapping
    public ResponseEntity<?> list(Authentication authentication) {
        User user = currentUser(authentication);
        List<Map<String, Object>> entries = totpEntryRepository.findByUserOrderByCreatedAtDesc(user).stream()
                .map(e -> Map.<String, Object>of(
                        "id", e.getId(),
                        "label", e.getLabel(),
                        "encryptedSecret", e.getEncryptedSecret(),
                        "createdAt", e.getCreatedAt().toString()
                ))
                .collect(Collectors.toList());
        return ResponseEntity.ok(entries);
    }

    @PostMapping
    public ResponseEntity<?> create(@Valid @RequestBody TotpEntryRequest req, Authentication authentication) {
        User user = currentUser(authentication);
        TotpEntry entry = new TotpEntry();
        entry.setUser(user);
        entry.setLabel(req.getLabel());
        entry.setEncryptedSecret(req.getEncryptedSecret());
        totpEntryRepository.save(entry);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "id", entry.getId(),
                "label", entry.getLabel(),
                "encryptedSecret", entry.getEncryptedSecret(),
                "createdAt", entry.getCreatedAt().toString()
        ));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(@PathVariable Long id, Authentication authentication) {
        User user = currentUser(authentication);
        TotpEntry entry = totpEntryRepository.findByIdAndUser(id, user)
                .orElse(null);
        if (entry == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
        totpEntryRepository.delete(entry);
        return ResponseEntity.noContent().build();
    }

    private User currentUser(Authentication authentication) {
        return userRepository.findByUsername(authentication.getName()).orElseThrow();
    }
}
