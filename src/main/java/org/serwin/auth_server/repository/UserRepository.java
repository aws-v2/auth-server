package org.serwin.auth_server.repository;

import org.serwin.auth_server.entities.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;
    import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
@Repository
public interface UserRepository extends JpaRepository<User, UUID> {
    Optional<User> findByEmail(String email);
    Optional<User> findById(UUID id);
    boolean existsByEmail(String email);


Optional<User> findByStripeCustomerId(String stripeCustomerId);

// Row lock: stops a double-click from creating two Stripe customers
@Lock(LockModeType.PESSIMISTIC_WRITE)
@Query("select u from User u where u.email = :email")
Optional<User> findByEmailForUpdate(@Param("email") String email);
}
