package org.serwin.auth_server.service.org.database;

import java.util.Optional;

import org.serwin.auth_server.dto.org.staff.databases.DatabaseMetrics;



public interface DatabaseGateway {
    Optional<DatabaseMetrics> metrics(String externalId);
}