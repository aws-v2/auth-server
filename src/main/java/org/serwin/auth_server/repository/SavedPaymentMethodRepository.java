package org.serwin.auth_server.repository;


import org.serwin.auth_server.entities.SavedPaymentMethod;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SavedPaymentMethodRepository extends JpaRepository<SavedPaymentMethod, Long> {

    List<SavedPaymentMethod> findByUserIdOrderByCreatedAtDesc(UUID userId);

    Optional<SavedPaymentMethod> findByStripePmId(String stripePmId);

    @Modifying
    @Query("update SavedPaymentMethod p set p.defaultMethod = false where p.user.id = :userId")
    void clearDefaults(@Param("userId") UUID userId);
}
