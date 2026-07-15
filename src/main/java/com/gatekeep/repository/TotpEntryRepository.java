package com.gatekeep.repository;

import com.gatekeep.model.TotpEntry;
import com.gatekeep.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TotpEntryRepository extends JpaRepository<TotpEntry, Long> {
    List<TotpEntry> findByUserOrderByCreatedAtDesc(User user);
    Optional<TotpEntry> findByIdAndUser(Long id, User user);
}
