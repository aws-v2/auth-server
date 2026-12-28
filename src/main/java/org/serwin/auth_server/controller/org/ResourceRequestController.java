package org.serwin.auth_server.controller.org;

import jakarta.validation.Valid;
import java.security.Principal;
import java.util.List;
import java.util.Map;

import org.serwin.auth_server.dto.org.staff.resources_req.CreateRequestDto;
import org.serwin.auth_server.dto.org.staff.resources_req.ResourceRequestDto;
import org.serwin.auth_server.service.org.resources_req.ResourceRequestService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;



@RestController
@RequestMapping("/api/orgs/{orgId}/requests")
public class ResourceRequestController {
    private final ResourceRequestService service;

    public ResourceRequestController(ResourceRequestService service) {
        this.service = service;
    }

    // TODO: reject users who are not members of orgId before every operation
    @GetMapping
    public List<ResourceRequestDto> list(@PathVariable("orgId") String orgId, Principal user) {
        return service.list(orgId, user.getName());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ResourceRequestDto create(@PathVariable("orgId") String orgId,
                                     @Valid @RequestBody CreateRequestDto body, Principal user) {
        return service.create(orgId, user.getName(), body);
    }

    @PatchMapping("/{id}/cancel")
    public ResourceRequestDto cancel(@PathVariable("orgId") String orgId,
                                     @PathVariable("id") String id, Principal user) {
        return service.cancel(orgId, user.getName(), id);
    }

    // The frontend store reads "message" from error responses
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, String>> onError(ResponseStatusException e) {
        return ResponseEntity.status(e.getStatusCode()).body(Map.of("message", String.valueOf(e.getReason())));
    }
}
