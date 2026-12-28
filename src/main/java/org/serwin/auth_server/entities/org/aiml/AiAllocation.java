package org.serwin.auth_server.entities.org.aiml;
import jakarta.persistence.*;

@Entity
@Table(name = "ai_allocations")
public class AiAllocation {
    @Id private String id;
    private String organizationId;
    private String userId;
    private int vcpuLimit;
    private int memoryGbLimit;
    private int gpuLimit;

    protected AiAllocation() {}

    public int getVcpuLimit() { return vcpuLimit; }
    public int getMemoryGbLimit() { return memoryGbLimit; }
    public int getGpuLimit() { return gpuLimit; }
}
