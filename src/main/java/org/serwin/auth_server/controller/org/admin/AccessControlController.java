package org.serwin.auth_server.controller.org.admin;

import java.security.Principal;
import java.util.List;
import java.util.UUID;

import org.serwin.auth_server.dto.org.admin.MemberResponse;
import org.serwin.auth_server.dto.org.admin.UpdatePermissionsRequest;
import org.serwin.auth_server.dto.org.admin.UpdateStatusRequest;
import org.serwin.auth_server.service.org.admin.AccessControlService;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/orgs/{orgId}/members")
public class AccessControlController {
    private final AccessControlService service;

    public AccessControlController(AccessControlService service) {
        this.service = service;
    }

    @GetMapping
    public List<MemberResponse> list(@PathVariable UUID orgId, Principal principal) {
        return service.list(orgId, principal.getName());
    }

    @GetMapping("/{memberId}")
    public MemberResponse get(@PathVariable UUID orgId, @PathVariable UUID memberId,
                              Principal principal) {
        return service.get(orgId, memberId, principal.getName());
    }

    @PutMapping("/{memberId}/permissions")
    public MemberResponse updatePermissions(@PathVariable UUID orgId, @PathVariable UUID memberId,
                                            @Valid @RequestBody UpdatePermissionsRequest request,
                                            Principal principal) {
        return service.updatePermissions(orgId, memberId, request.permissions(), principal.getName());
    }

    @PatchMapping("/{memberId}/status")
    public MemberResponse updateStatus(@PathVariable UUID orgId, @PathVariable UUID memberId,
                                       @Valid @RequestBody UpdateStatusRequest request,
                                       Principal principal) {
        return service.updateStatus(orgId, memberId, request.status(), principal.getName());
    }
}
