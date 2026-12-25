package com.twiggy.repository;

import com.twiggy.entity.Confirmation;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ConfirmationRepository extends JpaRepository<Confirmation, String> {

    Optional<Confirmation> findByIdAndUserId(String id, UUID userId);

    /** Only the newest preview can be used. */
    @Modifying
    @Query("update Confirmation c set c.usedAt = :now where c.user.id = :userId and c.usedAt is null")
    void cancelUnused(@Param("userId") UUID userId, @Param("now") Instant now);
}
