package org.serwin.auth_server.controller.org;


import java.security.Principal;
import java.util.List;

import org.serwin.auth_server.dto.org.staff.aiml.AiAllocationDto;
import org.serwin.auth_server.dto.org.staff.aiml.AiWorkloadDto;
import org.serwin.auth_server.service.org.aiml.AiWorkloadService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/orgs/{orgId}/ai-ml")
public class AiWorkloadController {
    private final AiWorkloadService service;

    public AiWorkloadController(AiWorkloadService service) {
        this.service = service;
    }

    // TODO: also reject users who are no longer members of orgId (use your org membership check)
    @GetMapping("/workloads")
    public List<AiWorkloadDto> list(@PathVariable("orgId") String orgId, Principal user) {
        return service.list(orgId, user.getName());
    }

    @GetMapping("/workloads/{id}")
    public AiWorkloadDto get(@PathVariable("orgId") String orgId, @PathVariable("id") String id, Principal user) {
        return service.get(orgId, user.getName(), id);
    }

    @GetMapping("/allocation")
    public List<AiAllocationDto> allocation(@PathVariable("orgId") String orgId, Principal user) {
        return service.allocation(orgId, user.getName());
    }
}