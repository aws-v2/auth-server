package org.serwin.auth_server.repository.org.databases;

import java.util.UUID;

import org.serwin.auth_server.entities.org.database.DatabaseInstance;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DatabaseInstanceRepository extends JpaRepository<DatabaseInstance, UUID> {}
