package org.serwin.auth_server.service.org.aiml;

 
import java.util.List;
import java.util.function.ToIntFunction;

import org.serwin.auth_server.dto.org.staff.aiml.AiAllocationDto;
import org.serwin.auth_server.dto.org.staff.aiml.AiWorkloadDto;
import org.serwin.auth_server.entities.org.aiml.AiWorkload;
import org.serwin.auth_server.entities.org.aiml.WorkloadStatus;
import org.serwin.auth_server.repository.org.aiml.AiAllocationRepository;
import org.serwin.auth_server.repository.org.aiml.AiWorkloadRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
public class AiWorkloadService {
    private final AiWorkloadRepository workloads;
    private final AiAllocationRepository allocations;

    public AiWorkloadService(AiWorkloadRepository workloads, AiAllocationRepository allocations) {
        this.workloads = workloads;
        this.allocations = allocations;
    }

    public List<AiWorkloadDto> list(String orgId, String userId) {
        return workloads.findVisible(orgId, userId).stream().map(AiWorkloadDto::from).toList();
    }

    public AiWorkloadDto get(String orgId, String userId, String id) {
        return workloads.findVisibleById(id, orgId, userId)
                .map(AiWorkloadDto::from)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    public List<AiAllocationDto> allocation(String orgId, String userId) {
        return allocations.findByOrganizationIdAndUserId(orgId, userId).map(a -> {
            List<AiWorkload> running = workloads.findVisible(orgId, userId).stream()
                    .filter(w -> w.getStatus() == WorkloadStatus.RUNNING)
                    .toList();
            return List.of(
                    new AiAllocationDto("vcpu", "vCPUs", sum(running, AiWorkload::getVcpu), a.getVcpuLimit(), null),
                    new AiAllocationDto("memory", "Memory", sum(running, AiWorkload::getMemoryGb), a.getMemoryGbLimit(), "GB"),
                    new AiAllocationDto("gpu", "GPUs", sum(running, AiWorkload::getGpu), a.getGpuLimit(), null));
        }).orElse(List.of());
    }

    private static int sum(List<AiWorkload> list, ToIntFunction<AiWorkload> field) {
        return list.stream().mapToInt(field).sum();
    }
}
