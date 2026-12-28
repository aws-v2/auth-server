package org.serwin.auth_server.service.org.database;

import java.util.Optional;

import org.serwin.auth_server.dto.org.staff.databases.DatabaseMetrics;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import lombok.extern.slf4j.Slf4j;

@Component
@Slf4j
public class RdsServiceDatabaseGateway implements DatabaseGateway {

    private final RestClient client;

    public RdsServiceDatabaseGateway(
            RestClient.Builder builder,
            @Value("${serwin.base-url.rds}") String baseUrl) {

        this.client = builder.baseUrl(baseUrl).build();
    }

    @Override
    public Optional<DatabaseMetrics> metrics(String externalId) {
        try {
            return Optional.ofNullable(
                    client.get()
                            .uri("/instances/{id}/metrics", externalId)
                            .retrieve()
                            .body(DatabaseMetrics.class)
            );
        } catch (RuntimeException ex) {
            log.warn("Could not fetch database metrics for {}: {}", externalId, ex.getMessage());
            return Optional.empty();
        }
    }
}