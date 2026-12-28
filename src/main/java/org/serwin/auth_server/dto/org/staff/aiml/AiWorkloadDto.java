package org.serwin.auth_server.dto.org.staff.aiml;


import com.fasterxml.jackson.annotation.JsonInclude;
 

import java.time.Instant;

import org.serwin.auth_server.entities.org.aiml.AiWorkload;
import org.serwin.auth_server.entities.org.aiml.WorkloadStatus;
import org.serwin.auth_server.entities.org.aiml.WorkloadType;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record AiWorkloadDto(
        String id, String name, WorkloadType type, String model, String framework,
        int vcpu, int memoryGb, int gpu, WorkloadStatus status, Instant updatedAt,
        String endpointUrl) {

    public static AiWorkloadDto from(AiWorkload w) {
        return new AiWorkloadDto(w.getId(), w.getName(), w.getType(), w.getModel(), w.getFramework(),
                w.getVcpu(), w.getMemoryGb(), w.getGpu(), w.getStatus(), w.getUpdatedAt(),
                w.getEndpointUrl());
    }
}