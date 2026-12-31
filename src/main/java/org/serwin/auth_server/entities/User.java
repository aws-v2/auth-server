package org.serwin.auth_server.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

import java.time.Instant;
import java.util.UUID;

import org.serwin.auth_server.enums.Role;
import org.serwin.auth_server.enums.BillingCycle;

@Entity
@Table(
        name = "users",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_users_personal_account_id",
                columnNames = "personal_account_id"
        )
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User {

    @Id
    // @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

@Column(unique = true, nullable = false)
@NotBlank
@Email(message = "Invalid email format")
private String email;

    @Column(nullable = false)
    private String password;

    @Column(name = "mfa_enabled")
    private boolean mfaEnabled = false;

    @Column(name = "mfa_secret")
    private String mfaSecret;

    @Column(name = "email_verified")
    private boolean emailVerified = false;

    @Column(name = "email_verified_at")
    private Instant emailVerifiedAt;

    @Column(name = "personal_account_id")
    private UUID personalAccountId;

    @Enumerated(EnumType.STRING)
    @Column(name = "role")
    private Role role = Role.USER;

    @Column(name = "verification_token")
    private String verificationToken;

    @Column(name = "enabled")
    private boolean enabled = true;

    @Column(name = "created_at")
    private java.time.LocalDateTime createdAt;
@Column(name = "full_name")
private String fullName;

@Column(name = "username")
private String userName;
    @PrePersist
    protected void onCreate() {
        createdAt = java.time.LocalDateTime.now();
        if (billingCycle == null) {
            billingCycle = BillingCycle.WEEKLY;
        }
        if (nextBillingAt == null) {
            nextBillingAt = billingCycle.nextAfter(createdAt);
        }
    }


    @Column(name = "stripe_customer_id", unique = true, length = 64)
private String stripeCustomerId;

@Column(name = "billing_verified", nullable = false)
private boolean billingVerified = false;

    @Enumerated(EnumType.STRING)
    @Column(name = "billing_cycle", nullable = false, length = 16)
    private BillingCycle billingCycle = BillingCycle.WEEKLY;

    @Column(name = "next_billing_at", nullable = false)
    private java.time.LocalDateTime nextBillingAt;

    @Column(name = "last_invoice_requested_at")
    private Instant lastInvoiceRequestedAt;
}
