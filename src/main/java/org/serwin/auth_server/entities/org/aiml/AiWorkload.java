package org.serwin.auth_server.entities.org.aiml;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "ai_workloads")
public class AiWorkload {
    @Id private String id;
    private String organizationId;
    private String createdBy;
    private String assignedTo;
    private String name;
    @Enumerated(EnumType.STRING) private WorkloadType type;
    private String model;
    private String framework;
    private int vcpu;
    private int memoryGb;
    private int gpu;
    @Enumerated(EnumType.STRING) private WorkloadStatus status;
    private String endpointUrl;
    private Instant updatedAt;

    protected AiWorkload() {}

    public String getId() { return id; }
    public String getName() { return name; }
    public WorkloadType getType() { return type; }
    public String getModel() { return model; }
    public String getFramework() { return framework; }
    public int getVcpu() { return vcpu; }
    public int getMemoryGb() { return memoryGb; }
    public int getGpu() { return gpu; }
    public WorkloadStatus getStatus() { return status; }
    public String getEndpointUrl() { return endpointUrl; }
    public Instant getUpdatedAt() { return updatedAt; }
}
