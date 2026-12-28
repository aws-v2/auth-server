package org.serwin.auth_server.entities.org.compute;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import org.hibernate.annotations.UpdateTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "compute_instances")
@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class ComputeInstance {
    @Id
    @Column(name = "resource_id")
    private UUID resourceId;

    @Column(nullable = false) private int vcpu;

    @Column(name = "memory_gb", nullable = false, precision = 7, scale = 1)
    private BigDecimal memoryGb;

    @Column(name = "disk_gb", nullable = false) private int diskGb;

    @Column(name = "gpu_count", nullable = false) private int gpuCount;

    @Column(name = "gpu_model", length = 60) private String gpuModel;

    @Column(name = "image_name", nullable = false, length = 80) private String imageName;

    @Column(name = "private_ip", length = 45) private String privateIp;

    @Column(name = "public_ip", length = 45) private String publicIp;

    @Column(nullable = false, length = 40) private String region;

    @Column(name = "launched_at") private Instant launchedAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}