package org.serwin.auth_server.repository.org.compute;

import java.util.UUID;

import org.serwin.auth_server.entities.org.compute.ComputeInstance;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ComputeInstanceRepository extends JpaRepository<ComputeInstance, UUID> {}