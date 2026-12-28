package org.serwin.auth_server.service.org.resources_req;

import java.util.List;

import org.serwin.auth_server.dto.org.staff.resources_req.CreateRequestDto;
import org.serwin.auth_server.dto.org.staff.resources_req.ResourceRequestDto;
import org.serwin.auth_server.entities.org.resources_req.RequestStatus;
import org.serwin.auth_server.entities.org.resources_req.ResourceRequest;
import org.serwin.auth_server.repository.org.resources_req.ResourceRequestRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class ResourceRequestService {
    private final ResourceRequestRepository repository;

    public ResourceRequestService(ResourceRequestRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<ResourceRequestDto> list(String orgId, String userId) {
        return repository.findByOrganizationIdAndRequestedByOrderBySubmittedAtDesc(orgId, userId)
                .stream().map(ResourceRequestDto::from).toList();
    }

    public ResourceRequestDto create(String orgId, String userId, CreateRequestDto dto) {
        ResourceRequest request = new ResourceRequest(orgId, userId, dto.title().trim(), dto.type(),
                dto.description().trim(), dto.requestedCapacity().trim(), dto.justification().trim());
        return ResourceRequestDto.from(repository.save(request));
    }

    public ResourceRequestDto cancel(String orgId, String userId, String id) {
        int changed = repository.changeStatus(id, orgId, userId, RequestStatus.PENDING, RequestStatus.CANCELLED);
        ResourceRequest request = repository.findByIdAndOrganizationIdAndRequestedBy(id, orgId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Request not found."));
        if (changed == 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only pending requests can be cancelled.");
        }
        return ResourceRequestDto.from(request);
    }
}
