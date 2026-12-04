package org.serwin.auth_server.entities;


import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "payment_methods", indexes = @Index(name = "idx_pm_user", columnList = "user_id"))
@Getter
@Setter
public class SavedPaymentMethod {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "stripe_pm_id", nullable = false, unique = true, length = 64)
    private String stripePmId;

    @Column(nullable = false, length = 20)
    private String brand;

    @Column(nullable = false, length = 4)
    private String last4;

    @Column(name = "exp_month", nullable = false)
    private int expMonth;

    @Column(name = "exp_year", nullable = false)
    private int expYear;

    @Column(name = "is_default", nullable = false)
    private boolean defaultMethod = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();
}






// CREATE TABLE payment_methods (
//     id            UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
//     user_id       UUID         NOT NULL,
//     stripe_pm_id  VARCHAR(64)  NOT NULL,
//     brand         VARCHAR(20)  NOT NULL,
//     last4         VARCHAR(4)   NOT NULL,
//     exp_month     INTEGER      NOT NULL,
//     exp_year      INTEGER      NOT NULL,
//     is_default    BOOLEAN      NOT NULL DEFAULT TRUE,
//     created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),

//     CONSTRAINT uq_pm_stripe_pm_id UNIQUE (stripe_pm_id),
//     CONSTRAINT fk_pm_user FOREIGN KEY (user_id) REFERENCES users (id)
// );

// CREATE INDEX idx_pm_user ON payment_methods (user_id);