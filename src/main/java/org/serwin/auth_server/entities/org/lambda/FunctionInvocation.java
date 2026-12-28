package org.serwin.auth_server.entities.org.lambda;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "lambda_function_invocations")
@Getter
@Setter
@NoArgsConstructor
public class FunctionInvocation {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID functionId;

    @Column(nullable = false)
    private UUID organizationId;

    @Column(nullable = false)
    private Instant invokedAt;
}